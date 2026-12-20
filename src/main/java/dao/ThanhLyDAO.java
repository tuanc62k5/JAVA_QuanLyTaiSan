package dao;

import context.DBContext;
import model.TaiSan;
import model.ThanhLy;
import model.ThanhLy.ChiTiet;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public class ThanhLyDAO {
    private static final String SELECT = """
            SELECT p.*, n.TK_HoTen, (SELECT COUNT(*) FROM tblchitietthanhly d WHERE d.TL_ID=p.TL_ID) soTaiSan
            FROM tblthanhlytaisan p JOIN tbltaikhoan n ON n.TK_ID=p.TL_NguoiLapID
            """;

    public List<ThanhLy> search(String keyword, String status) throws Exception {
        String sql = SELECT + " WHERE 1=1";
        if (!keyword.isEmpty()) {
            sql += """
                     AND (p.TL_MaPhieu LIKE ? OR n.TK_HoTen LIKE ? OR EXISTS (
                       SELECT 1 FROM tblchitietthanhly d JOIN tbltaisan t ON t.TS_ID=d.TS_ID
                       WHERE d.TL_ID=p.TL_ID AND (t.TS_MaTaiSan LIKE ? OR t.TS_TenTaiSan LIKE ?)))
                    """;
        }
        if (!status.isEmpty()) sql += " AND p.TL_TrangThai=?";
        List<ThanhLy> result = new ArrayList<>();
        try (Connection c = new DBContext().getConnection();
             PreparedStatement ps = c.prepareStatement(sql + " ORDER BY p.TL_ID DESC")) {
            int i = 1;
            if (!keyword.isEmpty()) {
                for (int n = 0; n < 4; n++) ps.setString(i++, "%" + keyword + "%");
            }
            if (!status.isEmpty()) ps.setString(i, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        }
        return result;
    }

    private ThanhLy map(ResultSet rs) throws SQLException {
        ThanhLy p = new ThanhLy();
        p.setId(rs.getInt("TL_ID"));
        p.setMaPhieu(rs.getString("TL_MaPhieu"));
        p.setNgayThanhLy(rs.getDate("TL_NgayThanhLy"));
        p.setNguoiLap(rs.getString("TK_HoTen"));
        p.setLyDo(rs.getString("TL_LyDo"));
        p.setPhuongThuc(rs.getString("TL_PhuongThuc"));
        p.setGhiChu(rs.getString("TL_GhiChu"));
        p.setTongGiaTri(rs.getBigDecimal("TL_TongGiaTri"));
        p.setTrangThai(rs.getString("TL_TrangThai"));
        p.setSoTaiSan(rs.getInt("soTaiSan"));
        return p;
    }

    public ThanhLy getById(int id) throws Exception {
        try (Connection c = new DBContext().getConnection()) {
            return find(c, id, false);
        }
    }

    private ThanhLy find(Connection c, int id, boolean lock) throws SQLException {
        ThanhLy p;
        String sql = SELECT + " WHERE p.TL_ID=?" + (lock ? " FOR UPDATE" : "");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                p = map(rs);
            }
        }
        String detail = "SELECT d.*, t.TS_MaTaiSan, t.TS_TenTaiSan FROM tblchitietthanhly d "
                + "JOIN tbltaisan t ON t.TS_ID=d.TS_ID WHERE d.TL_ID=? ORDER BY d.CTTL_ID";
        try (PreparedStatement ps = c.prepareStatement(detail)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    p.getChiTiet().put(rs.getInt("TS_ID"), new ChiTiet(rs.getInt("CTTL_ID"),
                            rs.getString("TS_MaTaiSan"), rs.getString("TS_TenTaiSan"),
                            rs.getBigDecimal("CTTL_GiaTriThanhLy"), rs.getString("CTTL_TinhTrang"),
                            rs.getString("CTTL_GhiChu")));
                }
            }
        }
        return p;
    }

    private ThanhLy pending(Connection c, int id, int version) throws SQLException {
        ThanhLy p = find(c, id, true);
        if (p == null) throw new IllegalArgumentException("Phiếu thanh lý không tồn tại.");
        if (!p.isChoDuyet()) throw new IllegalArgumentException("Chỉ được xử lý phiếu đang chờ duyệt.");
        if (version != p.getVersion()) throw new IllegalArgumentException("Phiếu đã thay đổi. Vui lòng kiểm tra lại chi tiết.");
        return p;
    }

    private BigDecimal validate(Connection c, ThanhLy p) throws SQLException {
        if (p.getChiTiet().isEmpty()) throw new IllegalArgumentException("Vui lòng chọn ít nhất một tài sản.");
        BigDecimal total = BigDecimal.ZERO;
        TaiSanDAO assets = new TaiSanDAO();
        // Khóa cùng thứ tự với Bàn giao, kiểm tra lại sau khi đã lấy khóa từng tài sản.
        for (int id : new TreeSet<>(p.getChiTiet().keySet())) {
            TaiSan ts = assets.lock(c, id, p.getId());
            if (ts.getLyDoKhongTheThanhLy() != null)
                throw new IllegalArgumentException(ts.getMaTaiSan() + " — " + ts.getLyDoKhongTheThanhLy());
            if (ts.getNgayMua() != null && p.getNgayThanhLy().before(ts.getNgayMua()))
                throw new IllegalArgumentException("Ngày thanh lý không được trước ngày mua của " + ts.getMaTaiSan() + ".");
            BigDecimal amount = p.getChiTiet().get(id).getGiaTri();
            if (amount == null || amount.signum() < 0 || amount.scale() > 2)
                throw new IllegalArgumentException("Giá trị thanh lý không hợp lệ.");
            total = total.add(amount);
        }
        if (total.compareTo(new BigDecimal("9999999999999.99")) > 0)
            throw new IllegalArgumentException("Tổng giá trị thanh lý vượt giới hạn cho phép.");
        return total;
    }

    public int save(ThanhLy p, int actorId, int version) throws Exception {
        try (Connection c = new DBContext().getConnection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                if (p.getId() > 0) pending(c, p.getId(), version);
                BigDecimal total = validate(c, p);
                int id = writeHeader(c, p, actorId, total);
                if (p.getId() > 0) {
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM tblchitietthanhly WHERE TL_ID=?")) {
                        ps.setInt(1, id);
                        ps.executeUpdate();
                    }
                }
                String sql = "INSERT INTO tblchitietthanhly (TL_ID,TS_ID,CTTL_GiaTriThanhLy,CTTL_TinhTrang,CTTL_GhiChu) VALUES (?,?,?,?,?)";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    for (var entry : p.getChiTiet().entrySet()) {
                        ChiTiet d = entry.getValue();
                        ps.setInt(1, id);
                        ps.setInt(2, entry.getKey());
                        ps.setBigDecimal(3, d.getGiaTri());
                        ps.setString(4, d.getTinhTrang());
                        ps.setString(5, d.getGhiChu());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit();
                return id;
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }
    }

    private int writeHeader(Connection c, ThanhLy p, int actorId, BigDecimal total) throws SQLException {
        String fields = "TL_MaPhieu=?, TL_NgayThanhLy=?, TL_LyDo=?, TL_PhuongThuc=?, TL_GhiChu=?, TL_TongGiaTri=?";
        String sql = p.getId() == 0
                ? "INSERT INTO tblthanhlytaisan SET " + fields + ", TL_TrangThai='ChoDuyet', TL_NguoiLapID=?"
                : "UPDATE tblthanhlytaisan SET " + fields + " WHERE TL_ID=?";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getMaPhieu());
            ps.setDate(2, p.getNgayThanhLy());
            ps.setString(3, p.getLyDo());
            ps.setString(4, p.getPhuongThuc());
            ps.setString(5, p.getGhiChu());
            ps.setBigDecimal(6, total);
            ps.setInt(7, p.getId() == 0 ? actorId : p.getId());
            ps.executeUpdate();
            if (p.getId() > 0) return p.getId();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Thiếu ID phiếu thanh lý.");
                return keys.getInt(1);
            }
        }
    }

    public void decide(int id, int version, boolean approve) throws Exception {
        try (Connection c = new DBContext().getConnection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                ThanhLy p = pending(c, id, version);
                if (approve) {
                    BigDecimal total = validate(c, p);
                    if (total.compareTo(p.getTongGiaTri()) != 0)
                        throw new IllegalArgumentException("Tổng giá trị không khớp. Vui lòng sửa và lưu lại phiếu.");
                    String sql = "UPDATE tbltaisan SET TS_TrangThai='DaThanhLy', TS_DangQuanLy=0 WHERE TS_ID=?";
                    try (PreparedStatement ps = c.prepareStatement(sql)) {
                        for (int assetId : p.getChiTiet().keySet()) {
                            ps.setInt(1, assetId);
                            ps.executeUpdate();
                        }
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE tblthanhlytaisan SET TL_TrangThai=? WHERE TL_ID=?")) {
                    ps.setString(1, approve ? "DaDuyet" : "DaHuy");
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }
    }
}
