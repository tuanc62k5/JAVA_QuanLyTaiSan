package dao;

import context.DBContext;
import model.TaiSan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class TaiSanDAO {

    public List<TaiSan> getAllTaiSan() {

        List<TaiSan> list = new ArrayList<>();

        String query = "SELECT "
                + "TS_ID, TS_MaTaiSan, TS_TenTaiSan, DMTS_ID, "
                + "TS_MoTa, TS_NgayMua, TS_NguyenGia, "
                + "TS_HanBaoHanh, TS_TinhTrang, TS_TrangThai, "
                + "TS_GhiChu, TS_NgayTao, TS_Serial, "
                + "TS_ViTri, TS_DangQuanLy "
                + "FROM tbltaisan";

        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                TaiSan ts = new TaiSan();

                ts.setId(rs.getInt("TS_ID"));
                ts.setMaTaiSan(rs.getString("TS_MaTaiSan"));
                ts.setTenTaiSan(rs.getString("TS_TenTaiSan"));
                ts.setDanhMucId(rs.getInt("DMTS_ID"));
                ts.setMoTa(rs.getString("TS_MoTa"));
                ts.setNgayMua(rs.getDate("TS_NgayMua"));
                ts.setNguyenGia(rs.getBigDecimal("TS_NguyenGia"));
                ts.setHanBaoHanh(rs.getDate("TS_HanBaoHanh"));
                ts.setTinhTrang(rs.getString("TS_TinhTrang"));
                ts.setTrangThai(rs.getString("TS_TrangThai"));
                ts.setGhiChu(rs.getString("TS_GhiChu"));
                ts.setNgayTao(rs.getTimestamp("TS_NgayTao"));
                ts.setSerial(rs.getString("TS_Serial"));
                ts.setViTri(rs.getString("TS_ViTri"));
                ts.setDangQuanLy(rs.getBoolean("TS_DangQuanLy"));

                list.add(ts);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }
}