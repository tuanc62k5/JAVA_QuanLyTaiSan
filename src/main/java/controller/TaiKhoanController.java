package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.TaiKhoan;
import model.PhongBan;
import dao.TaiKhoanDAO;

@WebServlet(name = "TaiKhoanController", urlPatterns = {"/admin/taikhoan"})
public class TaiKhoanController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final String CSRF_KEY = "taiKhoanCsrfToken";
    private static final String LIST_VIEW = "/WEB-INF/views/admin/taikhoan/index.jsp";
    private static final String FORM_VIEW = "/WEB-INF/views/admin/taikhoan/form.jsp";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        if (session.getAttribute(CSRF_KEY) == null) {
            session.setAttribute(CSRF_KEY, UUID.randomUUID().toString());
        }
        try {
            TaiKhoanDAO dao = new TaiKhoanDAO();
            if (requireAdmin(request, response, dao) == null) {
                return;
            }
            String action = text(request, "action");
            if (action.isEmpty() || "list".equals(action) || "index".equals(action)) {
                showList(request, response, dao);
            } else if ("create".equals(action) || "edit".equals(action)) {
                TaiKhoan account;
                if ("edit".equals(action)) {
                    account = dao.getTaiKhoanById(accountId(request));
                    if (account == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                } else {
                    account = new TaiKhoan();
                    account.setVaiTro("NhanVien");
                    account.setTrangThai(1);
                }
                request.setAttribute("formTaiKhoan", account);
                showForm(request, response, dao);
            } else {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (IllegalArgumentException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Tham số không hợp lệ.");
        } catch (Exception e) {
            showDatabaseError(request, response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        try {
            TaiKhoanDAO dao = new TaiKhoanDAO();
            TaiKhoan actor = requireAdmin(request, response, dao);
            if (actor == null) {
                return;
            }
            HttpSession session = request.getSession(false);
            String csrfToken = request.getParameter("csrfToken");
            if (csrfToken == null || !csrfToken.equals(session.getAttribute(CSRF_KEY))) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Phiên biểu mẫu không hợp lệ. Vui lòng tải lại trang.");
                return;
            }

            String action = text(request, "action");
            if ("delete".equals(action)) {
                int id = accountId(request);
                if (id == actor.getTkId()) {
                    session.setAttribute("taiKhoanError", "Không thể tự xóa tài khoản đang đăng nhập!");
                } else {
                    String error = dao.deleteTaiKhoan(id);
                    session.setAttribute(error == null ? "taiKhoanSuccess" : "taiKhoanError",
                            error == null ? "Xóa tài khoản thành công." : error);
                }
                redirectToList(request, response);
                return;
            }
            if ("status".equals(action)) {
                int id = accountId(request);
                int status = statusValue(request);
                if (id == actor.getTkId()) {
                    session.setAttribute("taiKhoanError", "Bạn không thể tự khóa tài khoản đang đăng nhập.");
                } else if (dao.getTaiKhoanById(id) == null || !dao.updateTrangThai(id, status)) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                } else {
                    session.setAttribute("taiKhoanSuccess", status == 1
                            ? "Đã mở khóa tài khoản." : "Đã khóa tài khoản.");
                }
                redirectToList(request, response);
                return;
            }
            if (!"create".equals(action) && !"update".equals(action) && !"edit".equals(action)) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            boolean editing = "update".equals(action) || "edit".equals(action);
            TaiKhoan account = new TaiKhoan();
            account.setTkId(editing ? accountId(request) : 0);
            TaiKhoan existing = editing ? dao.getTaiKhoanById(account.getTkId()) : null;
            if (editing && existing == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            account.setTenDangNhap(text(request, "tenDangNhap"));
            account.setHoTen(text(request, "hoTen"));
            account.setEmail(text(request, "email"));
            account.setSoDienThoai(text(request, "soDienThoai"));
            account.setVaiTro(text(request, "vaiTro"));
            account.setTrangThai(statusValue(request));
            String department = text(request, "pbId");
            account.setPbId(department.isEmpty() ? null : positiveId(request, "pbId"));
            String password = request.getParameter("matKhau");
            password = password == null ? "" : password;

            List<PhongBan> departments = dao.getDepartments(existing == null ? null : existing.getPbId());
            List<String> errors = validate(account, password,
                    request.getParameter("xacNhanMatKhau"), editing, actor, departments);
            if (dao.isTenDangNhapExists(account.getTenDangNhap(), account.getTkId())) {
                errors.add("Tên đăng nhập đã tồn tại.");
            }
            if (dao.isEmailExists(account.getEmail(), account.getTkId())) {
                errors.add("Email đã tồn tại.");
            }
            request.setAttribute("formTaiKhoan", account);
            request.setAttribute("tk", account);
            request.setAttribute("departments", departments);
            if (!errors.isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                request.setAttribute("errors", errors);
                request.getRequestDispatcher(FORM_VIEW).forward(request, response);
                return;
            }

            try {
                boolean saved = editing ? dao.updateTaiKhoan(account, password)
                        : dao.insertTaiKhoan(account, password);
                if (!saved) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
            } catch (SQLException e) {
                if (e.getErrorCode() != 1062 && e.getErrorCode() != 1452) {
                    throw e;
                }
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                request.setAttribute("errors", List.of(e.getErrorCode() == 1062
                        ? "Tên đăng nhập hoặc email đã tồn tại."
                        : "Phòng ban không còn tồn tại. Vui lòng chọn lại."));
                showForm(request, response, dao);
                return;
            }
            session.setAttribute("taiKhoanSuccess", editing
                    ? "Đã cập nhật tài khoản." : "Đã thêm tài khoản mới.");
            redirectToList(request, response);
        } catch (IllegalArgumentException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Tham số không hợp lệ.");
        } catch (Exception e) {
            showDatabaseError(request, response, e);
        }
    }

    private TaiKhoan requireAdmin(HttpServletRequest request, HttpServletResponse response,
            TaiKhoanDAO dao) throws Exception {
        HttpSession session = request.getSession(false);
        TaiKhoan loggedIn = session == null ? null : (TaiKhoan) session.getAttribute("account");
        if (loggedIn == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        // Kiểm tra lại quyền ở database cho riêng chức năng quản lý tài khoản.
        TaiKhoan current = dao.getTaiKhoanById(loggedIn.getTkId());
        if (current == null || current.getTrangThai() != 1
                || !"Admin".equalsIgnoreCase(current.getVaiTro())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        return current;
    }

    private void showList(HttpServletRequest request, HttpServletResponse response,
            TaiKhoanDAO dao) throws Exception {
        String keyword = text(request, "keyword");
        String role = text(request, "vaiTro");
        if (keyword.length() > 255 || (!role.isEmpty() && !validRole(role))) {
            throw new IllegalArgumentException();
        }
        Integer status = text(request, "trangThai").isEmpty() ? null : statusValue(request);
        Integer department = text(request, "pbId").isEmpty() ? null : positiveId(request, "pbId");
        request.setAttribute("keyword", keyword);
        request.setAttribute("selectedVaiTro", role);
        request.setAttribute("vaiTro", role);
        request.setAttribute("selectedTrangThai", status);
        request.setAttribute("trangThai", text(request, "trangThai"));
        request.setAttribute("selectedPhongBan", department);
        List<TaiKhoan> accounts = dao.getTaiKhoans(keyword, role, status, department);
        request.setAttribute("listTK", accounts);
        request.setAttribute("listTaiKhoan", accounts);
        request.setAttribute("phongBans", dao.getPhongBans());
        request.setAttribute("accountCounts", dao.getAccountCounts());
        HttpSession session = request.getSession(false);
        request.setAttribute("success", session.getAttribute("taiKhoanSuccess") != null
                ? session.getAttribute("taiKhoanSuccess") : session.getAttribute("successMsg"));
        request.setAttribute("error", session.getAttribute("taiKhoanError") != null
                ? session.getAttribute("taiKhoanError") : session.getAttribute("errorMsg"));
        session.removeAttribute("taiKhoanSuccess");
        session.removeAttribute("taiKhoanError");
        session.removeAttribute("successMsg");
        session.removeAttribute("errorMsg");
        request.getRequestDispatcher(LIST_VIEW).forward(request, response);
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response,
            TaiKhoanDAO dao) throws Exception {
        TaiKhoan account = (TaiKhoan) request.getAttribute("formTaiKhoan");
        TaiKhoan existing = account.getTkId() > 0 ? dao.getTaiKhoanById(account.getTkId()) : null;
        request.setAttribute("tk", account);
        request.setAttribute("departments", dao.getDepartments(existing == null ? null : existing.getPbId()));
        request.getRequestDispatcher(account.getTkId() > 0
                ? "/WEB-INF/views/admin/taikhoan/edit.jsp"
                : "/WEB-INF/views/admin/taikhoan/create.jsp")
                .forward(request, response);
    }

    private List<String> validate(TaiKhoan account, String password, String confirmation,
            boolean editing, TaiKhoan actor, List<PhongBan> departments) {
        List<String> errors = new ArrayList<>();
        if (account.getTenDangNhap().isEmpty() || account.getTenDangNhap().length() > 255
                || account.getTenDangNhap().matches(".*\\s.*")) {
            errors.add("Tên đăng nhập phải có từ 1 đến 255 ký tự và không chứa khoảng trắng.");
        }
        if (account.getHoTen().isEmpty() || account.getHoTen().length() > 255) {
            errors.add("Họ tên phải có từ 1 đến 255 ký tự.");
        }
        if (account.getEmail().length() > 255 || (!account.getEmail().isEmpty()
                && !account.getEmail().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            errors.add("Địa chỉ email không hợp lệ hoặc vượt quá 255 ký tự.");
        }
        if (account.getSoDienThoai().length() > 255) {
            errors.add("Số điện thoại không được vượt quá 255 ký tự.");
        }
        if (!validRole(account.getVaiTro())) {
            errors.add("Vai trò không hợp lệ.");
        }
        if (account.getPbId() != null && departments.stream().noneMatch(pb -> pb.getPbId() == account.getPbId())) {
            errors.add("Phòng ban đã chọn không tồn tại hoặc đã ngừng hoạt động.");
        }
        if (!editing || !password.isEmpty()) {
            if (password.isBlank() || password.length() < 6 || password.length() > 255) {
                errors.add("Mật khẩu phải có từ 6 đến 255 ký tự.");
            }
            if (!password.equals(confirmation)) {
                errors.add("Xác nhận mật khẩu không khớp.");
            }
        } else if (confirmation != null && !confirmation.isEmpty()) {
            errors.add("Vui lòng nhập mật khẩu mới trước khi xác nhận.");
        }
        if (editing && account.getTkId() == actor.getTkId()
                && (!"Admin".equals(account.getVaiTro()) || account.getTrangThai() != 1)) {
            errors.add("Bạn không thể tự khóa hoặc thay đổi vai trò tài khoản đang đăng nhập.");
        }
        return errors;
    }

    private boolean validRole(String role) {
        return "Admin".equals(role) || "QuanLyTaiSan".equals(role) || "NhanVien".equals(role);
    }

    private int positiveId(HttpServletRequest request, String name) {
        int id = Integer.parseInt(text(request, name));
        if (id <= 0) {
            throw new IllegalArgumentException();
        }
        return id;
    }

    // Tương thích tkId của GitHub và id của biểu mẫu local.
    private int accountId(HttpServletRequest request) {
        int id = positiveId(request, text(request, "id").isEmpty() ? "tkId" : "id");
        if (!text(request, "id").isEmpty() && !text(request, "tkId").isEmpty()
                && id != positiveId(request, "tkId")) {
            throw new IllegalArgumentException();
        }
        return id;
    }

    private int statusValue(HttpServletRequest request) {
        String status = text(request, "trangThai");
        return switch (status) {
            case "true", "1" -> 1;
            case "false", "0" -> 0;
            default -> throw new IllegalArgumentException();
        };
    }

    private String text(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.trim();
    }

    private void redirectToList(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect(request.getContextPath() + "/admin/taikhoan");
    }

    private void showDatabaseError(HttpServletRequest request, HttpServletResponse response, Exception e)
            throws ServletException, IOException {
        log("Không thể xử lý quản lý tài khoản", e);
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        request.setAttribute("error", "Không thể xử lý dữ liệu tài khoản. Vui lòng kiểm tra kết nối cơ sở dữ liệu và thử lại.");
        request.getRequestDispatcher(LIST_VIEW).forward(request, response);
    }
}
