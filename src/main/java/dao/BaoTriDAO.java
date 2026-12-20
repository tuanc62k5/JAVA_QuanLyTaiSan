package dao;

import context.DBContext;
import model.BaoTri;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BaoTriDAO {

	private static final String SELECT = "SELECT b.*, t.TS_MaTaiSan, t.TS_TenTaiSan, k.TK_HoTen "
			+ "FROM tblbaotritaisan b " + "JOIN tbltaisan t ON b.TS_ID = t.TS_ID "
			+ "JOIN tbltaikhoan k ON b.BT_NguoiLapID = k.TK_ID";

	private Connection open() throws SQLException {
		try {
			Connection conn = new DBContext().getConnection();

			if (conn == null) {
				throw new SQLException("Không thể kết nối CSDL");
			}

			return conn;

		} catch (Exception e) {
			throw new SQLException("Lỗi kết nối CSDL", e);
		}
	}

	private BaoTri map(ResultSet rs) throws SQLException {
		BaoTri bt = new BaoTri();

		bt.setBtId(rs.getInt("BT_ID"));
		bt.setTsId(rs.getInt("TS_ID"));
		bt.setMaPhieu(rs.getString("BT_MaPhieu"));
		bt.setNgayBaoTri(rs.getDate("BT_NgayBaoTri"));
		bt.setNgayHoanThanh(rs.getDate("BT_NgayHoanThanh"));
		bt.setDonViBaoTri(rs.getString("BT_DonViBaoTri"));
		bt.setChiPhi(rs.getBigDecimal("BT_ChiPhi"));
		bt.setNoiDung(rs.getString("BT_NoiDung"));
		bt.setLyDo(rs.getString("BT_LyDo"));
		bt.setGhiChu(rs.getString("BT_GhiChu"));

		String status = rs.getString("BT_TrangThai");
		bt.setTrangThai("DaHoanThanh".equals(status) ? "HoanThanh" : status);

		bt.setNguoiLapId(rs.getInt("BT_NguoiLapID"));
		bt.setMaTaiSan(rs.getString("TS_MaTaiSan"));
		bt.setTenTaiSan(rs.getString("TS_TenTaiSan"));
		bt.setTenNguoiLap(rs.getString("TK_HoTen"));

		return bt;
	}

	public List<BaoTri> getAll(String keyword, Integer taiSanId, String trangThai) throws SQLException {

		List<BaoTri> list = new ArrayList<>();

		StringBuilder sql = new StringBuilder(SELECT + " WHERE 1=1");

		List<Object> params = new ArrayList<>();

		if (keyword != null && !keyword.isEmpty()) {
			sql.append(" AND (b.BT_MaPhieu LIKE ? " + "OR t.TS_MaTaiSan LIKE ? " + "OR t.TS_TenTaiSan LIKE ? "
					+ "OR b.BT_DonViBaoTri LIKE ?)");

			for (int i = 0; i < 4; i++) {
				params.add("%" + keyword + "%");
			}
		}

		if (taiSanId != null) {
			sql.append(" AND b.TS_ID = ?");
			params.add(taiSanId);
		}

		if ("HoanThanh".equals(trangThai)) {
			sql.append(" AND b.BT_TrangThai " + "IN ('HoanThanh', 'DaHoanThanh')");

		} else if (trangThai != null && !trangThai.isEmpty()) {
			sql.append(" AND b.BT_TrangThai = ?");
			params.add(trangThai);
		}

		sql.append(" ORDER BY b.BT_ID DESC");

		try (Connection conn = open(); PreparedStatement ps = conn.prepareStatement(sql.toString())) {

			for (int i = 0; i < params.size(); i++) {
				ps.setObject(i + 1, params.get(i));
			}

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(map(rs));
				}
			}
		}

		return list;
	}

	public BaoTri getById(int id) throws SQLException {

		String sql = SELECT + " WHERE b.BT_ID = ?";

		try (Connection conn = open(); PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, id);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					return map(rs);
				}
			}
		}

		return null;
	}

	public static class TaiSanOption {

		private final int tsId;
		private final String displayText;

		public TaiSanOption(int tsId, String displayText) {
			this.tsId = tsId;
			this.displayText = displayText;
		}

		public int getTsId() {
			return tsId;
		}

		public String getDisplayText() {
			return displayText;
		}
	}

	public List<TaiSanOption> getTaiSans() throws SQLException {

		List<TaiSanOption> list = new ArrayList<>();

		String sql = "SELECT TS_ID, TS_MaTaiSan, TS_TenTaiSan " + "FROM tbltaisan ORDER BY TS_MaTaiSan";

		try (Connection conn = open();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			while (rs.next()) {
				list.add(new TaiSanOption(rs.getInt("TS_ID"),
						rs.getString("TS_MaTaiSan") + " - " + rs.getString("TS_TenTaiSan")));
			}
		}

		return list;
	}

	public boolean existsMaPhieu(String maPhieu, int id) throws SQLException {

		String sql = "SELECT 1 FROM tblbaotritaisan " + "WHERE BT_MaPhieu = ? AND BT_ID <> ?";

		try (Connection conn = open(); PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setString(1, maPhieu);
			ps.setInt(2, id);

			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	private void bind(PreparedStatement ps, BaoTri bt) throws SQLException {

		ps.setInt(1, bt.getTsId());
		ps.setString(2, bt.getMaPhieu());
		ps.setDate(3, bt.getNgayBaoTri());
		ps.setDate(4, bt.getNgayHoanThanh());
		ps.setString(5, bt.getDonViBaoTri());
		ps.setBigDecimal(6, bt.getChiPhi());
		ps.setString(7, bt.getNoiDung());
		ps.setString(8, bt.getLyDo());
		ps.setString(9, bt.getGhiChu());
		ps.setString(10, bt.getTrangThai());
	}

	public boolean insert(BaoTri bt) throws SQLException {

		String sql = "INSERT INTO tblbaotritaisan " + "(TS_ID, BT_MaPhieu, BT_NgayBaoTri, "
				+ "BT_NgayHoanThanh, BT_DonViBaoTri, " + "BT_ChiPhi, BT_NoiDung, BT_LyDo, "
				+ "BT_GhiChu, BT_TrangThai, BT_NguoiLapID) " + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

		try (Connection conn = open(); PreparedStatement ps = conn.prepareStatement(sql)) {

			bind(ps, bt);
			ps.setInt(11, bt.getNguoiLapId());

			return ps.executeUpdate() == 1;
		}
	}

	public boolean update(BaoTri bt) throws SQLException {

		String sql = "UPDATE tblbaotritaisan SET " + "TS_ID = ?, BT_MaPhieu = ?, "
				+ "BT_NgayBaoTri = ?, BT_NgayHoanThanh = ?, " + "BT_DonViBaoTri = ?, BT_ChiPhi = ?, "
				+ "BT_NoiDung = ?, BT_LyDo = ?, " + "BT_GhiChu = ?, BT_TrangThai = ? " + "WHERE BT_ID = ?";

		try (Connection conn = open(); PreparedStatement ps = conn.prepareStatement(sql)) {

			bind(ps, bt);
			ps.setInt(11, bt.getBtId());

			return ps.executeUpdate() == 1;
		}
	}

	public boolean delete(int id) throws SQLException {

		String sql = "DELETE FROM tblbaotritaisan WHERE BT_ID = ?";

		try (Connection conn = open(); PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, id);

			return ps.executeUpdate() == 1;
		}
	}
}