package controller;

import dao.DanhMucDAO;
import dao.TaiSanDAO;
import model.TaiSan;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import static controller.TaiSanForm.*;

@WebServlet(name = "TaiSanController", urlPatterns = {"/admin/taisan"})
public class TaiSanController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final String BASE = "/admin/taisan";
    private static final String VIEWS = "/WEB-INF/views/admin/taisan/";
    private static final String CSRF = "taiSanCsrfToken";
    private static final Map<String, String> STATES = Map.of(
            "ChuaCapPhat", "Chưa cấp phát", "DaCapPhat", "Đã cấp phát",
            "DaThanhLy", "Đã thanh lý", "NgungQuanLy", "Ngừng quản lý");

    private final TaiSanDAO dao = new TaiSanDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        prepare(req, CSRF);
        req.setAttribute("states", STATES);
        String action = param(req, "action");
        String view;
        try {
            switch (action) {
                case "", "index" -> {
                    String keyword = param(req, "keyword");
                    String category = param(req, "danhMucId");
                    String status = param(req, "trangThai");
                    if (keyword.length() > 150 || (!status.isEmpty() && !STATES.containsKey(status))) {
                        res.sendError(400, "Bộ lọc không hợp lệ.");
                        return;
                    }
                    req.setAttribute("listTS", dao.search(keyword, category.isEmpty() ? 0 : id(category), status, 0));
                    req.setAttribute("categories", new DanhMucDAO().searchDanhMuc("", null));
                    view = "index";
                }
                case "create" -> {
                    TaiSan ts = new TaiSan();
                    ts.setTinhTrang("Tot");
                    ts.setDangQuanLy(true);
                    ts.setTrangThai("ChuaCapPhat");
                    form(req, ts);
                    view = "form";
                }
                case "edit", "detail" -> {
                    TaiSan ts = dao.getTaiSanById(id(param(req, "id")));
                    if (ts == null) { res.sendError(404, "Tài sản không tồn tại."); return; }
                    if ("edit".equals(action) && ts.isDaThanhLy()) {
                        res.sendRedirect(req.getContextPath() + BASE + "?action=detail&id=" + ts.getId());
                        return;
                    }
                    if ("edit".equals(action)) form(req, ts);
                    else req.setAttribute("ts", ts);
                    view = "edit".equals(action) ? "form" : "detail";
                }
                default -> { res.sendError(400); return; }
            }
        } catch (IllegalArgumentException e) {
            res.sendError(400, "Tham số không hợp lệ.");
            return;
        } catch (Exception e) {
            log("Không thể tải tài sản", e);
            req.setAttribute("error", "Không thể tải dữ liệu tài sản. Vui lòng thử lại.");
            res.setStatus(503);
            view = "index";
        }
        req.getRequestDispatcher(VIEWS + view + ".jsp").forward(req, res);
    }

    private void form(HttpServletRequest req, TaiSan ts) throws Exception {
        req.setAttribute("ts", ts);
        req.setAttribute("categories", new DanhMucDAO().searchDanhMuc("", null));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!validToken(req, CSRF)) { res.sendError(403); return; }
        prepare(req, CSRF);
        req.setAttribute("states", STATES);
        String action = param(req, "action");
        boolean create = "create".equals(action);
        boolean delete = "delete".equals(action);
        if (!create && !delete && !"edit".equals(action)) { res.sendError(400); return; }
        int id, version;
        try {
            id = create ? 0 : id(param(req, "id"));
            version = create ? 0 : Integer.parseInt(param(req, "version"));
        } catch (IllegalArgumentException e) {
            res.sendError(400, "Tài sản hoặc phiên bản không hợp lệ.");
            return;
        }
        String url = req.getContextPath() + BASE;
        try {
            if (delete) dao.delete(id, version);
            else dao.save(read(req, id), version);
            req.getSession().setAttribute("taiSanSuccess", delete ? "Đã xóa tài sản."
                    : create ? "Thêm tài sản thành công." : "Cập nhật tài sản thành công.");
        } catch (Exception e) {
            String error = message(e);
            if (!delete) {
                try {
                    TaiSan ts = create ? new TaiSan() : dao.getTaiSanById(id);
                    if (create) ts.setTrangThai("ChuaCapPhat");
                    if (ts != null && !ts.isDaThanhLy()) {
                        form(req, ts);
                        req.setAttribute("error", error);
                        res.setStatus(e instanceof IllegalArgumentException || e instanceof SQLException ? 400 : 503);
                        req.getRequestDispatcher(VIEWS + "form.jsp").forward(req, res);
                        return;
                    }
                } catch (Exception failure) {
                    log("Không thể tải lại biểu mẫu tài sản", failure);
                }
            }
            req.getSession().setAttribute("taiSanError", error);
        }
        res.sendRedirect(url);
    }

    private TaiSan read(HttpServletRequest req, int id) {
        TaiSan ts = new TaiSan();
        ts.setId(id);
        ts.setMaTaiSan(field(req, "maTaiSan", "mã tài sản", 30, true));
        ts.setTenTaiSan(field(req, "tenTaiSan", "tên tài sản", 150, true));
        if (param(req, "danhMucId").isEmpty()) throw new IllegalArgumentException("Vui lòng chọn danh mục.");
        ts.setDanhMucId(id(param(req, "danhMucId")));
        ts.setNguyenGia(money(param(req, "nguyenGia")));
        ts.setNgayMua(date(param(req, "ngayMua")));
        ts.setHanBaoHanh(date(param(req, "hanBaoHanh")));
        if (ts.getNgayMua() != null && ts.getHanBaoHanh() != null && ts.getHanBaoHanh().before(ts.getNgayMua()))
            throw new IllegalArgumentException("Hạn bảo hành không được trước ngày mua.");
        ts.setTinhTrang(param(req, "tinhTrang"));
        if (!CONDITIONS.containsKey(ts.getTinhTrang())) throw new IllegalArgumentException("Tình trạng không hợp lệ.");
        String active = param(req, "dangQuanLy");
        if (!"true".equals(active) && !"false".equals(active)) throw new IllegalArgumentException("Vui lòng chọn trạng thái quản lý.");
        ts.setDangQuanLy(Boolean.parseBoolean(active));
        ts.setSerial(field(req, "serial", "số serial", 100, false));
        ts.setViTri(field(req, "viTri", "vị trí", 150, false));
        ts.setMoTa(field(req, "moTa", "mô tả", 4000, false));
        ts.setGhiChu(field(req, "ghiChu", "ghi chú", 4000, false));
        return ts;
    }

    private String message(Exception e) {
        if (e instanceof IllegalArgumentException) return e.getMessage();
        if (e instanceof SQLException sql) {
            if (sql.getErrorCode() == 1062) return "Mã tài sản đã tồn tại. Vui lòng nhập mã khác.";
            if (sql.getErrorCode() == 1451) return "Tài sản đã có hồ sơ liên quan nên không thể xóa.";
            if ("45000".equals(sql.getSQLState())) return "Không thể đổi danh mục. Hãy kiểm tra thuộc tính tài sản và trạng thái danh mục.";
        }
        log("Không thể lưu tài sản", e);
        return "Không thể xử lý tài sản. Vui lòng kiểm tra kết nối và thử lại.";
    }
}
