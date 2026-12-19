package controller;

import dao.PhongBanDAO;
import model.PhongBan;
import model.TaiKhoan;

import java.io.IOException;
import java.sql.SQLException;
import java.util.UUID;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "PhongBanController", urlPatterns = {"/admin/phongban"})
public class PhongBanController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final String BASE_PATH = "/admin/phongban";
    private static final String VIEWS = "/WEB-INF/views/admin/phongban/";
    private final PhongBanDAO phongBanDAO = new PhongBanDAO();

    private boolean isAdmin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        TaiKhoan account = session == null ? null : (TaiKhoan) session.getAttribute("account");
        if (account == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        if (!"Admin".equalsIgnoreCase(account.getVaiTro())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!isAdmin(request, response)) return;
        HttpSession session = request.getSession();
        if (session.getAttribute("phongBanCsrfToken") == null) {
            session.setAttribute("phongBanCsrfToken", UUID.randomUUID().toString());
        }

        String action = parameter(request, "action");
        try {
            switch (action) {
                case "":
                case "index":
                    String keyword = parameter(request, "keyword");
                    String status = parameter(request, "trangThai");
                    if (!status.isEmpty() && !"true".equals(status) && !"false".equals(status)) {
                        response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Trạng thái không hợp lệ.");
                        return;
                    }
                    Boolean active = status.isEmpty() ? null : Boolean.valueOf(status);
                    request.setAttribute("listPhongBan", phongBanDAO.searchPhongBan(keyword, active));
                    request.setAttribute("keyword", keyword);
                    request.setAttribute("trangThai", status);
                    request.getRequestDispatcher(VIEWS + "index.jsp").forward(request, response);
                    break;
                case "create":
                    PhongBan newDepartment = new PhongBan();
                    newDepartment.setTrangThai(true);
                    showForm(request, response, newDepartment, false, null);
                    break;
                case "edit":
                    Integer id = parseId(request.getParameter("id"));
                    if (id == null) {
                        response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Mã định danh phòng ban không hợp lệ.");
                        return;
                    }
                    PhongBan department = phongBanDAO.getPhongBanById(id);
                    if (department == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND, "Phòng ban không tồn tại.");
                        return;
                    }
                    showForm(request, response, department, true, null);
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Thao tác không hợp lệ.");
            }
        } catch (Exception exception) {
            log("Không thể tải dữ liệu phòng ban", exception);
            if (!response.isCommitted()) {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Không thể tải dữ liệu phòng ban. Vui lòng thử lại.");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        if (!isAdmin(request, response)) return;
        HttpSession session = request.getSession();
        String token = (String) session.getAttribute("phongBanCsrfToken");
        if (token == null || !token.equals(request.getParameter("csrfToken"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Phiên xác nhận không hợp lệ. Vui lòng tải lại trang.");
            return;
        }

        String action = parameter(request, "action");
        if (!"create".equals(action) && !"edit".equals(action) && !"delete".equals(action)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Thao tác không hợp lệ.");
            return;
        }
        Integer id = "create".equals(action) ? Integer.valueOf(0) : parseId(request.getParameter("pbId"));
        if (id == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Mã định danh phòng ban không hợp lệ.");
            return;
        }
        if ("delete".equals(action)) {
            deleteDepartment(request, response, id);
            return;
        }

        boolean editing = "edit".equals(action);
        PhongBan department = new PhongBan();
        department.setPbId(id);
        department.setMaPhongBan(parameter(request, "maPhongBan"));
        department.setTenPhongBan(parameter(request, "tenPhongBan"));
        department.setDiaChi(parameter(request, "diaChi"));
        department.setSoDienThoai(parameter(request, "soDienThoai"));
        department.setNguoiPhuTrach(parameter(request, "nguoiPhuTrach"));
        department.setTrangThai("true".equals(request.getParameter("trangThai")));

        try {
            if (editing && phongBanDAO.getPhongBanById(id) == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Phòng ban không tồn tại.");
                return;
            }
            String error = validate(department, request.getParameter("trangThai"));
            if (error == null && phongBanDAO.isCodeExists(department.getMaPhongBan(), id)) {
                error = "Mã phòng ban đã tồn tại. Vui lòng nhập mã khác.";
            }
            if (error != null) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                showForm(request, response, department, editing, error);
                return;
            }
            boolean saved = editing ? phongBanDAO.updatePhongBan(department) : phongBanDAO.insertPhongBan(department);
            if (!saved) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Phòng ban không còn tồn tại. Vui lòng tải lại danh sách.");
                return;
            }
            session.setAttribute("phongBanSuccessMsg", editing ? "Cập nhật phòng ban thành công." : "Thêm phòng ban thành công.");
            response.sendRedirect(request.getContextPath() + BASE_PATH);
        } catch (Exception exception) {
            log("Không thể lưu phòng ban", exception);
            boolean duplicate = exception instanceof SQLException && ((SQLException) exception).getErrorCode() == 1062;
            response.setStatus(duplicate ? HttpServletResponse.SC_BAD_REQUEST : HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            showForm(request, response, department, editing, duplicate
                    ? "Mã phòng ban đã tồn tại. Vui lòng nhập mã khác."
                    : "Không thể lưu phòng ban. Vui lòng thử lại.");
        }
    }

    private void deleteDepartment(HttpServletRequest request, HttpServletResponse response, int id) throws IOException {
        HttpSession session = request.getSession();
        try {
            if (phongBanDAO.deletePhongBan(id)) {
                session.setAttribute("phongBanSuccessMsg", "Xóa phòng ban thành công.");
            } else {
                session.setAttribute("phongBanErrorMsg", "Phòng ban không còn tồn tại. Vui lòng tải lại danh sách.");
            }
        } catch (Exception exception) {
            boolean referenced = exception instanceof SQLException && ((SQLException) exception).getErrorCode() == 1451;
            if (!referenced) log("Không thể xóa phòng ban", exception);
            session.setAttribute("phongBanErrorMsg", referenced
                    ? "Không thể xóa phòng ban đang có tài khoản hoặc dữ liệu cấp phát, kiểm kê liên quan. Bạn có thể sửa trạng thái thành ngừng hoạt động."
                    : "Không thể xóa phòng ban. Vui lòng thử lại.");
        }
        response.sendRedirect(request.getContextPath() + BASE_PATH);
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, PhongBan department,
                          boolean editing, String error) throws ServletException, IOException {
        request.setAttribute("pb", department);
        request.setAttribute("editing", editing);
        request.setAttribute("error", error);
        request.getRequestDispatcher(VIEWS + "form.jsp").forward(request, response);
    }

    private String validate(PhongBan department, String status) {
        if (department.getMaPhongBan().isBlank()) return "Vui lòng nhập mã phòng ban.";
        if (department.getMaPhongBan().length() > 30) return "Mã phòng ban không được quá 30 ký tự.";
        if (department.getTenPhongBan().isBlank()) return "Vui lòng nhập tên phòng ban.";
        if (department.getTenPhongBan().length() > 150) return "Tên phòng ban không được quá 150 ký tự.";
        if (department.getDiaChi().length() > 255) return "Địa chỉ không được quá 255 ký tự.";
        if (department.getNguoiPhuTrach().length() > 100) return "Tên người phụ trách không được quá 100 ký tự.";
        String phone = department.getSoDienThoai();
        if (!phone.isEmpty() && (!phone.matches("\\+?[0-9() .-]{6,15}") || phone.length() > 15
                || phone.replaceAll("[^0-9]", "").length() < 6)) {
            return "Số điện thoại cần có ít nhất 6 chữ số và không quá 15 ký tự; có thể dùng dấu +, cách, chấm, gạch hoặc ngoặc.";
        }
        if (!"true".equals(status) && !"false".equals(status)) return "Vui lòng chọn trạng thái hợp lệ.";
        return null;
    }

    private static Integer parseId(String value) {
        try {
            int id = Integer.parseInt(value);
            return id > 0 ? id : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static String parameter(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.strip();
    }
}
