package controller;

import dao.DanhMucDAO;
import model.DanhMuc;
import model.TaiKhoan;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "DanhMucController", urlPatterns = {"/admin/danhmuc"})
public class DanhMucController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final String BASE_PATH = "/admin/danhmuc";
    private static final String VIEWS = "/WEB-INF/views/admin/danhmuc/";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (admin(request, response) == null) return;
        HttpSession session = request.getSession();
        if (session.getAttribute("danhMucCsrfToken") == null) {
            session.setAttribute("danhMucCsrfToken", UUID.randomUUID().toString());
        }
        DanhMucDAO dao = new DanhMucDAO();
        String action = parameter(request, "action");
        try {
            switch (action) {
                case "":
                case "index":
                    String keyword = parameter(request, "keyword");
                    String status = parameter(request, "trangThai");
                    if (keyword.length() > 100 || (!status.isEmpty() && !validStatus(status))) {
                        response.sendError(400, "Bộ lọc không hợp lệ.");
                        return;
                    }
                    request.setAttribute("keyword", keyword);
                    request.setAttribute("trangThai", status);
                    request.setAttribute("listDanhMuc", dao.searchDanhMuc(keyword,
                            status.isEmpty() ? null : Boolean.valueOf(status)));
                    request.getRequestDispatcher(VIEWS + "index.jsp").forward(request, response);
                    break;
                case "create":
                    DanhMuc category = new DanhMuc();
                    category.setTrangThai(true);
                    showForm(request, response, category, null);
                    break;
                case "edit":
                    int id = positiveId(request, "id");
                    DanhMuc existing = dao.getDanhMucById(id);
                    if (existing == null) {
                        response.sendError(404, "Danh mục không tồn tại.");
                        return;
                    }
                    showForm(request, response, existing, null);
                    break;
                default:
                    response.sendError(400, "Thao tác không hợp lệ.");
            }
        } catch (IllegalArgumentException e) {
            response.sendError(400, "ID danh mục không hợp lệ.");
        } catch (Exception e) {
            log("Không thể tải danh mục", e);
            response.setStatus(503);
            request.setAttribute("error", "Không thể tải danh mục. Vui lòng kiểm tra kết nối cơ sở dữ liệu và thử lại.");
            request.setAttribute("listDanhMuc", List.of());
            request.getRequestDispatcher(VIEWS + "index.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        TaiKhoan actor = admin(request, response);
        if (actor == null) return;
        HttpSession session = request.getSession();
        String csrf = (String) session.getAttribute("danhMucCsrfToken");
        if (csrf == null || !csrf.equals(request.getParameter("csrfToken"))) {
            response.sendError(403, "Phiên xác nhận không hợp lệ. Vui lòng tải lại trang.");
            return;
        }
        String action = parameter(request, "action");
        if (!"create".equals(action) && !"edit".equals(action) && !"delete".equals(action)) {
            response.sendError(400, "Thao tác không hợp lệ.");
            return;
        }
        DanhMuc category = new DanhMuc();
        DanhMucDAO dao = new DanhMucDAO();
        try {
            boolean editing = "edit".equals(action);
            int id = "create".equals(action) ? 0 : positiveId(request, "dmtsId");
            category.setDmtsId(id);
            if ("delete".equals(action)) {
                deleteCategory(request, response, dao, id);
                return;
            }
            if (editing && dao.getDanhMucById(id) == null) {
                response.sendError(404, "Danh mục không tồn tại.");
                return;
            }
            category.setMaDanhMuc(parameter(request, "maDanhMuc"));
            category.setTenDanhMuc(parameter(request, "tenDanhMuc"));
            category.setMoTa(parameter(request, "moTa"));
            category.setTrangThai("true".equals(parameter(request, "trangThai")));
            if (editing) {
                category.setVersion(Long.parseLong(parameter(request, "version")));
                if (category.getVersion() < 0) throw new IllegalArgumentException();
            }
            String error = validate(category, parameter(request, "trangThai"));
            if (error == null && dao.isCodeExists(category.getMaDanhMuc(), id)) {
                error = "Mã danh mục đã tồn tại. Vui lòng nhập mã khác.";
            }
            if (error != null) {
                response.setStatus(400);
                showForm(request, response, category, error);
                return;
            }
            boolean saved = editing ? dao.updateDanhMuc(category, actor.getTkId())
                    : dao.insertDanhMuc(category, actor.getTkId());
            if (!saved) {
                response.setStatus(409);
                showForm(request, response, category,
                        "Danh mục đã được thay đổi hoặc xóa ở phiên khác. Vui lòng mở lại từ danh sách.");
                return;
            }
            session.setAttribute("danhMucSuccessMsg", editing
                    ? "Cập nhật danh mục thành công." : "Thêm danh mục thành công.");
            response.sendRedirect(request.getContextPath() + BASE_PATH);
        } catch (IllegalArgumentException e) {
            response.sendError(400, "ID hoặc phiên bản danh mục không hợp lệ.");
        } catch (Exception e) {
            log("Không thể lưu danh mục", e);
            boolean rejected = e instanceof SQLException sql && (sql.getErrorCode() == 1062
                    || sql.getErrorCode() == 1451 || sql.getErrorCode() == 1452
                    || "45000".equals(sql.getSQLState()));
            response.setStatus(rejected ? 400 : 503);
            showForm(request, response, category, databaseError(e));
        }
    }

    private void deleteCategory(HttpServletRequest request, HttpServletResponse response,
            DanhMucDAO dao, int id) throws IOException {
        HttpSession session = request.getSession();
        try {
            if (dao.hasAssets(id)) {
                session.setAttribute("danhMucErrorMsg", "Không thể xóa danh mục đang có tài sản sử dụng.");
            } else if (dao.deleteDanhMuc(id)) {
                session.setAttribute("danhMucSuccessMsg", "Xóa danh mục thành công.");
            } else {
                session.setAttribute("danhMucErrorMsg", "Danh mục không còn tồn tại. Vui lòng tải lại danh sách.");
            }
        } catch (Exception e) {
            log("Không thể xóa danh mục", e);
            session.setAttribute("danhMucErrorMsg", databaseError(e));
        }
        response.sendRedirect(request.getContextPath() + BASE_PATH);
    }

    private String databaseError(Exception exception) {
        if (exception instanceof SQLException e) {
            if (e.getErrorCode() == 1062) return "Mã hoặc tên danh mục đã tồn tại. Vui lòng kiểm tra lại.";
            if (e.getErrorCode() == 1451) return "Không thể xóa danh mục còn dữ liệu liên quan.";
            String message = e.getMessage() == null ? "" : e.getMessage();
            if ("45000".equals(e.getSQLState())) {
                if (message.contains("Category code is in use")) return "Không thể đổi mã danh mục đã có tài sản sử dụng.";
                if (message.contains("Category has assets")) return "Không thể xóa danh mục đang có tài sản sử dụng.";
                if (message.contains("Category has child categories")) return "Không thể xóa danh mục còn danh mục con.";
                if (message.contains("Category has attribute definitions")) return "Không thể xóa danh mục còn thuộc tính tài sản.";
                if (message.contains("Category has audit history")) return "Không thể xóa danh mục có lịch sử thay đổi.";
                if (message.contains("Active children")) return "Không thể ngừng hoạt động khi còn danh mục con đang hoạt động.";
                if (message.contains("active parent")) return "Danh mục cha phải đang hoạt động trước khi bật danh mục này.";
            }
        }
        return "Không thể xử lý danh mục. Vui lòng kiểm tra dữ liệu, kết nối cơ sở dữ liệu và thử lại.";
    }

    private String validate(DanhMuc category, String status) {
        if (category.getMaDanhMuc().isBlank()) return "Vui lòng nhập mã danh mục.";
        if (category.getMaDanhMuc().length() > 30) return "Mã danh mục không được quá 30 ký tự.";
        if (category.getTenDanhMuc().isBlank()) return "Vui lòng nhập tên danh mục.";
        if (category.getTenDanhMuc().length() > 100) return "Tên danh mục không được quá 100 ký tự.";
        if (category.getMoTa().getBytes(StandardCharsets.UTF_8).length > 65535) return "Mô tả quá dài, tối đa 65535 byte UTF-8.";
        if (!validStatus(status)) return "Vui lòng chọn trạng thái hợp lệ.";
        return null;
    }

    private boolean validStatus(String status) { return "true".equals(status) || "false".equals(status); }

    private void showForm(HttpServletRequest request, HttpServletResponse response, DanhMuc category,
            String error) throws ServletException, IOException {
        request.setAttribute("dm", category);
        request.setAttribute("error", error);
        request.getRequestDispatcher(VIEWS + "form.jsp").forward(request, response);
    }

    private TaiKhoan admin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        TaiKhoan actor = session == null ? null : (TaiKhoan) session.getAttribute("account");
        if (actor == null) { response.sendRedirect(request.getContextPath() + "/login"); return null; }
        if (!"Admin".equalsIgnoreCase(actor.getVaiTro())) { response.sendError(403); return null; }
        return actor;
    }

    private int positiveId(HttpServletRequest request, String name) {
        int id = Integer.parseInt(parameter(request, name));
        if (id <= 0) throw new IllegalArgumentException();
        return id;
    }

    private String parameter(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.strip();
    }
}
