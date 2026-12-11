package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import context.DBContext;
import model.PhongBan;
import model.TaiKhoan;

public class TaiKhoanDAO {

    public TaiKhoan checkLogin(String username, String password) {
        String query = "SELECT * FROM tbltaikhoan WHERE TK_TenDangNhap = ? AND TK_MatKhau = ? AND TK_TrangThai = 1";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            
            ps.setString(1, username);
            ps.setString(2, password);
            
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<TaiKhoan> searchTaiKhoan(String keyword, String vaiTro, String trangThai) {
        List<TaiKhoan> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM tbltaikhoan WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append("AND (TK_TenDangNhap LIKE ? OR TK_HoTen LIKE ? OR TK_Email LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }

        if (vaiTro != null && !vaiTro.trim().isEmpty()) {
            sql.append("AND TK_VaiTro = ? ");
            params.add(vaiTro.trim());
        }

        if (trangThai != null && !trangThai.trim().isEmpty()) {
            sql.append("AND TK_TrangThai = ? ");
            params.add("true".equalsIgnoreCase(trangThai) || "1".equals(trangThai) ? 1 : 0);
        }

        sql.append("ORDER BY TK_ID DESC");

        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<PhongBan> getDepartments(Integer currentPbId) {
        List<PhongBan> list = new ArrayList<>();
        String query = "SELECT PB_ID, PB_TenPhongBan, PB_TrangThai FROM tblphongban " +
                       "WHERE PB_TrangThai = 1 OR PB_ID = ? ORDER BY PB_TenPhongBan ASC";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setInt(1, currentPbId != null ? currentPbId : -1);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PhongBan(
                        rs.getInt("PB_ID"),
                        rs.getString("PB_TenPhongBan"),
                        rs.getBoolean("PB_TrangThai")
                    ));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public TaiKhoan getTaiKhoanById(int id) {
        String query = "SELECT * FROM tbltaikhoan WHERE TK_ID = ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean isUsernameExists(String username, int excludeId) {
        String query = "SELECT COUNT(*) FROM tbltaikhoan WHERE TK_TenDangNhap = ? AND TK_ID != ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, username);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean isEmailExists(String email, int excludeId) {
        if (email == null || email.trim().isEmpty()) return false;
        String query = "SELECT COUNT(*) FROM tbltaikhoan WHERE TK_Email = ? AND TK_ID != ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, email.trim());
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean insertTaiKhoan(TaiKhoan tk) {
        String query = "INSERT INTO tbltaikhoan (TK_TenDangNhap, TK_MatKhau, TK_HoTen, TK_Email, TK_SoDienThoai, TK_VaiTro, TK_TrangThai, PB_ID, TK_NgayTao) " +
                       "VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, tk.getTenDangNhap());
            ps.setString(2, tk.getMatKhau());
            ps.setString(3, tk.getHoTen());
            ps.setString(4, tk.getEmail());
            ps.setString(5, tk.getSoDienThoai());
            ps.setString(6, tk.getVaiTro());
            ps.setInt(7, tk.getTrangThai());
            if (tk.getPbId() != null) ps.setInt(8, tk.getPbId());
            else ps.setNull(8, Types.INTEGER);

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean updateTaiKhoan(TaiKhoan tk) {
        boolean changePass = (tk.getMatKhau() != null && !tk.getMatKhau().trim().isEmpty());
        String query = changePass
            ? "UPDATE tbltaikhoan SET TK_TenDangNhap = ?, TK_MatKhau = ?, TK_HoTen = ?, TK_Email = ?, TK_SoDienThoai = ?, TK_VaiTro = ?, TK_TrangThai = ?, PB_ID = ? WHERE TK_ID = ?"
            : "UPDATE tbltaikhoan SET TK_TenDangNhap = ?, TK_HoTen = ?, TK_Email = ?, TK_SoDienThoai = ?, TK_VaiTro = ?, TK_TrangThai = ?, PB_ID = ? WHERE TK_ID = ?";

        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            int idx = 1;
            ps.setString(idx++, tk.getTenDangNhap());
            if (changePass) {
                ps.setString(idx++, tk.getMatKhau());
            }
            ps.setString(idx++, tk.getHoTen());
            ps.setString(idx++, tk.getEmail());
            ps.setString(idx++, tk.getSoDienThoai());
            ps.setString(idx++, tk.getVaiTro());
            ps.setInt(idx++, tk.getTrangThai());
            if (tk.getPbId() != null) ps.setInt(idx++, tk.getPbId());
            else ps.setNull(idx++, Types.INTEGER);
            ps.setInt(idx, tk.getTkId());

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public String deleteTaiKhoan(int id) {
        String query = "DELETE FROM tbltaikhoan WHERE TK_ID = ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setInt(1, id);
            ps.executeUpdate();
            return null;
        } catch (SQLIntegrityConstraintViolationException ex) {
            return "Tài khoản có lịch sử liên quan nên không thể xóa. Có thể khóa tài khoản để giữ lịch sử.";
        } catch (Exception e) {
            e.printStackTrace();
            return "Đã xảy ra lỗi hệ thống khi xóa tài khoản.";
        }
    }

    private TaiKhoan mapRow(ResultSet rs) throws SQLException {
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