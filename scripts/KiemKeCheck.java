// Integration checks run only on qlts_kiemke_* copies. See scripts/kiemke-check.md.
import context.DBContext;
import dao.KiemKeDAO;
import dao.BanGiaoDAO;
import model.KiemKe;
import model.KiemKe.GhiNhan;
import model.BanGiao;
import java.sql.*;
import java.time.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.net.*;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

public class KiemKeCheck {
    static final KiemKeDAO dao = new KiemKeDAO();
    static int checks, admin, employee, dept, a, b, dot;
    static String key() { return UUID.randomUUID().toString(); }
    static Connection c() throws Exception { return new DBContext().getConnection(); }
    static void check(boolean ok, String label) { if (!ok) throw new AssertionError(label); checks++; System.out.println("PASS " + label); }
    interface Action { void run() throws Exception; }
    static void rejects(Action a, String label) throws Exception { try { a.run(); } catch (IllegalArgumentException | SQLException e) { check(true, label); return; } throw new AssertionError("Accepted: " + label); }
    static int sql(String sql, Object... args) throws Exception {
        try (Connection c = c(); PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
            int n = p.executeUpdate(); try (ResultSet r = p.getGeneratedKeys()) { return r.next() ? r.getInt(1) : n; }
        }
    }
    static long count(String sql, Object... args) throws Exception {
        try (Connection c = c(); PreparedStatement p = c.prepareStatement(sql)) { for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]); try (ResultSet r = p.executeQuery()) { r.next(); return r.getLong(1); } }
    }
    static long hv(int id) throws Exception { return KiemKeDAO.version(dao.detail(id), "KK_PhienBan"); }
    static long lv(int line) throws Exception { return KiemKeDAO.version(dao.line(dot, line), "CTKK_PhienBan"); }
    static int asset(String suffix) throws Exception { return sql("INSERT INTO tbltaisan(TS_MaTaiSan,TS_TenTaiSan,DMTS_ID,TS_Serial,TS_ViTri) VALUES (?,?,1,?,?)", "KKTEST" + suffix, "Tài sản thử " + suffix, "SERIAL" + suffix, "Phòng thử"); }
    static KiemKe form() {
        KiemKe f = new KiemKe(); f.tenDot = "Kiểm kê <script>alert(1)</script>"; f.phongBanId = dept; f.nguoiKiemKeId = employee;
        f.ngayKiemKe = LocalDate.now(); f.requestKey = key(); return f;
    }
    static GhiNhan observation(int line, int asset, boolean found) throws Exception {
        GhiNhan f = new GhiNhan(); f.dotId = dot; f.dongId = line; f.version = lv(line); f.requestKey = key();
        f.timThay = found; f.xacNhan = true; f.tinhTrang = "Tot"; f.phongBanId = dept; f.nguoiSuDungId = employee;
        f.viTri = "Phòng thử"; f.maNhanDien = "KKTEST" + (asset == a ? "A" : "B"); f.serial = "SERIAL" + (asset == a ? "A" : "B"); return f;
    }
    static void reconcile(int line, String direction) throws Exception { dao.reconcile(dot, line, lv(line), admin, key(), "Đã xác minh sự việc", direction, "Thực hiện theo chứng từ", "Biên bản kiểm tra KKTEST", true); }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && "--prepare".equals(args[0])) { prepare(); return; }
        try (Connection c = c()) { check(c.getCatalog().matches("qlts_kiemke_[0-9]+"), "isolated database guard"); }
        if (args.length > 0 && "--http".equals(args[0])) { http(args[1]); return; }
        admin = (int) count("SELECT MIN(TK_ID) FROM tbltaikhoan WHERE TK_VaiTro='Admin' AND TK_TrangThai=1");
        long history = count("SELECT COUNT(*) FROM tblkiemketaisan WHERE KK_LaDuLieuCu=1");
        check(history > 0 && dao.detail(1) != null && !dao.lines(1).isEmpty(), "existing historical data is readable");
        check(((Number) dao.search("KK", "", 0, null, null, 1).get("total")).intValue() >= history, "search uses existing records");
        rejects(() -> dao.transition(1, hv(1), admin, key(), "Huy", "Test"), "historical records are immutable");
        dept = sql("INSERT INTO tblphongban(PB_MaPhongBan,PB_TenPhongBan) VALUES ('KKTEST','Phòng kiểm kê thử')");
        employee = sql("INSERT INTO tbltaikhoan(TK_TenDangNhap,TK_MatKhau,TK_HoTen,TK_VaiTro,PB_ID) VALUES ('kk_test_employee','test','Người kiểm kê thử','NhanVien',?)", dept);
        a = asset("A"); b = asset("B");
        BanGiao issue = new BanGiao(); issue.phongBanId = dept; issue.nguoiNhanId = employee; issue.ngayDuKien = LocalDate.now(); issue.ngayThucTe = LocalDate.now(); issue.requestKey = key();
        for (int asset : new int[]{a,b}) { BanGiao.Dong d = new BanGiao.Dong(); d.taiSanId = asset; issue.dongs.add(d); }
        new BanGiaoDAO().save(issue, admin, true);
        long allocations = count("SELECT COUNT(*) FROM tblchitietcapphat");
        KiemKe f = form(); dot = dao.save(f, admin); check(dot > 0 && dao.lines(dot).isEmpty(), "draft does not snapshot prematurely");
        check(dao.save(f, admin) == dot, "duplicate save is idempotent");
        f.tenDot = "Changed"; rejects(() -> dao.save(f, admin), "request key cannot change payload"); f.tenDot = "Kiểm kê <script>alert(1)</script>";
        rejects(() -> dao.save(form(), employee), "employee cannot write through DAO");
        KiemKe bad = form(); bad.ngayKetThuc = LocalDate.now().minusDays(1); rejects(() -> dao.save(bad, admin), "invalid date range rejected");
        bad.ngayKetThuc = null; bad.ngayKiemKe = LocalDate.now().plusDays(1); int future = dao.save(bad, admin);
        rejects(() -> dao.start(future, hv(future), admin, key()), "future inventory cannot start");
        rejects(() -> dao.start(dot, 999, admin, key()), "stale header rejected");
        long beforeStart = hv(dot); String startKey = key(); dao.start(dot, beforeStart, admin, startKey);
        check(dao.start(dot, beforeStart, admin, startKey) == dot, "double start does not duplicate rows");
        List<Map<String,Object>> rows = dao.lines(dot); check(rows.size() == 2, "department snapshot includes exact holdings");
        int lineA = rows.stream().filter(x -> KiemKeDAO.number(x, "TS_ID") == a).mapToInt(x -> KiemKeDAO.number(x,"CTKK_ID")).findFirst().orElseThrow();
        int lineB = rows.stream().filter(x -> KiemKeDAO.number(x, "TS_ID") == b).mapToInt(x -> KiemKeDAO.number(x,"CTKK_ID")).findFirst().orElseThrow();
        rejects(() -> dao.transition(dot, hv(dot), admin, key(), "GuiDuyet", ""), "uninspected inventory cannot submit");
        GhiNhan normal = observation(lineA, a, true); dao.record(normal, admin, false); check("BinhThuong".equals(dao.line(dot,lineA).get("CTKK_KetQua")), "matching observation auto reconciles");
        check(dao.record(normal, admin, false) == dot, "duplicate observation is idempotent");
        GhiNhan stale = observation(lineA, a, true); stale.version = 0; rejects(() -> dao.record(stale, admin, false), "stale line rejected");
        GhiNhan wrong = observation(lineB, b, false); wrong.dotId = future; rejects(() -> dao.record(wrong, admin, false), "line cannot be written through another inventory");
        GhiNhan missing = observation(lineB, b, false); dao.record(missing, admin, false);
        check("KhongTimThay".equals(dao.line(dot,lineB).get("CTKK_KetQua")), "missing asset is recorded separately");
        check(count("SELECT COUNT(*) FROM tbltaisan WHERE TS_ID=? AND TS_TrangThai='DaCapPhat' AND TS_TinhTrang='Tot'", b) == 1, "missing observation does not overwrite asset or responsibility");
        rejects(() -> dao.transition(dot, hv(dot), admin, key(), "GuiDuyet", ""), "unreconciled difference blocks submission");
        reconcile(lineB, "XacMinh");
        GhiNhan extra = new GhiNhan(); extra.dotId = dot; extra.version = hv(dot); extra.requestKey = key(); extra.timThay = true; extra.xacNhan = true; extra.ten = "=SUM(1,1) <script>"; extra.maNhanDien = "EXTRA"; extra.tinhTrang = "Tot";
        long assetCount = count("SELECT COUNT(*) FROM tbltaisan"); dao.record(extra, admin, true);
        check(count("SELECT COUNT(*) FROM tbltaisan") == assetCount, "outside-ledger discovery does not create master assets");
        int lineExtra = dao.lines(dot).stream().filter(x -> "NgoaiSo".equals(x.get("CTKK_LoaiDong"))).mapToInt(x -> KiemKeDAO.number(x,"CTKK_ID")).findFirst().orElseThrow(); reconcile(lineExtra,"BoSungHoSo");
        sql("UPDATE tbltaisan SET TS_ViTri='Phòng thay đổi' WHERE TS_ID=?", a);
        rejects(() -> dao.transition(dot, hv(dot), admin, key(), "GuiDuyet", ""), "source drift after observation blocks submission");
        reconcile(lineA, "KhongCanXuLy");
        dao.transition(dot, hv(dot), admin, key(), "GuiDuyet", "");
        rejects(() -> dao.record(observation(lineB,b,true), admin, false), "waiting inventory cannot be edited");
        rejects(() -> dao.transition(dot, hv(dot), admin, key(), "TraLai", ""), "return requires reason");
        dao.transition(dot, hv(dot), admin, key(), "TraLai", "Bổ sung kiểm tra máy B");
        GhiNhan damaged = observation(lineB,b,true); damaged.tinhTrang = "Hong"; damaged.thieuPhuKien = true; dao.record(damaged,admin,false);
        check(KiemKeDAO.number(dao.line(dot,lineB),"CTKK_CoHuHong") == 1 && KiemKeDAO.number(dao.line(dot,lineB),"CTKK_ThieuPhuKien") == 1, "simultaneous findings are retained");
        check("ChuaDoiSoat".equals(dao.line(dot,lineB).get("CTKK_TrangThaiDoiSoat")), "editing observation invalidates previous reconciliation");
        reconcile(lineB,"BaoTri"); dao.transition(dot,hv(dot),admin,key(),"GuiDuyet","");
        rejects(() -> dao.transition(dot,hv(dot),admin,key(),"Duyet",""), "approval requires conclusion");
        dao.transition(dot,hv(dot),admin,key(),"Duyet","Đã kiểm tra hồ sơ và duyệt kết quả");
        check("HoanThanh".equals(dao.detail(dot).get("KK_TrangThai")), "complete approval workflow");
        rejects(() -> dao.transition(dot,hv(dot),admin,key(),"Huy","Test"), "completed inventory cannot be cancelled");
        rejects(() -> dao.handle(dot,lineB,lv(lineB),admin,key(),"DaXuLy","Đã sửa",""), "completed handling requires evidence reference");
        dao.handle(dot,lineB,lv(lineB),admin,key(),"DangXuLy","Đã gửi đề nghị bảo trì","");
        dao.handle(dot,lineB,lv(lineB),admin,key(),"DaXuLy","Đã sửa theo biên bản","BT-KKTEST");
        check("DaXuLy".equals(dao.line(dot,lineB).get("CTKK_TrangThaiXuLy")), "follow-up handling is persisted");
        check(count("SELECT COUNT(*) FROM tblchitietcapphat") == allocations, "inventory does not rewrite handover history");
        rejects(() -> sql("DELETE FROM tblsukienkiemke WHERE KK_ID=? LIMIT 1",dot), "audit deletion blocked by existing trigger");
        rejects(() -> sql("UPDATE tblsukienkiemke SET SKK_LyDo='changed' WHERE KK_ID=? LIMIT 1",dot), "audit mutation blocked by existing trigger");
        int cancel = dao.save(form(),admin); dao.transition(cancel,hv(cancel),admin,key(),"Huy","Hủy đợt thử");
        check("DaHuy".equals(dao.detail(cancel).get("KK_TrangThai")), "draft cancellation retains record");
        KiemKe concurrent = form(); int race = dao.save(concurrent, admin); long raceVersion = hv(race);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> attempts = pool.invokeAll(List.of(() -> { try { dao.start(race,raceVersion,admin,key()); return true; } catch (IllegalArgumentException e) { return false; } }, () -> { try { dao.start(race,raceVersion,admin,key()); return true; } catch (IllegalArgumentException e) { return false; } }));
            check(attempts.get(0).get() != attempts.get(1).get() && dao.lines(race).size() == 2,"concurrent starts commit exactly one snapshot");
        } finally { pool.shutdownNow(); }
        System.out.println("Inventory checks passed: " + checks + "; completed test inventory=" + dot);
    }

    static void prepare() throws Exception {
        String target = "qlts_kiemke_" + System.currentTimeMillis();
        Properties config = new Properties(); Path input = Path.of(System.getProperty("quanlytaisan.db.config", ".local/database.properties"));
        try (var reader = Files.newBufferedReader(input,StandardCharsets.UTF_8)) { config.load(reader); }
        try (Connection c = c(); Statement s = c.createStatement()) {
            String source = c.getCatalog(); if (!source.matches("[A-Za-z0-9_]+") || !target.matches("qlts_kiemke_[0-9]+")) throw new IllegalStateException("Unsafe database identifier");
            List<String> tables = new ArrayList<>(); try (ResultSet r = s.executeQuery("SHOW FULL TABLES WHERE Table_type='BASE TABLE'")) { while (r.next()) tables.add(r.getString(1)); }
            s.executeUpdate("CREATE DATABASE `" + target + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            s.execute("USE `" + target + "`"); s.execute("SET FOREIGN_KEY_CHECKS=0");
            for (String t : tables) {
                if (!t.matches("[A-Za-z0-9_]+")) throw new IllegalStateException("Unsafe table name");
                String ddl; try (ResultSet r=s.executeQuery("SHOW CREATE TABLE `"+source+"`.`"+t+"`")) {r.next();ddl=r.getString(2);}
                s.execute(ddl);
                List<String> columns=new ArrayList<>();
                try(PreparedStatement p=c.prepareStatement("SELECT COLUMN_NAME FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=? AND TABLE_NAME=? AND GENERATION_EXPRESSION='' ORDER BY ORDINAL_POSITION")) {
                    p.setString(1,source);p.setString(2,t);try(ResultSet r=p.executeQuery()){while(r.next())columns.add("`"+r.getString(1)+"`");}
                }
                String fields=String.join(",",columns);
                s.executeUpdate("INSERT INTO `"+target+"`.`"+t+"` ("+fields+") SELECT "+fields+" FROM `"+source+"`.`"+t+"`");
            }
            List<String> triggers=new ArrayList<>();
            try (ResultSet r=s.executeQuery("SELECT TRIGGER_NAME,ACTION_TIMING,EVENT_MANIPULATION,EVENT_OBJECT_TABLE,ACTION_STATEMENT FROM information_schema.TRIGGERS WHERE TRIGGER_SCHEMA='"+source+"'")) {
                while(r.next()) triggers.add("CREATE TRIGGER `"+r.getString(1)+"` "+r.getString(2)+" "+r.getString(3)+" ON `"+r.getString(4)+"` FOR EACH ROW "+r.getString(5));
            }
            for(String trigger:triggers)s.execute(trigger);
            s.execute("SET FOREIGN_KEY_CHECKS=1");
            String url=c.getMetaData().getURL();int slash=url.indexOf('/',"jdbc:mysql://".length()),q=url.indexOf('?');
            config.setProperty("db.url",url.substring(0,slash+1)+target+(q<0?"":url.substring(q)));
            if(System.getenv("DB_USER")!=null)config.setProperty("db.username",System.getenv("DB_USER"));
            if(System.getenv("DB_PASSWORD")!=null)config.setProperty("db.password",System.getenv("DB_PASSWORD"));
        }
        Path output=Path.of(".local/database-check/kiemke.properties");Files.createDirectories(output.getParent());try(var writer=Files.newBufferedWriter(output,StandardCharsets.UTF_8)){config.store(writer,"Isolated inventory integration checks");}
        System.out.println("Created isolated database "+target+"; config="+output);
    }

    static HttpClient client() { return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).connectTimeout(Duration.ofSeconds(10)).build(); }
    static String base;
    static HttpResponse<String> get(HttpClient client,String path) throws Exception {return client.send(HttpRequest.newBuilder(URI.create(base+path)).timeout(Duration.ofSeconds(30)).GET().build(),HttpResponse.BodyHandlers.ofString());}
    static HttpResponse<String> post(HttpClient client,String path,Map<String,String> values) throws Exception {
        List<String> pairs=new ArrayList<>();values.forEach((k,v)->pairs.add(URLEncoder.encode(k,StandardCharsets.UTF_8)+"="+URLEncoder.encode(v,StandardCharsets.UTF_8)));
        return client.send(HttpRequest.newBuilder(URI.create(base+path)).timeout(Duration.ofSeconds(30)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(String.join("&",pairs))).build(),HttpResponse.BodyHandlers.ofString());
    }
    static HttpClient login(String role) throws Exception {
        HttpClient h=client();try(Connection c=c();PreparedStatement p=c.prepareStatement("SELECT TK_TenDangNhap,TK_MatKhau FROM tbltaikhoan WHERE TK_VaiTro=? AND TK_TrangThai=1 ORDER BY TK_ID LIMIT 1")) {
            p.setString(1,role);try(ResultSet r=p.executeQuery()){r.next();check(post(h,"/login",Map.of("username",r.getString(1),"password",r.getString(2))).statusCode()==302,"HTTP login "+role);}
        }return h;
    }
    static String hidden(String html,String name) {Matcher m=Pattern.compile("name=\""+name+"\" value=\"([^\"]*)\"").matcher(html);if(!m.find())throw new AssertionError("Missing field "+name);return m.group(1);}
    static void http(String url) throws Exception {
        base=url;check(get(client(),"/admin/kiemke").statusCode()==302,"anonymous access requires login");
        HttpClient h=login("Admin");HttpClient employeeClient=login("NhanVien");
        check(get(employeeClient,"/admin/kiemke").statusCode()==302,"employee cannot access inventory management");
        int complete=(int)count("SELECT MAX(KK_ID) FROM tblkiemketaisan WHERE KK_TenDot LIKE 'Kiểm kê %' AND KK_TrangThai='HoanThanh' AND KK_LaDuLieuCu=0");
        int active=(int)count("SELECT MAX(KK_ID) FROM tblkiemketaisan WHERE KK_TrangThai='DangKiemKe'");
        int draft=dao.save(formForHttp(),(int)count("SELECT MIN(TK_ID) FROM tbltaikhoan WHERE TK_VaiTro='Admin'"));
        int line=(int)count("SELECT MIN(CTKK_ID) FROM tblchitietkiemke WHERE KK_ID=?",active);
        int handleLine=(int)count("SELECT MIN(CTKK_ID) FROM tblchitietkiemke WHERE KK_ID=? AND CTKK_HuongXuLy='BoSungHoSo'",complete);
        for(String path:List.of("/admin/kiemke","/admin/kiemke?action=new","/admin/kiemke?action=edit&id="+draft,"/admin/kiemke?action=detail&id=1","/admin/kiemke?action=detail&id=7","/admin/kiemke?action=detail&id="+complete,"/admin/kiemke?action=record&id="+active+"&line="+line,"/admin/kiemke?action=reconcile&id="+active+"&line="+line,"/admin/kiemke?action=discovery&id="+active,"/admin/bangiao?action=history&asset=1")) {
            HttpResponse<String> r=get(h,path);if(r.statusCode()!=200)Files.writeString(Path.of(".local/kiemke-http-error.html"),r.body());check(r.statusCode()==200,"render "+path);
            if(path.startsWith("/admin/kiemke")) {
                String expected=path.contains("action=new")||path.contains("action=edit")?"Thông tin đợt kiểm kê":path.contains("action=detail")?"Kết quả từng tài sản":path.contains("action=reconcile")?"Lý do chênh lệch":path.contains("action=record")||path.contains("action=discovery")?"Kết quả tìm kiếm thực tế":"Tổng số đợt";
                check(r.headers().firstValue("Content-Type").orElse("").toLowerCase(Locale.ROOT).contains("charset=utf-8")&&r.body().contains(expected),"UTF-8 Vietnamese labels "+path);
            }
        }
        String html=get(h,"/admin/kiemke?action=detail&id="+complete).body();check(html.contains("&lt;script&gt;")&&!html.contains("<script>alert(1)</script>"),"stored text is HTML escaped");
        check(get(h,"/admin/kiemke?action=handle&id="+complete+"&line="+handleLine).statusCode()==200,"render follow-up handling form");
        HttpResponse<String> csv=get(h,"/admin/kiemke?action=export&id="+complete);check(csv.statusCode()==200&&csv.body().contains("\"'=SUM(1,1)"),"CSV escapes spreadsheet formulas");
        check(get(h,"/admin/kiemke?action=detail&id=999999").statusCode()==400,"missing inventory returns controlled error");
        check(get(h,"/admin/kiemke?from=2026-12-20&to=2026-01-01").statusCode()==400,"invalid filter range rejected");
        check(post(h,"/admin/kiemke",Map.of("action","Huy","id",String.valueOf(draft),"version",String.valueOf(hv(draft)),"requestKey",key(),"reason","test")).statusCode()==403,"CSRF required for POST");
        String draftHtml=get(h,"/admin/kiemke?action=detail&id="+draft).body();String csrf=hidden(draftHtml,"csrfToken");
        int inspector=(int)count("SELECT MIN(TK_ID) FROM tbltaikhoan WHERE TK_TrangThai=1");
        HttpResponse<String> created=post(h,"/admin/kiemke",Map.of("action","save","id","0","version","0","name","Đợt lập qua HTTP","scope","ToanBo","inspector",String.valueOf(inspector),"date",LocalDate.now().toString(),"requestKey",key(),"csrfToken",csrf));
        check(created.statusCode()==302,"HTTP draft creation persists");
        HttpResponse<String> invalidDraft=post(h,"/admin/kiemke",Map.of("action","save","id","0","version","0","name","","scope","ToanBo","inspector",String.valueOf(inspector),"date",LocalDate.now().toString(),"requestKey",key(),"csrfToken",csrf));
        check(invalidDraft.statusCode()==400&&invalidDraft.body().contains("name=\"name\""),"invalid draft renders validation form");
        check(post(h,"/admin/kiemke",Map.of("action","Huy","id",String.valueOf(draft),"version",String.valueOf(hv(draft)),"requestKey",key(),"reason","HTTP check","csrfToken",csrf)).statusCode()==302,"HTTP workflow persists and redirects");
        HttpResponse<String> invalid=post(h,"/admin/kiemke",Map.of("action","record","id",String.valueOf(active),"line",String.valueOf(line),"version",String.valueOf(KiemKeDAO.version(dao.line(active,line),"CTKK_PhienBan")),"requestKey",key(),"found","1","csrfToken",csrf));
        check(invalid.statusCode()==400&&invalid.body().contains("kk-operation"),"validation errors preserve operation form");
        Map<String,Object> observed=dao.line(active,line);Map<String,String> observation=new HashMap<>();
        observation.put("action","record");observation.put("id",String.valueOf(active));observation.put("line",String.valueOf(line));observation.put("version",String.valueOf(KiemKeDAO.version(observed,"CTKK_PhienBan")));observation.put("requestKey",key());observation.put("csrfToken",csrf);observation.put("found","1");observation.put("condition","Tot");observation.put("confirmed","on");
        observation.put("dept",String.valueOf(KiemKeDAO.number(observed,"CTKK_PBDuKienID")));observation.put("person",String.valueOf(KiemKeDAO.number(observed,"CTKK_NguoiNhanDuKienID")));observation.put("code",KiemKeDAO.str(observed,"CTKK_MaTaiSanSnapshot"));observation.put("serial",KiemKeDAO.str(observed,"CTKK_SerialDuKien"));observation.put("location",KiemKeDAO.str(observed,"CTKK_ViTriDuKien"));
        check(post(h,"/admin/kiemke",observation).statusCode()==302&&"BinhThuong".equals(dao.line(active,line).get("CTKK_KetQua")),"HTTP observation maps form fields and persists");
        check(dao.detail(7)!=null,"existing pending inventory remains available");
        System.out.println("HTTP inventory checks passed: "+checks);
    }
    static KiemKe formForHttp() throws Exception {KiemKe f=new KiemKe();f.tenDot="HTTP kiểm kê thử";f.phamVi="ToanBo";f.nguoiKiemKeId=(int)count("SELECT MIN(TK_ID) FROM tbltaikhoan WHERE TK_TrangThai=1");f.requestKey=key();return f;}
}
