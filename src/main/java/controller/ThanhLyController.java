package controller;

import dao.TaiSanDAO;
import dao.ThanhLyDAO;
import model.TaiKhoan;
import model.ThanhLy;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import static controller.TaiSanForm.*;

@WebServlet(name = "ThanhLyController", urlPatterns = {"/admin/thanhly"})
public class ThanhLyController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final String BASE = "/admin/thanhly";
    private static final String VIEWS = "/WEB-INF/views/admin/thanhly/";
    private static final String CSRF = "thanhLyCsrfToken";
    private static final Map<String, String> STATES = Map.of(
            "ChoDuyet", "Chờ duyệt", "DaDuyet", "Đã duyệt", "DaHuy", "Đã hủy");

    private final ThanhLyDAO dao = new ThanhLyDAO();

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
                    String status = param(req, "trangThai");
                    if (keyword.length() > 150 || (!status.isEmpty() && !STATES.containsKey(status))) {
                        res.sendError(400, "Bộ lọc không hợp lệ.");
                        return;
                    }
                    req.setAttribute("receipts", dao.search(keyword, status));
                    view = "index";
                }
                case "create" -> {
                    ThanhLy p = new ThanhLy();
                    p.setNgayThanhLy(Date.valueOf(LocalDate.now()));
                    Set<Integer> selected = selectedIds(req);
                    form(req, p, selected);
                    view = "form";
                }
                case "detail", "edit" -> {
                    ThanhLy p = dao.getById(id(param(req, "id")));
                    if (p == null) { res.sendError(404, "Phiếu không tồn tại."); return; }
                    req.setAttribute("p", p);
                    if ("edit".equals(action) && p.isChoDuyet()) {
                        form(req, p, p.getChiTiet().keySet());
                        view = "form";
                    } else {
                        view = "detail";
                    }
                }
                default -> { res.sendError(400); return; }
            }
        } catch (IllegalArgumentException e) {
            res.sendError(400, "Tham số không hợp lệ.");
            return;
        } catch (Exception e) {
            log("Không thể tải phiếu thanh lý", e);
            req.setAttribute("error", "Không thể tải dữ liệu thanh lý. Vui lòng thử lại.");
            res.setStatus(503);
            view = "index";
        }
        req.getRequestDispatcher(VIEWS + view + ".jsp").forward(req, res);
    }

    private void form(HttpServletRequest req, ThanhLy p, Set<Integer> selected) throws Exception {
        req.setAttribute("p", p);
        req.setAttribute("selected", selected);
        var assets = new TaiSanDAO().search("", 0, "", p.getId());
        req.setAttribute("assets", assets);
        req.setAttribute("eligible", assets.stream().filter(t -> t.getLyDoKhongTheThanhLy() == null).count());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!validToken(req, CSRF)) { res.sendError(403); return; }
        TaiKhoan actor = (TaiKhoan) req.getSession().getAttribute("account");
        String action = param(req, "action");
        boolean create = action.equals("create");
        boolean save = create || action.equals("edit");
        if (!save && !action.equals("approve") && !action.equals("cancel")) { res.sendError(400); return; }
        int id, version;
        Set<Integer> selected;
        try {
            id = create ? 0 : id(param(req, "id"));
            version = create ? 0 : Integer.parseInt(param(req, "version"));
            selected = save ? selectedIds(req) : Set.of();
        } catch (IllegalArgumentException e) {
            res.sendError(400, "Mã phiếu, phiên bản hoặc danh sách tài sản không hợp lệ.");
            return;
        }

        String url = req.getContextPath() + BASE;
        try {
            String message;
            if (save) {
                id = dao.save(read(req, id, selected), actor.getTkId(), version);
                message = create ? "Đã lập phiếu thanh lý và chuyển sang chờ duyệt." : "Đã cập nhật phiếu thanh lý.";
            } else {
                boolean approve = action.equals("approve");
                dao.decide(id, version, approve);
                message = approve ? "Đã duyệt phiếu và cập nhật trạng thái tài sản." : "Đã hủy phiếu thanh lý.";
            }
            req.getSession().setAttribute("thanhLySuccess", message);
        } catch (Exception e) {
            String error = message(e);
            if (save) {
                try {
                    ThanhLy p = create ? new ThanhLy() : dao.getById(id);
                    if (p != null && (create || p.isChoDuyet())) {
                        prepare(req, CSRF);
                        form(req, p, selected);
                        req.setAttribute("error", error);
                        res.setStatus(e instanceof IllegalArgumentException || e instanceof SQLException ? 400 : 503);
                        req.getRequestDispatcher(VIEWS + "form.jsp").forward(req, res);
                        return;
                    }
                } catch (Exception failure) {
                    log("Không thể tải lại biểu mẫu thanh lý", failure);
                }
            }
            req.getSession().setAttribute("thanhLyError", error);
        }
        res.sendRedirect(url + (id == 0 ? "" : "?action=detail&id=" + id));
    }

    private Set<Integer> selectedIds(HttpServletRequest req) {
        String[] values = req.getParameterValues("taiSanId");
        Set<Integer> ids = new HashSet<>();
        if (values != null) {
            for (String value : values) {
                if (!ids.add(id(value))) throw new IllegalArgumentException("Tài sản bị trùng.");
            }
        }
        return ids;
    }

    private ThanhLy read(HttpServletRequest req, int id, Set<Integer> selected) {
        ThanhLy p = new ThanhLy();
        p.setId(id);
        p.setMaPhieu(field(req, "maPhieu", "mã phiếu", 30, true));
        p.setNgayThanhLy(date(param(req, "ngayThanhLy")));
        if (p.getNgayThanhLy() == null) throw new IllegalArgumentException("Vui lòng chọn ngày thanh lý.");
        p.setLyDo(field(req, "lyDo", "lý do thanh lý", 4000, true));
        p.setPhuongThuc(field(req, "phuongThuc", "phương thức thanh lý", 100, true));
        p.setGhiChu(field(req, "ghiChu", "ghi chú", 4000, false));
        for (int assetId : selected) {
            BigDecimal amount = money(param(req, "giaTri_" + assetId));
            String condition = field(req, "tinhTrang_" + assetId, "tình trạng tài sản", 100, true);
            String note = field(req, "ghiChu_" + assetId, "ghi chú tài sản", 4000, false);
            p.getChiTiet().put(assetId, new ThanhLy.ChiTiet(0, null, null, amount, condition, note));
        }
        return p;
    }

    private String message(Exception e) {
        if (e instanceof IllegalArgumentException) return e.getMessage();
        if (e instanceof SQLException sql && sql.getErrorCode() == 1062)
            return "Mã phiếu thanh lý đã tồn tại. Vui lòng nhập mã khác.";
        log("Không thể xử lý phiếu thanh lý", e);
        return "Không thể xử lý phiếu thanh lý. Vui lòng kiểm tra dữ liệu và thử lại.";
    }
}
