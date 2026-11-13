package model;

import context.DBContext;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class TaiKhoanDAO {
    public TaiKhoan checkLogin(String username, String password) {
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
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}