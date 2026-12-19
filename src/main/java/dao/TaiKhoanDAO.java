package dao;

import context.DBContext;
import model.PhongBan;
import model.TaiKhoan;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TaiKhoanDAO {
    public TaiKhoan checkLogin(String username, String password) throws Exception {
        String query = "SELECT * FROM tbltaikhoan WHERE TK_TenDangNhap = ? AND TK_MatKhau = ? AND TK_TrangThai = 1";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            
            ps.setString(1, username);
            ps.setString(2, password);
            
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new TaiKhoan(
                        rs.getInt("TK_ID"),
                        rs.getString("TK_TenDangNhap"),
                        rs.getString("TK_MatKhau"),
                        rs.getString("TK_HoTen"),
                        rs.getString("TK_Email"),
                        rs.getString("TK_SoDienThoai"),
                        rs.getString("TK_VaiTro"),
                        rs.getInt("TK_TrangThai"),
                        (Integer) rs.getObject("PB_ID")
                    );
                }
            }
        }
        return null;
    }

    // Không đọc mật khẩu khi lấy dữ liệu cho màn hình quản lý.
    private static final String ACCOUNT_SELECT =
            "SELECT tk.TK_ID, tk.TK_TenDangNhap, tk.TK_HoTen, tk.TK_Email, "
            + "tk.TK_SoDienThoai, tk.TK_VaiTro, tk.TK_TrangThai, tk.TK_NgayTao, "
            + "tk.PB_ID, pb.PB_TenPhongBan FROM tbltaikhoan tk "
            + "LEFT JOIN tblphongban pb ON tk.PB_ID = pb.PB_ID ";

    public Map<String, Long> getAccountCounts() throws Exception {
        String sql = "SELECT COUNT(*) AS total, COUNT(CASE WHEN TK_TrangThai = 1 THEN 1 END) AS active "
                + "FROM tbltaikhoan";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement statement = conn.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            long total = rows.getLong("total");
            long active = rows.getLong("active");
            return Map.of("total", total, "active", active, "locked", total - active);
        }
    }

    public List<TaiKhoan> getTaiKhoans(String keyword, String vaiTro,
            Integer trangThai, Integer phongBanId) throws Exception {
        StringBuilder sql = new StringBuilder(ACCOUNT_SELECT).append("WHERE 1 = 1 ");
        List<Object> parameters = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append("AND (tk.TK_TenDangNhap LIKE ? OR tk.TK_HoTen LIKE ? "
                    + "OR tk.TK_Email LIKE ? OR tk.TK_SoDienThoai LIKE ?) ");
            for (int i = 0; i < 4; i++) {
                parameters.add("%" + keyword + "%");
            }
        }
        if (vaiTro != null && !vaiTro.isEmpty()) {
            sql.append("AND tk.TK_VaiTro = ? ");
            parameters.add(vaiTro);
        }
        if (trangThai != null) {
            sql.append("AND tk.TK_TrangThai = ? ");
            parameters.add(trangThai);
        }
        if (phongBanId != null) {
            sql.append("AND tk.PB_ID = ? ");
            parameters.add(phongBanId);
        }
        sql.append("ORDER BY tk.TK_ID DESC");

        List<TaiKhoan> accounts = new ArrayList<>();
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                ps.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    accounts.add(readAccount(rs));
                }
            }
        }
        return accounts;
    }

    // API từ GitHub, dùng chung truy vấn với bộ lọc phòng ban của bản local.
    public List<TaiKhoan> searchTaiKhoan(String keyword, String vaiTro, String trangThai) throws Exception {
        Integer status = null;
        if (trangThai != null && !trangThai.isBlank()) {
            status = switch (trangThai.trim()) {
                case "true", "1" -> 1;
                case "false", "0" -> 0;
                default -> throw new IllegalArgumentException("Trạng thái không hợp lệ.");
            };
        }
        return getTaiKhoans(keyword == null ? "" : keyword.trim(),
                vaiTro == null ? "" : vaiTro.trim(), status, null);
    }

    // Giữ quy tắc GitHub: chỉ chọn phòng ban hoạt động hoặc giữ phòng ban hiện tại.
    public List<PhongBan> getDepartments(Integer currentPbId) throws Exception {
        List<PhongBan> departments = new ArrayList<>();
        String sql = "SELECT PB_ID, PB_TenPhongBan, PB_TrangThai FROM tblphongban "
                + "WHERE PB_TrangThai = 1 OR PB_ID = ? ORDER BY PB_TenPhongBan";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentPbId == null ? -1 : currentPbId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    departments.add(new PhongBan(rs.getInt("PB_ID"),
                            rs.getString("PB_TenPhongBan"), rs.getBoolean("PB_TrangThai")));
                }
            }
        }
        return departments;
    }

    public TaiKhoan getTaiKhoanById(int id) throws Exception {
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(ACCOUNT_SELECT + "WHERE tk.TK_ID = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? readAccount(rs) : null;
            }
        }
    }

    public Map<Integer, String> getPhongBans() throws Exception {
        Map<Integer, String> departments = new LinkedHashMap<>();
        String sql = "SELECT PB_ID, PB_TenPhongBan FROM tblphongban ORDER BY PB_TenPhongBan";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                departments.put(rs.getInt("PB_ID"), rs.getString("PB_TenPhongBan"));
            }
        }
        return departments;
    }

    public boolean isTenDangNhapExists(String tenDangNhap, int excludedId) throws Exception {
        String sql = "SELECT TK_ID FROM tbltaikhoan WHERE TK_TenDangNhap = ? AND TK_ID <> ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tenDangNhap);
            ps.setInt(2, excludedId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isUsernameExists(String username, int excludeId) throws Exception {
        return isTenDangNhapExists(username, excludeId);
    }

    public boolean isEmailExists(String email, int excludeId) throws Exception {
        if (email == null || email.isBlank()) return false;
        String sql = "SELECT 1 FROM tbltaikhoan WHERE TK_Email = ? AND TK_ID <> ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean insertTaiKhoan(TaiKhoan account) throws Exception {
        return insertTaiKhoan(account, account.getMatKhau());
    }

    public boolean insertTaiKhoan(TaiKhoan account, String password) throws Exception {
        String sql = "INSERT INTO tbltaikhoan (TK_TenDangNhap, TK_HoTen, TK_Email, "
                + "TK_SoDienThoai, TK_VaiTro, TK_TrangThai, PB_ID, TK_MatKhau) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindAccount(ps, account);
            // Giữ tương thích với cơ chế checkLogin hiện có của dự án.
            ps.setString(8, password);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateTaiKhoan(TaiKhoan account) throws Exception {
        return updateTaiKhoan(account, account.getMatKhau());
    }

    public boolean updateTaiKhoan(TaiKhoan account, String password) throws Exception {
        boolean changePassword = password != null && !password.isEmpty();
        String sql = "UPDATE tbltaikhoan SET TK_TenDangNhap = ?, TK_HoTen = ?, TK_Email = ?, "
                + "TK_SoDienThoai = ?, TK_VaiTro = ?, TK_TrangThai = ?, PB_ID = ?"
                + (changePassword ? ", TK_MatKhau = ?" : "") + " WHERE TK_ID = ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindAccount(ps, account);
            int index = 8;
            if (changePassword) {
                ps.setString(index++, password);
            }
            ps.setInt(index, account.getTkId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateTrangThai(int id, int trangThai) throws Exception {
        String sql = "UPDATE tbltaikhoan SET TK_TrangThai = ? WHERE TK_ID = ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, trangThai);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    public String deleteTaiKhoan(int id) throws Exception {
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM tbltaikhoan WHERE TK_ID = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0 ? null : "Tài khoản không còn tồn tại. Vui lòng tải lại danh sách.";
        } catch (SQLException e) {
            if (e.getErrorCode() == 1451) {
                return "Tài khoản có lịch sử liên quan nên không thể xóa. Có thể khóa tài khoản để giữ lịch sử.";
            }
            throw e;
        }
    }

    private TaiKhoan readAccount(ResultSet rs) throws SQLException {
        TaiKhoan account = new TaiKhoan();
        account.setTkId(rs.getInt("TK_ID"));
        account.setTenDangNhap(rs.getString("TK_TenDangNhap"));
        account.setHoTen(rs.getString("TK_HoTen"));
        account.setEmail(rs.getString("TK_Email"));
        account.setSoDienThoai(rs.getString("TK_SoDienThoai"));
        account.setVaiTro(rs.getString("TK_VaiTro"));
        account.setTrangThai(rs.getInt("TK_TrangThai"));
        int phongBanId = rs.getInt("PB_ID");
        account.setPbId(rs.wasNull() ? null : phongBanId);
        account.setTenPhongBan(rs.getString("PB_TenPhongBan"));
        account.setNgayTao(rs.getTimestamp("TK_NgayTao"));
        return account;
    }

    private void bindAccount(PreparedStatement ps, TaiKhoan account) throws SQLException {
        ps.setString(1, account.getTenDangNhap());
        ps.setString(2, account.getHoTen());
        ps.setString(3, account.getEmail());
        ps.setString(4, account.getSoDienThoai());
        ps.setString(5, account.getVaiTro());
        ps.setInt(6, account.getTrangThai());
        if (account.getPbId() == null) {
            ps.setNull(7, Types.INTEGER);
        } else {
            ps.setInt(7, account.getPbId());
        }
    }
}
