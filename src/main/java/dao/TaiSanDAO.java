package dao;

import context.DBContext;
import model.TaiSan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TaiSanDAO {
    // Cùng điều kiện giữ tài sản với Bàn giao. Khi sửa phiếu, bỏ qua chính phiếu đó.
    private static final String SELECT = """
            SELECT t.*, m.DMTS_TenDanhMuc,
              EXISTS (SELECT 1 FROM tblchitietcapphat c WHERE c.TS_ID=t.TS_ID
                AND (c.CTCP_TrangThai IS NULL OR c.CTCP_TrangThai IN ('DangHieuLuc','CanDoiSoat','MauThuan'))) dangGiu,
              EXISTS (SELECT 1 FROM tblbaotritaisan b WHERE b.TS_ID=t.TS_ID
                AND b.BT_TrangThai NOT IN ('DaHoanThanh','DaHuy')) baoTri,
              EXISTS (SELECT 1 FROM tblchitietthanhly d JOIN tblthanhlytaisan p ON p.TL_ID=d.TL_ID
                WHERE d.TS_ID=t.TS_ID AND p.TL_TrangThai<>'DaHuy' AND p.TL_ID<>?) coPhieu
            FROM tbltaisan t JOIN tbldanhmuctaisan m ON m.DMTS_ID=t.DMTS_ID
            """;

    public List<TaiSan> getAllTaiSan() throws Exception {
        return search("", 0, "", 0);
    }

    public List<TaiSan> search(String keyword, int danhMucId, String status, int phieuId) throws Exception {
        String sql = SELECT + " WHERE 1=1";
        if (!keyword.isEmpty()) sql += " AND (t.TS_MaTaiSan LIKE ? OR t.TS_TenTaiSan LIKE ? OR t.TS_Serial LIKE ? OR t.TS_ViTri LIKE ?)";
        if (danhMucId > 0) sql += " AND t.DMTS_ID=?";
        if ("NgungQuanLy".equals(status)) sql += " AND t.TS_DangQuanLy=0 AND t.TS_TrangThai<>'DaThanhLy'";
        else if (!status.isEmpty()) {
            sql += " AND t.TS_TrangThai=?";
            if (!"DaThanhLy".equals(status)) sql += " AND t.TS_DangQuanLy=1";
        }
        List<TaiSan> result = new ArrayList<>();
        try (Connection c = new DBContext().getConnection();
             PreparedStatement ps = c.prepareStatement(sql + " ORDER BY t.TS_ID DESC")) {
            ps.setInt(1, phieuId);
            int i = 2;
            if (!keyword.isEmpty()) {
                for (int n = 0; n < 4; n++) ps.setString(i++, "%" + keyword + "%");
            }
            if (danhMucId > 0) ps.setInt(i++, danhMucId);
            if (!status.isEmpty() && !"NgungQuanLy".equals(status)) ps.setString(i, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        }
        return result;
    }

    public TaiSan getTaiSanById(int id) throws Exception {
        try (Connection c = new DBContext().getConnection()) {
            return find(c, id, 0);
        }
    }

    private TaiSan find(Connection c, int id, int phieuId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE t.TS_ID=?")) {
            ps.setInt(1, phieuId);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    TaiSan lock(Connection c, int id, int phieuId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT TS_ID FROM tbltaisan WHERE TS_ID=? FOR UPDATE")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Tài sản không còn tồn tại.");
            }
        }
        return find(c, id, phieuId);
    }

    public void save(TaiSan ts, int version) throws Exception {
        boolean edit = ts.getId() > 0;
        // Trạng thái sử dụng chỉ do nghiệp vụ bàn giao, thu hồi và thanh lý cập nhật.
        String fields = "TS_MaTaiSan=?, TS_TenTaiSan=?, DMTS_ID=?, TS_Serial=?, TS_NgayMua=?, "
                + "TS_NguyenGia=?, TS_HanBaoHanh=?, TS_TinhTrang=?, TS_ViTri=?, TS_MoTa=?, TS_GhiChu=?, TS_DangQuanLy=?";
        String sql = edit ? "UPDATE tbltaisan SET " + fields + " WHERE TS_ID=?"
                          : "INSERT INTO tbltaisan SET " + fields;
        try (Connection c = new DBContext().getConnection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                TaiSan old = edit ? lock(c, ts.getId(), 0) : null;
                if (edit) {
                    checkVersion(old, version);
                    if (old.isDangQuanLy() && !ts.isDangQuanLy() && old.getLyDoKhongTheThanhLy() != null) {
                        throw new IllegalArgumentException("Không thể ngừng quản lý. " + old.getLyDoKhongTheThanhLy());
                    }
                }
                checkCategory(c, ts, old);
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, ts.getMaTaiSan());
                    ps.setString(2, ts.getTenTaiSan());
                    ps.setInt(3, ts.getDanhMucId());
                    ps.setString(4, ts.getSerial());
                    ps.setDate(5, ts.getNgayMua());
                    ps.setBigDecimal(6, ts.getNguyenGia());
                    ps.setDate(7, ts.getHanBaoHanh());
                    ps.setString(8, ts.getTinhTrang());
                    ps.setString(9, ts.getViTri());
                    ps.setString(10, ts.getMoTa());
                    ps.setString(11, ts.getGhiChu());
                    ps.setBoolean(12, ts.isDangQuanLy());
                    if (edit) ps.setInt(13, ts.getId());
                    ps.executeUpdate();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }
    }

    private void checkCategory(Connection c, TaiSan ts, TaiSan old) throws SQLException {
        String sql = "SELECT DMTS_TrangThai, RequireSerial FROM tbldanhmuctaisan WHERE DMTS_ID=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ts.getDanhMucId());
            try (ResultSet rs = ps.executeQuery()) {
                boolean changed = old == null || ts.getDanhMucId() != old.getDanhMucId();
                if (!rs.next() || (changed && !rs.getBoolean("DMTS_TrangThai"))) {
                    throw new IllegalArgumentException("Vui lòng chọn danh mục đang hoạt động.");
                }
                if (rs.getBoolean("RequireSerial") && (ts.getSerial() == null || ts.getSerial().isBlank())) {
                    throw new IllegalArgumentException("Danh mục này yêu cầu số serial.");
                }
            }
        }
    }

    private void checkVersion(TaiSan old, int version) {
        if (old.isDaThanhLy()) throw new IllegalArgumentException("Không thể thay đổi tài sản đã thanh lý.");
        if (old.getVersion() != version) throw new IllegalArgumentException("Tài sản đã thay đổi. Vui lòng tải lại hồ sơ.");
    }

    public void delete(int id, int version) throws Exception {
        try (Connection c = new DBContext().getConnection()) {
            c.setAutoCommit(false);
            try {
                TaiSan old = lock(c, id, 0);
                checkVersion(old, version);
                if (!"ChuaCapPhat".equals(old.getTrangThai())) {
                    throw new IllegalArgumentException("Chỉ có thể xóa tài sản chưa cấp phát.");
                }
                // Khóa ngoại bảo vệ cả lịch sử trong các phiếu đã hủy hoặc đã kết thúc.
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM tbltaisan WHERE TS_ID=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }
    }

    private TaiSan map(ResultSet rs) throws SQLException {
        TaiSan ts = new TaiSan(rs.getInt("TS_ID"), rs.getString("TS_MaTaiSan"), rs.getString("TS_TenTaiSan"),
                rs.getInt("DMTS_ID"), rs.getString("TS_MoTa"), rs.getDate("TS_NgayMua"),
                rs.getBigDecimal("TS_NguyenGia"), rs.getDate("TS_HanBaoHanh"), rs.getString("TS_TinhTrang"),
                rs.getString("TS_TrangThai"), rs.getString("TS_GhiChu"), rs.getTimestamp("TS_NgayTao"),
                rs.getString("TS_Serial"), rs.getString("TS_ViTri"), rs.getBoolean("TS_DangQuanLy"));
        ts.setTenDanhMuc(rs.getString("DMTS_TenDanhMuc"));
        if (ts.isDaThanhLy()) ts.setLyDoKhongTheThanhLy("Tài sản đã thanh lý.");
        else if (!ts.isDangQuanLy()) ts.setLyDoKhongTheThanhLy("Tài sản đã ngừng quản lý.");
        else if (!"ChuaCapPhat".equals(ts.getTrangThai()) || rs.getBoolean("dangGiu"))
            ts.setLyDoKhongTheThanhLy("Cần thu hồi hoặc đối soát bàn giao trước.");
        else if (rs.getBoolean("baoTri")) ts.setLyDoKhongTheThanhLy("Tài sản còn phiếu bảo trì chưa kết thúc.");
        else if (rs.getBoolean("coPhieu")) ts.setLyDoKhongTheThanhLy("Tài sản đã có phiếu thanh lý.");
        return ts;
    }
}
