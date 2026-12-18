package controller;

import dao.KiemKeDAO;
import model.KiemKe;
import model.KiemKe.GhiNhan;
import model.TaiKhoan;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

@WebServlet(name = "KiemKeController", urlPatterns = "/admin/kiemke")
public class KiemKeController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final String VIEW = "/WEB-INF/views/admin/kiemke/";
    private final KiemKeDAO dao = new KiemKeDAO();

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (admin(req, res) == null) return;
        if (req.getSession().getAttribute("kiemKeCsrf") == null) req.getSession().setAttribute("kiemKeCsrf", UUID.randomUUID().toString());
        String action = p(req, "action");
        try {
            switch (action) {
                case "": case "index": list(req, res); break;
                case "new": case "edit": form(req, res, action); break;
                case "detail": detail(req, res); break;
                case "record": case "discovery": case "reconcile": case "handle": operation(req, res, action); break;
                case "export": export(req, res); break;
                default: res.sendError(400, "Thao tác không hợp lệ.");
            }
        } catch (IllegalArgumentException e) { error(req, res, 400, e.getMessage()); }
        catch (Exception e) { log("Không thể tải kiểm kê", e); error(req, res, 503, "Không thể tải dữ liệu kiểm kê. Vui lòng thử lại hoặc kiểm tra kết nối cơ sở dữ liệu."); }
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8"); TaiKhoan actor = admin(req, res); if (actor == null) return;
        Object csrf = req.getSession().getAttribute("kiemKeCsrf");
        if (csrf == null || !csrf.equals(p(req, "csrfToken"))) { res.sendError(403, "Phiên xác nhận không hợp lệ. Vui lòng tải lại trang."); return; }
        String action = p(req, "action");
        try {
            int result; String key = p(req, "requestKey");
            switch (action) {
                case "save": {
                    KiemKe f = new KiemKe(); req.setAttribute("form", f); f.id = optionalId(req, "id"); f.version = version(req);
                    f.tenDot = p(req, "name"); f.phamVi = p(req, "scope"); f.phongBanId = optionalId(req, "dept");
                    f.nguoiKiemKeId = optionalId(req, "inspector"); f.ngayKiemKe = day(req, "date"); f.ngayKetThuc = day(req, "end");
                    f.ghiChu = p(req, "notes"); f.requestKey = key;
                    req.setAttribute("form", f); result = dao.save(f, actor.getTkId()); break;
                }
                case "start": result = dao.start(id(req, "id"), version(req), actor.getTkId(), key); break;
                case "record": case "discovery": {
                    GhiNhan f = new GhiNhan(); f.dotId = id(req, "id"); f.dongId = optionalId(req, "line"); f.version = version(req);
                    if (!Set.of("1", "0").contains(p(req, "found"))) throw new IllegalArgumentException("Chọn đã tìm thấy hoặc chưa tìm thấy tài sản.");
                    f.timThay = "1".equals(p(req, "found")); f.tinhTrang = p(req, "condition"); f.phongBanId = optionalId(req, "dept");
                    f.nguoiSuDungId = optionalId(req, "person"); f.nguoiSuDung = p(req, "personName"); f.viTri = p(req, "location");
                    f.maNhanDien = p(req, "code"); f.ten = p(req, "assetName"); f.serial = p(req, "serial");
                    f.huHong = on(req, "damaged"); f.thieuPhuKien = on(req, "accessories"); f.xacNhan = on(req, "confirmed");
                    f.ghiChu = p(req, "notes"); f.bangChung = p(req, "evidence"); f.requestKey = key;
                    result = dao.record(f, actor.getTkId(), "discovery".equals(action)); break;
                }
                case "reconcile": result = dao.reconcile(id(req, "id"), id(req, "line"), version(req), actor.getTkId(), key,
                        p(req, "reason"), p(req, "direction"), p(req, "proposal"), p(req, "evidence"), on(req, "confirmed")); break;
                case "handle": result = dao.handle(id(req, "id"), id(req, "line"), version(req), actor.getTkId(), key,
                        p(req, "handling"), p(req, "handlingResult"), p(req, "reference")); break;
                case "GuiDuyet": case "Duyet": case "TraLai": case "Huy":
                    result = dao.transition(id(req, "id"), version(req), actor.getTkId(), key, action, p(req, "reason")); break;
                default: res.sendError(400, "Thao tác không hợp lệ."); return;
            }
            req.getSession().setAttribute("kkSuccess", "Đã lưu kiểm kê thành công.");
            res.sendRedirect(req.getContextPath() + "/admin/kiemke?action=detail&id=" + result);
        } catch (IllegalArgumentException e) { redisplay(req, res, action, 400, e.getMessage()); }
        catch (Exception e) { log("Không thể lưu kiểm kê", e); redisplay(req, res, action, 409, "Không thể lưu. Dữ liệu có thể đã thay đổi ở phiên khác; hãy tải lại và thử lại."); }
    }

    private void list(HttpServletRequest req, HttpServletResponse res) throws Exception {
        req.setAttribute("data", dao.search(p(req, "q"), p(req, "status"), optionalId(req, "dept"), day(req, "from"), day(req, "to"), p(req, "page").isEmpty() ? 1 : id(req, "page")));
        req.setAttribute("stats", dao.statistics()); choices(req); view(req, res, "index");
    }
    private void form(HttpServletRequest req, HttpServletResponse res, String action) throws Exception {
        if (req.getAttribute("form") == null) {
            KiemKe f = "edit".equals(action) ? dao.draft(id(req, "id")) : new KiemKe();
            f.requestKey = UUID.randomUUID().toString(); req.setAttribute("form", f);
        }
        choices(req); req.setAttribute("title", "Lập và chỉnh sửa đợt kiểm kê"); view(req, res, "form");
    }
    private Map<String,Object> header(HttpServletRequest req) throws Exception {
        Map<String,Object> h = dao.detail(id(req, "id")); if (h == null) throw new IllegalArgumentException("Đợt kiểm kê không tồn tại.");
        req.setAttribute("receipt", h); boolean legacy = KiemKeDAO.legacy(h);
        req.setAttribute("legacy", legacy); req.setAttribute("editable", !legacy && Set.of("DangKiemKe", "TraLai").contains(h.get("KK_TrangThai")));
        req.setAttribute("requestKey", UUID.randomUUID().toString()); return h;
    }
    private void detail(HttpServletRequest req, HttpServletResponse res) throws Exception {
        Map<String,Object> h = header(req); List<Map<String,Object>> rows = dao.lines(id(req, "id"));
        req.setAttribute("lines", rows); req.setAttribute("events", dao.events(id(req, "id")));
        req.setAttribute("pending", rows.stream().filter(d -> !"DaDoiSoat".equals(d.get("CTKK_TrangThaiDoiSoat")) || KiemKeDAO.number(d, "CTKK_CanXacMinh") == 1).count());
        req.setAttribute("title", str(h, "KK_MaPhieu") + " · " + str(h, "KK_TenDot"));
        view(req, res, "detail");
    }
    private void operation(HttpServletRequest req, HttpServletResponse res, String action) throws Exception {
        Map<String,Object> h = header(req); boolean extra = "discovery".equals(action);
        if (KiemKeDAO.legacy(h)) throw new IllegalArgumentException("Hồ sơ lịch sử chỉ được xem.");
        if ("handle".equals(action)) {
            if (!"HoanThanh".equals(h.get("KK_TrangThai"))) throw new IllegalArgumentException("Chỉ theo dõi xử lý sau khi duyệt.");
        } else if (!Set.of("DangKiemKe", "TraLai").contains(h.get("KK_TrangThai"))) throw new IllegalArgumentException("Đợt kiểm kê hiện không cho phép ghi nhận hoặc đối soát.");
        Map<String,Object> d = extra ? new LinkedHashMap<>() : dao.line(id(req, "id"), id(req, "line"));
        if (d == null) throw new IllegalArgumentException("Dòng tài sản không thuộc đợt kiểm kê.");
        req.setAttribute("line", d); req.setAttribute("operation", action); choices(req);
        req.setAttribute("formVersion", "POST".equals(req.getMethod()) ? p(req, "version") : extra ? h.get("KK_PhienBan") : d.get("CTKK_PhienBan"));
        if ("POST".equals(req.getMethod())) req.setAttribute("requestKey", p(req, "requestKey"));
        Map<String,Object> values = new HashMap<>();
        values.put("found", d.get("CTKK_DaTimThay") == null ? "" : KiemKeDAO.number(d, "CTKK_DaTimThay") == 1 ? "1" : "0");
        values.put("condition", str(d, "CTKK_TinhTrangThucTe")); values.put("dept", KiemKeDAO.number(d, "CTKK_PBThucTeID"));
        values.put("person", KiemKeDAO.number(d, "CTKK_NguoiSuDungThucTeID")); values.put("personName", str(d, "CTKK_NguoiSuDungThucTe"));
        values.put("location", str(d, "CTKK_ViTriThucTe")); values.put("code", str(d, "CTKK_MaNhanDienThucTe"));
        values.put("assetName", str(d, "CTKK_TenThucTe")); values.put("serial", str(d, "CTKK_SerialThucTe")); values.put("notes", str(d, "CTKK_GhiChu"));
        values.put("evidence", str(d, "CTKK_BangChung")); values.put("reason", str(d, "CTKK_LyDoChenhLech"));
        values.put("direction", str(d, "CTKK_HuongXuLy")); values.put("proposal", str(d, "CTKK_DeXuatXuLy"));
        values.put("damaged", KiemKeDAO.number(d, "CTKK_CoHuHong") == 1 ? "on" : ""); values.put("accessories", KiemKeDAO.number(d, "CTKK_ThieuPhuKien") == 1 ? "on" : "");
        values.put("handling", str(d, "CTKK_TrangThaiXuLy")); values.put("handlingResult", str(d, "CTKK_KetQuaXuLy")); values.put("reference", str(d, "CTKK_ThamChieuXuLy"));
        if (extra) values.put("found", "1");
        if ("POST".equals(req.getMethod())) for (String field : new ArrayList<>(values.keySet())) values.put(field, p(req, field));
        req.setAttribute("values", values);
        req.setAttribute("title", switch (action) { case "record" -> "Ghi nhận kiểm tra thực tế"; case "discovery" -> "Ghi nhận tài sản ngoài sổ"; case "reconcile" -> "Đối soát chênh lệch"; default -> "Theo dõi xử lý sau kiểm kê"; });
        view(req, res, "operation");
    }
    private void export(HttpServletRequest req, HttpServletResponse res) throws Exception {
        Map<String,Object> h = dao.detail(id(req, "id")); if (h == null) throw new IllegalArgumentException("Đợt kiểm kê không tồn tại.");
        List<Map<String,Object>> rows = dao.lines(id(req, "id"));
        res.setContentType("text/csv;charset=UTF-8"); res.setHeader("Content-Disposition", "attachment; filename=kiem-ke-" + id(req, "id") + ".csv");
        var out = res.getWriter(); out.write('\uFEFF');
        out.println("Mã phiếu,Mã tài sản,Tên tài sản,Loại dòng,Phòng ban dự kiến,Người giữ dự kiến,Vị trí dự kiến,Tình trạng dự kiến,Tìm thấy,Phòng ban thực tế,Người dùng thực tế,Vị trí thực tế,Tình trạng thực tế,Kết quả,Sai phòng ban,Sai vị trí,Sai người dùng,Hư hỏng,Thiếu phụ kiện,Đối soát,Lý do,Hướng xử lý,Đề xuất,Xử lý,Kết quả xử lý,Tham chiếu,Bằng chứng");
        for (Map<String,Object> d : rows) {
            List<Object> cells = new ArrayList<>(); cells.add(h.get("KK_MaPhieu"));
            for (String field : List.of("maTaiSan", "tenTaiSan", "CTKK_LoaiDong", "CTKK_PhongBanDuKienSnapshot", "CTKK_NguoiNhanDuKienSnapshot", "CTKK_ViTriDuKien", "CTKK_TinhTrangDuKien", "CTKK_DaTimThay", "phongBanThucTe", "CTKK_NguoiSuDungThucTe", "CTKK_ViTriThucTe", "CTKK_TinhTrangThucTe", "CTKK_KetQua", "CTKK_CoSaiPhongBan", "CTKK_CoSaiViTri", "CTKK_CoSaiNguoiSuDung", "CTKK_CoHuHong", "CTKK_ThieuPhuKien", "CTKK_TrangThaiDoiSoat", "CTKK_LyDoChenhLech", "CTKK_HuongXuLy", "CTKK_DeXuatXuLy", "CTKK_TrangThaiXuLy", "CTKK_KetQuaXuLy", "CTKK_ThamChieuXuLy", "CTKK_BangChung")) cells.add(d.get(field));
            out.println(String.join(",", cells.stream().map(KiemKeController::csv).toList()));
        }
    }
    private void choices(HttpServletRequest req) throws Exception { req.setAttribute("people", dao.people()); req.setAttribute("departments", dao.departments()); }
    private void redisplay(HttpServletRequest req, HttpServletResponse res, String action, int code, String message) throws ServletException, IOException {
        res.setStatus(code); req.setAttribute("error", message);
        try {
            if ("save".equals(action)) form(req, res, p(req, "id").isEmpty() || "0".equals(p(req, "id")) ? "new" : "edit");
            else if (Set.of("record", "discovery", "reconcile", "handle").contains(action)) operation(req, res, action);
            else detail(req, res);
        } catch (Exception e) { error(req, res, code, message); }
    }
    private void view(HttpServletRequest req, HttpServletResponse res, String name) throws ServletException, IOException {
        Map<String,String> states = pairs("Nhap", "Nháp", "DangKiemKe", "Đang kiểm kê", "TraLai", "Cần bổ sung", "ChoDuyet", "Chờ duyệt", "HoanThanh", "Đã hoàn thành", "DaHuy", "Đã hủy");
        Map<String,String> conditions = pairs("Tot", "Tốt", "Moi", "Mới", "XuongCap", "Xuống cấp", "Hong", "Hư hỏng", "CanBaoTri", "Cần bảo trì", "ThieuPhuKien", "Thiếu phụ kiện");
        Map<String,String> directions = pairs("XacMinh", "Xác minh thêm", "DoiSoatBanGiao", "Đối soát bàn giao", "BaoTri", "Đề nghị bảo trì", "DeXuatThanhLy", "Đề xuất thanh lý", "BoSungHoSo", "Bổ sung hồ sơ", "Khac", "Xử lý khác", "KhongCanXuLy", "Không cần xử lý thêm");
        Map<String,String> labels = new LinkedHashMap<>(); labels.putAll(states); labels.putAll(conditions); labels.putAll(directions);
        labels.putAll(pairs("PhongBan", "Theo phòng ban", "ToanBo", "Toàn bộ tài sản", "Kho", "Tài sản chưa cấp phát", "TrongSo", "Trong sổ", "NgoaiSo", "Ngoài sổ", "ChuaKiem", "Chưa kiểm tra", "BinhThuong", "Khớp hồ sơ", "KhongTimThay", "Chưa tìm thấy", "SaiPhongBan", "Sai phòng ban", "SaiNguoiSuDung", "Sai người sử dụng", "SaiViTri", "Sai vị trí", "HuHong", "Hư hỏng", "CanXuLy", "Cần xử lý", "CanXacMinh", "Cần xác minh", "ChuaDoiSoat", "Chưa đối soát", "DaDoiSoat", "Đã đối soát", "ChuaXuLy", "Chưa xử lý", "DangXuLy", "Đang xử lý", "DaXuLy", "Đã xử lý", "Tao", "Tạo đợt", "LuuNhap", "Lưu nháp", "BatDau", "Bắt đầu kiểm kê", "GhiNhan", "Ghi nhận thực tế", "PhatHien", "Phát hiện ngoài sổ", "DoiSoat", "Đối soát", "GuiDuyet", "Gửi duyệt", "Duyet", "Duyệt kết quả", "Huy", "Hủy đợt", "XuLy", "Cập nhật xử lý", "DaCapPhat", "Đã cấp phát", "ChuaCapPhat", "Chưa cấp phát", "DaThanhLy", "Đã thanh lý"));
        req.setAttribute("states", states); req.setAttribute("conditions", conditions); req.setAttribute("directions", directions); req.setAttribute("labels", labels);
        req.getRequestDispatcher(VIEW + name + ".jsp").forward(req, res);
    }
    private void error(HttpServletRequest req, HttpServletResponse res, int code, String message) throws ServletException, IOException { res.setStatus(code); req.setAttribute("error", message); view(req, res, "error"); }
    private TaiKhoan admin(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false); TaiKhoan a = s == null ? null : (TaiKhoan) s.getAttribute("account");
        if (a == null) { res.sendRedirect(req.getContextPath() + "/login"); return null; }
        if (!"Admin".equalsIgnoreCase(a.getVaiTro())) { res.sendError(403); return null; } return a;
    }
    private static Map<String,String> pairs(String... values) { Map<String,String> m = new LinkedHashMap<>(); for (int i = 0; i < values.length; i += 2) m.put(values[i], values[i + 1]); return m; }
    private static String str(Map<String,Object> r, String k) { return KiemKeDAO.str(r, k); }
    private static String p(HttpServletRequest r, String name) { String v = r.getParameter(name); return v == null ? "" : v.strip(); }
    private static int optionalId(HttpServletRequest r, String name) { String v = p(r, name); if (v.isEmpty() || "0".equals(v)) return 0; return id(r, name); }
    private static int id(HttpServletRequest r, String name) { try { int n = Integer.parseInt(p(r, name)); if (n > 0) return n; } catch (NumberFormatException ignored) { } throw new IllegalArgumentException("Mã định danh hoặc số trang không hợp lệ."); }
    private static long version(HttpServletRequest r) { try { long n = Long.parseLong(p(r, "version")); if (n >= 0) return n; } catch (NumberFormatException ignored) { } throw new IllegalArgumentException("Phiên bản dữ liệu không hợp lệ. Vui lòng tải lại trang."); }
    private static LocalDate day(HttpServletRequest r, String name) { try { String v = p(r, name); return v.isEmpty() ? null : LocalDate.parse(v); } catch (DateTimeParseException e) { throw new IllegalArgumentException("Ngày không hợp lệ."); } }
    private static boolean on(HttpServletRequest r, String name) { return "on".equals(p(r, name)); }
    private static String csv(Object v) { String s = v == null ? "" : v.toString(); String trimmed = s.stripLeading(); if (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0 || !s.isEmpty() && "\t\r\n".indexOf(s.charAt(0)) >= 0) s = "'" + s; return "\"" + s.replace("\"", "\"\"") + "\""; }
}
