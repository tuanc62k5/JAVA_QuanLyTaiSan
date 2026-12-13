package dao;

import context.DBContext;
import model.PhongBan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PhongBanDAO {
    public List<PhongBan> searchPhongBan(String keyword, Boolean trangThai) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT * FROM tblphongban WHERE 1=1");
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        if (hasKeyword) {
            sql.append(" AND (PB_MaPhongBan LIKE ? OR PB_TenPhongBan LIKE ? OR PB_NguoiPhuTrach LIKE ?)");
        }
        if (trangThai != null) {
            sql.append(" AND PB_TrangThai = ?");
        }
        sql.append(" ORDER BY PB_ID DESC");

        List<PhongBan> departments = new ArrayList<>();
        try (Connection connection = new DBContext().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = 1;
            if (hasKeyword) {
                String pattern = "%" + keyword.trim() + "%";
                statement.setString(index++, pattern);
                statement.setString(index++, pattern);
                statement.setString(index++, pattern);
            }
            if (trangThai != null) {
                statement.setBoolean(index, trangThai);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    departments.add(mapRow(rows));
                }
            }
        }
        return departments;
    }

    public PhongBan getPhongBanById(int id) throws Exception {
        try (Connection connection = new DBContext().getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM tblphongban WHERE PB_ID = ?")) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? mapRow(rows) : null;
            }
        }
    }

    public boolean isCodeExists(String code, int excludeId) throws Exception {
        String sql = "SELECT 1 FROM tblphongban WHERE PB_MaPhongBan = ? AND PB_ID <> ?";
        try (Connection connection = new DBContext().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            statement.setInt(2, excludeId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    public boolean insertPhongBan(PhongBan department) throws Exception {
        String sql = "INSERT INTO tblphongban (PB_MaPhongBan, PB_TenPhongBan, PB_DiaChi, "
                + "PB_SoDienThoai, PB_NguoiPhuTrach, PB_TrangThai) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = new DBContext().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setFields(statement, department);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean updatePhongBan(PhongBan department) throws Exception {
        String sql = "UPDATE tblphongban SET PB_MaPhongBan = ?, PB_TenPhongBan = ?, PB_DiaChi = ?, "
                + "PB_SoDienThoai = ?, PB_NguoiPhuTrach = ?, PB_TrangThai = ? WHERE PB_ID = ?";
        try (Connection connection = new DBContext().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setFields(statement, department);
            statement.setInt(7, department.getPbId());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean deletePhongBan(int id) throws Exception {
        // Let MySQL enforce all references, including allocation and inventory history.
        try (Connection connection = new DBContext().getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM tblphongban WHERE PB_ID = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private void setFields(PreparedStatement statement, PhongBan department) throws SQLException {
        statement.setString(1, department.getMaPhongBan());
        statement.setString(2, department.getTenPhongBan());
        statement.setString(3, department.getDiaChi());
        statement.setString(4, department.getSoDienThoai());
        statement.setString(5, department.getNguoiPhuTrach());
        statement.setBoolean(6, department.isTrangThai());
    }

    private PhongBan mapRow(ResultSet rows) throws SQLException {
        PhongBan department = new PhongBan(rows.getInt("PB_ID"), rows.getString("PB_TenPhongBan"),
                rows.getBoolean("PB_TrangThai"));
        department.setMaPhongBan(rows.getString("PB_MaPhongBan"));
        department.setDiaChi(rows.getString("PB_DiaChi"));
        department.setSoDienThoai(rows.getString("PB_SoDienThoai"));
        department.setNguoiPhuTrach(rows.getString("PB_NguoiPhuTrach"));
        department.setNgayTao(rows.getTimestamp("PB_NgayTao"));
        return department;
    }
}
