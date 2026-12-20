package controller;

import dao.BaoTriDAO;
import dao.TaiKhoanDAO;
import model.BaoTri;
import model.TaiKhoan;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@WebServlet("/admin/baotri")
public class BaoTriController extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final String VIEW = "/WEB-INF/views/admin/baotri/";
	private static final String CSRF = "baoTriCsrfToken";

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		try {

			if (requireAdmin(request, response) == null) {
				return;
			}

			HttpSession session = request.getSession();

			synchronized (session) {
				if (session.getAttribute(CSRF) == null) {
					session.setAttribute(CSRF, UUID.randomUUID().toString());
				}
			}

			BaoTriDAO dao = new BaoTriDAO();

			String action = text(request, "action");

			switch (action) {

			case "":
			case "index":
			case "list":
				showList(request, response, dao);
				break;

			case "create":
				BaoTri bt = new BaoTri();

				bt.setNgayBaoTri(Date.valueOf(LocalDate.now()));
				bt.setChiPhi(BigDecimal.ZERO);
				bt.setTrangThai("ChoXuLy");

				if (!text(request, "taiSanId").isEmpty()) {
					bt.setTsId(id(request, "taiSanId"));
				}

				showForm(request, response, dao, bt);
				break;

			case "edit":
			case "details":

				BaoTri item = dao.getById(id(request, "id"));

				if (item == null) {
					response.sendError(404);
					return;
				}

				if ("edit".equals(action)) {
					showForm(request, response, dao, item);
				} else {
					request.setAttribute("bt", item);
					request.getRequestDispatcher(VIEW + "details.jsp").forward(request, response);
				}

				break;

			default:
				response.sendError(400);
			}

		} catch (IllegalArgumentException e) {
			response.sendError(400, "Tham số không hợp lệ.");

		} catch (Exception e) {
			databaseError(response, e);
		}
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		try {

			TaiKhoan account = requireAdmin(request, response);

			if (account == null) {
				return;
			}

			HttpSession session = request.getSession(false);

			Object csrf = session.getAttribute(CSRF);

			if (!(csrf instanceof String) || !csrf.equals(request.getParameter("csrfToken"))) {
				response.sendError(403, "Phiên biểu mẫu không hợp lệ.");
				return;
			}

			BaoTriDAO dao = new BaoTriDAO();

			String action = text(request, "action");

			if ("delete".equals(action)) {

				if (!dao.delete(id(request, "btId"))) {
					response.sendError(404);
					return;
				}

				session.setAttribute("baoTriSuccessMsg", "Xóa phiếu bảo trì thành công.");

				redirect(request, response);
				return;
			}

			if (!"create".equals(action) && !"edit".equals(action)) {
				response.sendError(400);
				return;
			}

			boolean editing = "edit".equals(action);

			BaoTri bt = new BaoTri();

			if (editing) {

				BaoTri old = dao.getById(id(request, "btId"));

				if (old == null) {
					response.sendError(404);
					return;
				}

				bt.setBtId(old.getBtId());
				bt.setNguoiLapId(old.getNguoiLapId());

			} else {

				bt.setNguoiLapId(account.getTkId());
			}

			bt.setMaPhieu(text(request, "maPhieu"));
			bt.setDonViBaoTri(text(request, "donViBaoTri"));
			bt.setNoiDung(text(request, "noiDung"));
			bt.setLyDo(text(request, "lyDo"));
			bt.setGhiChu(text(request, "ghiChu"));
			bt.setTrangThai(text(request, "trangThai"));

			try {

				bt.setTsId(id(request, "tsId"));
				bt.setNgayBaoTri(date(request, "ngayBaoTri"));
				bt.setNgayHoanThanh(date(request, "ngayHoanThanh"));

				String chiPhi = text(request, "chiPhi");

				bt.setChiPhi(chiPhi.isEmpty() ? BigDecimal.ZERO : new BigDecimal(chiPhi));

				validate(bt, dao);

			} catch (IllegalArgumentException e) {

				request.setAttribute("error", e.getMessage());

				showForm(request, response, dao, bt);
				return;
			}

			try {

				boolean success = editing ? dao.update(bt) : dao.insert(bt);

				if (!success) {
					request.setAttribute("error", "Không thể lưu phiếu bảo trì.");

					showForm(request, response, dao, bt);
					return;
				}

			} catch (SQLException e) {

				if (e.getErrorCode() == 1062 || e.getErrorCode() == 1452) {

					request.setAttribute("error", e.getErrorCode() == 1062 ? "Mã phiếu bảo trì đã tồn tại."
							: "Tài sản hoặc tài khoản không tồn tại.");

					showForm(request, response, dao, bt);
					return;
				}

				throw e;
			}

			session.setAttribute("baoTriSuccessMsg",
					editing ? "Cập nhật phiếu bảo trì thành công." : "Thêm phiếu bảo trì thành công.");

			redirect(request, response);

		} catch (IllegalArgumentException e) {

			response.sendError(400, "Tham số không hợp lệ.");

		} catch (Exception e) {

			databaseError(response, e);
		}
	}

	private void showList(HttpServletRequest request, HttpServletResponse response, BaoTriDAO dao) throws Exception {

		String keyword = text(request, "keyword");
		String trangThai = text(request, "trangThai");

		if (keyword.length() > 150 || (!trangThai.isEmpty() && !validStatus(trangThai))) {
			throw new IllegalArgumentException();
		}

		Integer taiSanId = text(request, "taiSanId").isEmpty() ? null : id(request, "taiSanId");

		List<BaoTri> list = dao.getAll(keyword, taiSanId, trangThai);

		BigDecimal tongChiPhi = BigDecimal.ZERO;

		for (BaoTri bt : list) {
			if (bt.getChiPhi() != null) {
				tongChiPhi = tongChiPhi.add(bt.getChiPhi());
			}
		}

		request.setAttribute("listBaoTri", list);
		request.setAttribute("listTaiSan", dao.getTaiSans());
		request.setAttribute("keyword", keyword);
		request.setAttribute("taiSanId", taiSanId);
		request.setAttribute("trangThai", trangThai);
		request.setAttribute("tongChiPhi", tongChiPhi);

		request.getRequestDispatcher(VIEW + "index.jsp").forward(request, response);
	}

	private void showForm(HttpServletRequest request, HttpServletResponse response, BaoTriDAO dao, BaoTri bt)
			throws Exception {

		request.setAttribute("bt", bt);
		request.setAttribute("listTaiSan", dao.getTaiSans());

		request.getRequestDispatcher(VIEW + "form.jsp").forward(request, response);
	}

	private void validate(BaoTri bt, BaoTriDAO dao) throws SQLException {

		if (bt.getMaPhieu().isEmpty() || bt.getMaPhieu().length() > 30) {
			throw new IllegalArgumentException("Mã phiếu bắt buộc và tối đa 30 ký tự.");
		}

		if (bt.getNgayBaoTri() == null) {
			throw new IllegalArgumentException("Vui lòng nhập ngày bảo trì.");
		}

		if (bt.getLyDo().isEmpty()) {
			throw new IllegalArgumentException("Vui lòng nhập lý do bảo trì.");
		}

		if (bt.getDonViBaoTri().length() > 150) {
			throw new IllegalArgumentException("Đơn vị bảo trì không quá 150 ký tự.");
		}

		if (!validStatus(bt.getTrangThai())) {
			throw new IllegalArgumentException("Trạng thái không hợp lệ.");
		}

		if ("HoanThanh".equals(bt.getTrangThai()) && bt.getNgayHoanThanh() == null) {

			bt.setNgayHoanThanh(Date.valueOf(LocalDate.now()));
		}

		if (bt.getNgayHoanThanh() != null && bt.getNgayHoanThanh().before(bt.getNgayBaoTri())) {

			throw new IllegalArgumentException("Ngày hoàn thành không được nhỏ hơn ngày bảo trì.");
		}

		BigDecimal cost = bt.getChiPhi();

		if (cost.signum() < 0 || cost.compareTo(new BigDecimal("9999999999999.99")) > 0
				|| cost.stripTrailingZeros().scale() > 2) {

			throw new IllegalArgumentException("Chi phí bảo trì không hợp lệ.");
		}

		if (dao.getTaiSans().stream().noneMatch(ts -> ts.getTsId() == bt.getTsId())) {

			throw new IllegalArgumentException("Tài sản không tồn tại.");
		}

		if (dao.existsMaPhieu(bt.getMaPhieu(), bt.getBtId())) {
			throw new IllegalArgumentException("Mã phiếu bảo trì đã tồn tại.");
		}
	}

	private boolean validStatus(String status) {

		return "ChoXuLy".equals(status) || "DangBaoTri".equals(status) || "HoanThanh".equals(status)
				|| "Huy".equals(status);
	}

	private TaiKhoan requireAdmin(HttpServletRequest request, HttpServletResponse response) throws Exception {

		HttpSession session = request.getSession(false);

		TaiKhoan account = session == null ? null : (TaiKhoan) session.getAttribute("account");

		if (account == null) {
			response.sendRedirect(request.getContextPath() + "/login");
			return null;
		}

		TaiKhoan current = new TaiKhoanDAO().getTaiKhoanById(account.getTkId());

		if (current == null || current.getTrangThai() != 1 || !"Admin".equalsIgnoreCase(current.getVaiTro())) {

			response.sendError(403);
			return null;
		}

		return current;
	}

	private String text(HttpServletRequest request, String name) {

		String value = request.getParameter(name);

		return value == null ? "" : value.trim();
	}

	private int id(HttpServletRequest request, String name) {

		try {
			int value = Integer.parseInt(text(request, name));

			if (value > 0) {
				return value;
			}

		} catch (NumberFormatException e) {
		}

		throw new IllegalArgumentException("ID không hợp lệ.");
	}

	private Date date(HttpServletRequest request, String name) {

		String value = text(request, name);

		if (value.isEmpty()) {
			return null;
		}

		try {
			return Date.valueOf(LocalDate.parse(value));

		} catch (RuntimeException e) {

			throw new IllegalArgumentException("Ngày nhập không hợp lệ.");
		}
	}

	private void redirect(HttpServletRequest request, HttpServletResponse response) throws IOException {

		response.sendRedirect(request.getContextPath() + "/admin/baotri");
	}

	private void databaseError(HttpServletResponse response, Exception e) throws IOException {

		log("Lỗi xử lý bảo trì tài sản", e);

		if (!response.isCommitted()) {
			response.sendError(500, "Không thể xử lý dữ liệu bảo trì.");
		}
	}
}