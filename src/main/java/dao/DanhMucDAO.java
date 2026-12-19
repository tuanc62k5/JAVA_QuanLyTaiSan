package dao;

import context.DBContext;
import model.DanhMuc;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DanhMucDAO {
    private static final String SELECT_COLUMNS = "SELECT DMTS_ID, DMTS_MaDanhMuc, DMTS_TenDanhMuc, "
            + "DMTS_MoTa, DMTS_NgayTao, DMTS_TrangThai, Version FROM tbldanhmuctaisan ";

    public List<DanhMuc> searchDanhMuc(String keyword, Boolean active) throws Exception {
        StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append("WHERE 1=1");
        boolean searching = keyword != null && !keyword.isBlank();
        if (searching) sql.append(" AND (DMTS_MaDanhMuc LIKE ? OR DMTS_TenDanhMuc LIKE ?)");
        if (active != null) sql.append(" AND DMTS_TrangThai = ?");
        sql.append(" ORDER BY DMTS_ID DESC");
        List<DanhMuc> categories = new ArrayList<>();
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int index = 1;
            if (searching) {
                ps.setString(index++, "%" + keyword.trim() + "%");
                ps.setString(index++, "%" + keyword.trim() + "%");
            }
            if (active != null) ps.setBoolean(index, active);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) categories.add(mapRow(rs));
            }
        }
        return categories;
    }

    public DanhMuc getDanhMucById(int id) throws Exception {
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_COLUMNS + "WHERE DMTS_ID = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapRow(rs) : null; }
        }
    }

    public boolean isCodeExists(String code, int excludeId) throws Exception {
        String sql = "SELECT 1 FROM tbldanhmuctaisan WHERE DMTS_MaDanhMuc = ? AND DMTS_ID <> ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean insertDanhMuc(DanhMuc category, int actorId) throws Exception {
        String sql = "INSERT INTO tbldanhmuctaisan "
                + "(DMTS_MaDanhMuc, DMTS_TenDanhMuc, DMTS_MoTa, DMTS_TrangThai, CreatedById) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFields(ps, category);
            ps.setInt(5, actorId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean updateDanhMuc(DanhMuc category, int actorId) throws Exception {
        // Không ghi đè các thiết lập phân cấp, bảo hành, thuộc tính của module khác.
        String sql = "UPDATE tbldanhmuctaisan SET DMTS_MaDanhMuc = ?, DMTS_TenDanhMuc = ?, "
                + "DMTS_MoTa = ?, DMTS_TrangThai = ?, UpdatedById = ?, UpdatedAt = CURRENT_TIMESTAMP(6), "
                + "Version = Version + 1 WHERE DMTS_ID = ? AND Version = ?";
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFields(ps, category);
            ps.setInt(5, actorId);
            ps.setInt(6, category.getDmtsId());
            ps.setLong(7, category.getVersion());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean hasAssets(int id) throws Exception {
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM tbltaisan WHERE DMTS_ID = ? LIMIT 1")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean deleteDanhMuc(int id) throws Exception {
        // Trigger và khóa ngoại vẫn bảo vệ mọi liên kết, kể cả khi dữ liệu thay đổi đồng thời.
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM tbldanhmuctaisan WHERE DMTS_ID = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    private void bindFields(PreparedStatement ps, DanhMuc category) throws SQLException {
        ps.setString(1, category.getMaDanhMuc());
        ps.setString(2, category.getTenDanhMuc());
        ps.setString(3, category.getMoTa());
        ps.setBoolean(4, category.isTrangThai());
    }

    private DanhMuc mapRow(ResultSet rs) throws SQLException {
        DanhMuc category = new DanhMuc();
        category.setDmtsId(rs.getInt("DMTS_ID"));
        category.setMaDanhMuc(rs.getString("DMTS_MaDanhMuc"));
        category.setTenDanhMuc(rs.getString("DMTS_TenDanhMuc"));
        category.setMoTa(rs.getString("DMTS_MoTa"));
        // DATETIME lưu giờ địa phương, không mang múi giờ như một thời điểm UTC.
        LocalDateTime createdAt = rs.getObject("DMTS_NgayTao", LocalDateTime.class);
        category.setNgayTao(createdAt == null ? null : Timestamp.valueOf(createdAt));
        category.setTrangThai(rs.getBoolean("DMTS_TrangThai"));
        category.setVersion(rs.getLong("Version"));
        return category;
    }
}
