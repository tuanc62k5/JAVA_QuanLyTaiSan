package dao;

import static model.Dashboard.*;

import context.DBContext;
import model.Dashboard;
import model.DashboardFilter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class DashboardDAO {
    // Dòng hiện hành có khóa duy nhất trên tài sản. Cùng tiêu chí xác minh với module bàn giao.
    private static final String SCOPE = """
        WITH current_department AS (
            SELECT d.TS_ID, p.PB_ID
            FROM tblchitietcapphat d JOIN tblcapphattaisan p ON p.CP_ID=d.CP_ID
            WHERE d.CTCP_TrangThai='DangHieuLuc' AND d.CTCP_BatDauUTC IS NOT NULL
              AND p.CP_NguoiNhanID IS NOT NULL
              AND (p.CP_XacNhanUTC IS NOT NULL OR d.CTCP_DoiSoatUTC IS NOT NULL)
        ), asset_scope AS (
            SELECT t.*, b.PB_ID departmentId, b.PB_TenPhongBan departmentName,
                   COALESCE(m.DMTS_TenDanhMuc,'Chưa phân danh mục') category,
                   CASE
                     WHEN t.TS_TrangThai='DaThanhLy' THEN 'disposed'
                     WHEN t.TS_DangQuanLy=0 THEN 'inactive'
                     WHEN t.TS_TrangThai='DangBaoTri' OR EXISTS (
                        SELECT 1 FROM tblbaotritaisan bt WHERE bt.TS_ID=t.TS_ID AND bt.BT_TrangThai='DangBaoTri'
                     ) THEN 'maintenance'
                     WHEN t.TS_TrangThai='DaCapPhat' THEN 'used'
                     WHEN t.TS_TrangThai='ChuaCapPhat' THEN 'stock'
                     ELSE 'other'
                   END stateKey
            FROM tbltaisan t LEFT JOIN current_department cd ON cd.TS_ID=t.TS_ID
            LEFT JOIN tblphongban b ON b.PB_ID=cd.PB_ID
            LEFT JOIN tbldanhmuctaisan m ON m.DMTS_ID=t.DMTS_ID
            WHERE (? IS NULL OR b.PB_ID=?)
        )
        """;
    // Mỗi nhánh trả về một dòng trên mỗi chứng từ và tài sản, không nối chéo lịch sử.
    private static final String EVENTS = """
        WITH events AS (
          SELECT 1 kind, TS_ID assetId, TS_ID refId, TS_ID lineId, NULL dept, DATE(TS_NgayTao) day
          FROM tbltaisan
          UNION ALL
          SELECT CASE WHEN p.CP_LoaiPhieu='ThuHoi' THEN 4 WHEN p.CP_LoaiPhieu='ChuyenGiao' THEN 7
                      WHEN p.CP_LoaiPhieu='Giao' THEN 3 ELSE 2 END,
                 d.TS_ID,p.CP_ID,d.CTCP_ID,p.PB_ID,p.CP_NgayCapPhat
          FROM tblchitietcapphat d JOIN tblcapphattaisan p ON p.CP_ID=d.CP_ID
          LEFT JOIN tblchitietcapphat source ON source.CTCP_ID=d.CTCP_DongNguonID
          WHERE p.CP_TrangThai IN ('DaCapPhat','DaBanGiao','DaThuHoi')
            AND (p.CP_LoaiPhieu IS NULL OR p.CP_LoaiPhieu IN ('Giao','ThuHoi','ChuyenGiao'))
            AND NOT (p.CP_LoaiPhieu <=> 'Giao' AND source.CTCP_ID IS NOT NULL)
          UNION ALL
          SELECT 5,TS_ID,BT_ID,BT_ID,NULL,BT_NgayBaoTri
          FROM tblbaotritaisan WHERE BT_TrangThai IN ('DangBaoTri','HoanThanh','DaHoanThanh')
          UNION ALL
          SELECT 6,d.TS_ID,k.KK_ID,d.CTKK_ID,
                 COALESCE(d.CTKK_PBThucTeID,d.CTKK_PBDuKienID,k.PB_ID),k.KK_NgayKiemKe
          FROM tblchitietkiemke d JOIN tblkiemketaisan k ON k.KK_ID=d.KK_ID
          WHERE d.TS_ID IS NOT NULL AND k.KK_TrangThai='HoanThanh'
          UNION ALL
          SELECT 8,d.TS_ID,p.TL_ID,d.CTTL_ID,NULL,p.TL_NgayThanhLy
          FROM tblchitietthanhly d JOIN tblthanhlytaisan p ON p.TL_ID=d.TL_ID
          WHERE p.TL_TrangThai='DaDuyet'
        ), period_events AS (
          SELECT * FROM events
          WHERE day IS NOT NULL AND (? IS NULL OR day>=?) AND (? IS NULL OR day<=?)
            AND (? IS NULL OR dept=?)
        )
        """;
    private static final List<Metric> METRICS = List.of(
            new Metric("total","Tổng tài sản","box-seam",0),
            new Metric("used","Đang sử dụng","display",0),
            new Metric("stock","Chưa cấp phát","layers",0),
            new Metric("maintenance","Đang bảo trì","tools",0),
            new Metric("disposed","Đã thanh lý","trash",0),
            new Metric("inactive","Ngừng quản lý","pause-circle",0),
            new Metric("other","Trạng thái khác","question-circle",0));
    private static final List<Metric> TASKS = List.of(
            new Metric("waiting","Chờ xử lý bảo trì","tools",0),
            new Metric("stock","Chưa cấp phát","box-seam",0),
            new Metric("maintenance","Đang bảo trì","wrench",0),
            new Metric("accessories","Thiếu phụ kiện","exclamation-triangle",0),
            new Metric("broken","Hư hỏng","exclamation-circle",0));
    private static final String LIST_EVENTS = """
        SELECT e.*,t.TS_MaTaiSan,t.TS_TenTaiSan,b.PB_TenPhongBan FROM period_events e
        JOIN tbltaisan t ON t.TS_ID=e.assetId LEFT JOIN tblphongban b ON b.PB_ID=e.dept
        ORDER BY e.day DESC,e.kind DESC,e.refId DESC,e.lineId DESC
        """;
    private static final String PENDING_INVENTORY = """
        FROM tblkiemketaisan k LEFT JOIN tblphongban b ON b.PB_ID=k.PB_ID
        WHERE KK_TrangThai IN ('DangKiemKe','TraLai','ChoDuyet') AND (? IS NULL OR k.PB_ID=?)
        """;

    public List<Department> departments() throws Exception {
        try (Connection conn = new DBContext().getConnection()) {
            return query(conn, "SELECT PB_ID,PB_TenPhongBan FROM tblphongban ORDER BY PB_TenPhongBan,PB_ID",
                    r -> new Department(r.getInt(1),r.getString(2)));
        }
    }

    public Dashboard load(DashboardFilter filter, LocalDate today) throws Exception {
        try (Connection conn = new DBContext().getConnection()) {
            conn.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            conn.setAutoCommit(false);
            try {
                var counts = scoped(conn,filter,"SELECT stateKey,COUNT(*) n,SUM(TS_NguyenGia) amount FROM asset_scope GROUP BY stateKey",
                        r -> new Metric(r.getString(1),"","",r.getLong(2)));
                long total = counts.stream().mapToLong(Metric::count).sum();
                List<Metric> metrics = METRICS.stream().map(m -> withCount(m, "total".equals(m.key()) ? total
                        : counts.stream().filter(x -> x.key().equals(m.key())).mapToLong(Metric::count).sum()))
                        .filter(m -> !List.of("inactive","other").contains(m.key()) || m.count()>0).toList();
                BigDecimal value = scoped(conn,filter,"SELECT COALESCE(SUM(TS_NguyenGia),0) FROM asset_scope",
                        r -> r.getBigDecimal(1)).get(0);
                var tech = scoped(conn,filter,"""
                        SELECT TS_TinhTrang label,COUNT(*) n,0 amount,NULL groupId FROM asset_scope
                        WHERE stateKey NOT IN ('disposed','inactive') GROUP BY TS_TinhTrang ORDER BY n DESC,label
                        """, DashboardDAO::group);
                long technicalTotal = tech.stream().mapToLong(Group::count).sum();
                tech = tech.stream().map(g -> new Group(condition(g.label()),g.count(),g.value(),
                        percent(g.count(),technicalTotal),null)).toList();
                var categories = scoped(conn,filter,"""
                        SELECT category label,COUNT(*) n,COALESCE(SUM(TS_NguyenGia),0) amount,DMTS_ID groupId
                        FROM asset_scope GROUP BY DMTS_ID,category ORDER BY amount DESC,label,groupId
                        """, DashboardDAO::group);
                BigDecimal max = categories.stream().map(Group::value).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                categories = categories.stream().map(g -> new Group(g.label(),g.count(),g.value(),
                        max.signum()>0 ? g.value().multiply(BigDecimal.valueOf(100)).divide(max,2,RoundingMode.HALF_UP).doubleValue() : 0,g.id())).toList();
                var departments = scoped(conn,filter,"""
                        SELECT COALESCE(departmentName,'Chưa xác định phòng ban') label,COUNT(*) n,
                               COALESCE(SUM(TS_NguyenGia),0) amount,departmentId groupId
                        FROM asset_scope GROUP BY departmentId,departmentName ORDER BY n DESC,label,groupId
                        """, DashboardDAO::group).stream().map(g -> new Group(g.label(),g.count(),g.value(),
                                percent(g.count(),total),g.id())).toList();
                var tasks = new ArrayList<Metric>();
                for (Metric m : TASKS) {
                    long n = scoped(conn,filter,"SELECT COUNT(*) FROM asset_scope a WHERE "+assetPredicate(m.key()),
                            r -> r.getLong(1)).get(0);
                    tasks.add(withCount(m,n));
                }
                long pending = query(conn,"SELECT COUNT(*) "+PENDING_INVENTORY,
                        r -> r.getLong(1),filter.departmentId(),filter.departmentId()).get(0);
                tasks.add(new Metric("inventory","Đợt kiểm kê chưa hoàn thành","clipboard-check",pending));
                Dashboard data = new Dashboard(total,value,metrics,tech,technicalTotal,categories,departments,
                        trend(conn,filter,today),activities(conn,filter,0,7),List.copyOf(tasks));
                conn.commit();
                return data;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public List<Activity> activities(DashboardFilter f,int offset,int limit) throws Exception {
        try (Connection conn = new DBContext().getConnection()) {
            return activities(conn,f,offset,limit);
        }
    }

    private List<Activity> activities(Connection conn,DashboardFilter f,int offset,int limit) throws SQLException {
        return query(conn,EVENTS+LIST_EVENTS+" LIMIT ? OFFSET ?",DashboardDAO::activity,eventArgs(f,limit,offset));
    }

    public void exportActivities(DashboardFilter f,Consumer<Activity> write) throws Exception {
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps=conn.prepareStatement(EVENTS+LIST_EVENTS,ResultSet.TYPE_FORWARD_ONLY,ResultSet.CONCUR_READ_ONLY)) {
            ps.setFetchSize(Integer.MIN_VALUE); // Streaming của MySQL Connector/J.
            bind(ps,eventArgs(f));
            try(ResultSet rows=ps.executeQuery()) {
                while(rows.next()) write.accept(activity(rows));
            }
        }
    }

    public List<Inventory> pendingInventory(DashboardFilter f,int offset,int limit) throws Exception {
        try (Connection conn = new DBContext().getConnection()) {
            return query(conn,"SELECT KK_ID,KK_MaPhieu,KK_TenDot,PB_TenPhongBan,KK_TrangThai,KK_NgayKiemKe "
                    +PENDING_INVENTORY+" ORDER BY KK_NgayKiemKe DESC,KK_ID DESC LIMIT ? OFFSET ?",
                    r->new Inventory(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),
                            switch(r.getString(5)) {
                                case "DangKiemKe" -> "Đang kiểm kê";
                                case "TraLai" -> "Trả lại";
                                default -> "Chờ duyệt";
                            },r.getObject(6,LocalDate.class)),f.departmentId(),f.departmentId(),limit,offset);
        }
    }

    private static Activity activity(ResultSet r) throws SQLException {
        int kind=r.getInt("kind"), id=r.getInt("refId");
        return new Activity(r.getInt("assetId"),r.getString("TS_MaTaiSan"),r.getString("TS_TenTaiSan"),
                activityName(kind),r.getString("PB_TenPhongBan"),r.getObject("day",LocalDate.class),
                activityLink(kind,id));
    }

    public List<Asset> assets(DashboardFilter f,String key,boolean unassigned,int offset,int limit) throws Exception {
        try (Connection conn = new DBContext().getConnection()) {
            return scoped(conn,f,"""
                SELECT TS_ID,TS_MaTaiSan,TS_TenTaiSan,departmentName,stateKey,TS_NguyenGia
                FROM asset_scope a WHERE
                """ + " " + assetPredicate(key) + (unassigned?" AND departmentId IS NULL":"")
                + " ORDER BY TS_ID DESC LIMIT ? OFFSET ?",r -> new Asset(r.getInt(1),r.getString(2),
                        r.getString(3),r.getString(4),stateName(r.getString(5)),r.getBigDecimal(6)),limit,offset);
        }
    }

    private static String assetPredicate(String key) {
        return switch (key) {
            case "total" -> "1=1";
            case "used","stock","maintenance","disposed","inactive","other" -> "stateKey='"+key+"'";
            case "waiting" -> "stateKey NOT IN ('disposed','inactive') AND EXISTS (SELECT 1 FROM tblbaotritaisan b WHERE b.TS_ID=a.TS_ID AND b.BT_TrangThai='ChoXuLy')";
            case "accessories" -> "stateKey NOT IN ('disposed','inactive') AND TS_TinhTrang='ThieuPhuKien'";
            case "broken" -> "stateKey NOT IN ('disposed','inactive') AND TS_TinhTrang='Hong'";
            default -> throw new IllegalArgumentException("Chỉ số không hợp lệ.");
        };
    }

    private List<Point> trend(Connection conn,DashboardFilter f,LocalDate today) throws SQLException {
        record Daily(LocalDate date,long imports,long allocations) {}
        var days = query(conn, EVENTS+"""
                SELECT day,SUM(CASE WHEN kind=1 THEN 1 ELSE 0 END),
                       SUM(CASE WHEN kind IN (2,3) THEN 1 ELSE 0 END)
                FROM period_events WHERE kind IN (1,2,3) GROUP BY day ORDER BY day
                """,r -> new Daily(r.getObject(1,LocalDate.class),r.getLong(2),r.getLong(3)),eventArgs(f));
        if (days.isEmpty() && f.from()==null && f.to()==null) return List.of();
        LocalDate from = f.from()!=null?f.from():days.isEmpty()?f.to():days.get(0).date();
        LocalDate to = f.to()!=null?f.to():days.isEmpty()?today:days.get(days.size()-1).date();
        if (from.isAfter(to)) to=from;
        if (days.isEmpty() && (f.from()==null || f.to()==null)) return List.of();
        long span=ChronoUnit.DAYS.between(from,to);
        int unit=span<=31?0:span<=1096?1:2;
        var periods=new TreeMap<LocalDate,long[]>();
        for(LocalDate d=bucket(from,unit); !d.isAfter(to); d=unit==0?d.plusDays(1):unit==1?d.plusMonths(1):d.plusYears(1)) {
            periods.put(d,new long[2]);
        }
        for(Daily day:days) {
            long[] count=periods.get(bucket(day.date(),unit));
            count[0]+=day.imports();
            count[1]+=day.allocations();
        }
        return periods.entrySet().stream().map(e -> {
            LocalDate d=e.getKey();
            String label=unit==0?String.format("%02d/%02d",d.getDayOfMonth(),d.getMonthValue())
                    :unit==1?"T"+d.getMonthValue()+"/"+d.getYear():String.valueOf(d.getYear());
            return new Point(label,e.getValue()[0],e.getValue()[1]);
        }).toList();
    }

    private static LocalDate bucket(LocalDate d,int unit) {
        return unit==0?d:unit==1?d.withDayOfMonth(1):d.withDayOfYear(1);
    }

    private static Object[] eventArgs(DashboardFilter f,Object... rest) {
        return Stream.concat(Stream.of(f.from(),f.from(),f.to(),f.to(),f.departmentId(),f.departmentId()),
                Stream.of(rest)).toArray();
    }

    private <T> List<T> scoped(Connection conn,DashboardFilter f,String sql,Reader<T> reader,Object... rest) throws SQLException {
        return query(conn,SCOPE+sql,reader,
                Stream.concat(Stream.of(f.departmentId(),f.departmentId()),Stream.of(rest)).toArray());
    }

    private <T> List<T> query(Connection conn,String sql,Reader<T> reader,Object... args) throws SQLException {
        try (PreparedStatement ps=conn.prepareStatement(sql)) {
            bind(ps,args);
            try(ResultSet rows=ps.executeQuery()) {
                var result=new ArrayList<T>();
                while(rows.next()) result.add(reader.read(rows));
                return result;
            }
        }
    }

    private interface Reader<T> { T read(ResultSet row) throws SQLException; }
    private static void bind(PreparedStatement ps,Object[] args) throws SQLException {
        for(int i=0;i<args.length;i++) ps.setObject(i+1,args[i]);
    }
    private static Metric withCount(Metric m,long n) { return new Metric(m.key(),m.label(),m.icon(),n); }
    private static Group group(ResultSet r) throws SQLException {
        return new Group(r.getString("label"),r.getLong("n"),r.getBigDecimal("amount"),0,
                r.getObject("groupId",Integer.class));
    }
    private static double percent(long n,long total) { return total==0?0:n*100.0/total; }
    private static String stateName(String key) {
        return METRICS.stream().filter(m -> m.key().equals(key)).findFirst().orElseThrow().label();
    }
    private static String condition(String key) {
        return switch(key==null?"":key) {
            case "Tot" -> "Hoạt động tốt";
            case "Moi" -> "Mới";
            case "CanBaoTri" -> "Cần bảo trì";
            case "ThieuPhuKien" -> "Thiếu phụ kiện";
            case "Hong" -> "Hư hỏng";
            case "Mat" -> "Mất";
            case "" -> "Chưa xác định";
            default -> key;
        };
    }
    private static String activityName(int kind) {
        return switch(kind) {
            case 1 -> "Nhập tài sản";
            case 2 -> "Cấp phát";
            case 3 -> "Bàn giao";
            case 4 -> "Thu hồi";
            case 5 -> "Bảo trì";
            case 6 -> "Kiểm kê";
            case 7 -> "Chuyển giao";
            case 8 -> "Thanh lý";
            default -> throw new IllegalArgumentException();
        };
    }
    private static String activityLink(int kind,int id) {
        return switch(kind) {
            case 1 -> "/admin/taisan?action=detail&id="+id;
            case 2,3,4,7 -> "/admin/bangiao?action=detail&id="+id;
            case 5 -> "/admin/baotri?action=details&id="+id;
            case 6 -> "/admin/kiemke?action=detail&id="+id;
            case 8 -> "/admin/thanhly?action=detail&id="+id;
            default -> throw new IllegalArgumentException();
        };
    }
}
