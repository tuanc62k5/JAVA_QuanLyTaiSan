// Compile with scripts/PhongBanCrudCheck.java; run only against a separate local test database.
import context.DBContext;
import dao.DanhMucDAO;
import model.DanhMuc;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class DanhMucCrudCheck {
    private static final DanhMucDAO DAO = new DanhMucDAO();
    private static final String PATH = "/admin/danhmuc";
    private static int checks;

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
        checks++;
        System.out.println("PASS: " + label);
    }
    private static HttpResponse<String> get(HttpClient client, String path) throws Exception {
        return PhongBanCrudCheck.get(client, path);
    }
    private static HttpResponse<String> post(HttpClient client, Map<String, String> fields) throws Exception {
        return PhongBanCrudCheck.postTo(client, PATH, fields);
    }
    private static DanhMuc find(String code) throws Exception {
        return DAO.searchDanhMuc(code, null).stream().filter(dm -> code.equals(dm.getMaDanhMuc())).findFirst().orElse(null);
    }
    private static boolean contains(HttpResponse<String> page, int id) {
        return page.body().contains("data-category-id=\"" + id + "\"");
    }
    private static void sql(String statement, Object... params) throws Exception {
        try (Connection conn = new DBContext().getConnection(); var ps = conn.prepareStatement(statement)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !args[0].matches("http://(127\\.0\\.0\\.1|localhost):[0-9]+/QuanLyTaiSan")) {
            throw new IllegalArgumentException("Supply a local test application URL.");
        }
        try (Connection conn = new DBContext().getConnection()) {
            if (!"qlts_category_test".equals(conn.getCatalog())) throw new IllegalStateException("Use the separate qlts_category_test database.");
        }
        PhongBanCrudCheck.base = args[0];
        String code = "DM_CHECK_" + UUID.randomUUID().toString().substring(0, 8);
        int originalCount = DAO.searchDanhMuc("", null).size();
        HttpClient guest = PhongBanCrudCheck.client();
        check(get(guest, PATH).statusCode() == 302, "Guest cannot list categories");
        check(post(guest, Map.of("action", "delete", "dmtsId", "1")).statusCode() == 302, "Guest cannot delete categories");
        HttpClient admin = PhongBanCrudCheck.login("Admin");
        var listing = get(admin, PATH);
        check(listing.statusCode() == 200 && listing.body().contains("Quản lý danh mục tài sản"), "List renders with shared layout");
        check(listing.body().contains("<strong>" + originalCount + "</strong>"), "Result count matches imported SQL");
        check(listing.body().indexOf("data-category-id=\"5\"") < listing.body().indexOf("data-category-id=\"1\""), "Newest category ID first");
        String dates = java.util.regex.Pattern.compile("\\b[0-9]{2}/[0-9]{2}/[0-9]{4}\\b")
                .matcher(listing.body()).results().map(result -> result.group()).distinct()
                .collect(java.util.stream.Collectors.joining(", "));
        check(listing.body().contains("01/11/2026"), "Creation date uses dd/MM/yyyy: " + dates);
        check(listing.body().contains("href=\"/QuanLyTaiSan/admin/danhmuc\""), "Existing dynamic sidebar links to category servlet");
        var createPage = get(admin, PATH + "?action=create");
        check(createPage.statusCode() == 200, "Create form renders");
        String token = PhongBanCrudCheck.token(createPage.body());
        var form = new LinkedHashMap<String, String>();
        form.put("action", "create"); form.put("csrfToken", token); form.put("maDanhMuc", code);
        form.put("tenDanhMuc", "Danh mục kiểm thử <b>Việt Nam</b>"); form.put("moTa", "Mô tả tiếng Việt & ký tự <script>");
        form.put("trangThai", "true");
        var invalid = new LinkedHashMap<>(form); invalid.remove("csrfToken");
        check(post(admin, invalid).statusCode() == 403 && find(code) == null, "CSRF rejected without insert");
        for (var entry : Map.of("maDanhMuc", " ", "tenDanhMuc", " ", "trangThai", "unknown").entrySet()) {
            invalid = new LinkedHashMap<>(form); invalid.put(entry.getKey(), entry.getValue());
            check(post(admin, invalid).statusCode() == 400 && find(code) == null, "Validation rejects " + entry.getKey());
        }
        invalid = new LinkedHashMap<>(form); invalid.put("maDanhMuc", "X".repeat(31));
        check(post(admin, invalid).statusCode() == 400, "Code length enforced");
        invalid = new LinkedHashMap<>(form); invalid.put("tenDanhMuc", "X".repeat(101));
        check(post(admin, invalid).statusCode() == 400, "Name length enforced");
        check(post(admin, form).statusCode() == 302, "Create redirects after save");
        DanhMuc saved = find(code);
        int id = saved.getDmtsId();
        check(saved.getNgayTao() != null && form.get("tenDanhMuc").equals(saved.getTenDanhMuc())
                && form.get("moTa").equals(saved.getMoTa()), "UTF-8 and default creation date persist");
        check(get(admin, PATH).body().contains("Thêm danh mục thành công."), "Create success shown");
        check(post(admin, form).statusCode() == 400, "Duplicate code rejected");
        invalid = new LinkedHashMap<>(form); invalid.put("maDanhMuc", code + "_DUP");
        check(post(admin, invalid).statusCode() == 400, "Database duplicate sibling name handled");
        listing = get(admin, PATH + "?keyword=" + code);
        check(contains(listing, id) && listing.body().contains("<strong>1</strong>"), "Code search and result count");
        check(listing.body().contains("&lt;b&gt;Việt Nam&lt;/b&gt;") && !listing.body().contains("<b>Việt Nam</b>"), "Stored HTML escaped");
        check(contains(get(admin, PATH + "?keyword=" + PhongBanCrudCheck.encode("kiểm thử")), id), "Vietnamese name partial search");
        check(get(admin, PATH + "?keyword=" + code).body().contains("value=\"" + code + "\""), "Search value retained");
        check(!contains(get(admin, PATH + "?trangThai=false"), id), "Inactive filter excludes active row");
        var editPage = get(admin, PATH + "?action=edit&id=" + id);
        check(editPage.statusCode() == 200 && editPage.body().contains(code), "Edit form prefilled");
        check(get(admin, PATH + "?action=edit&id=bad").statusCode() == 400, "Malformed GET ID handled");
        check(get(admin, PATH + "?action=edit&id=2147483647").statusCode() == 404, "Missing category handled");
        check(post(admin, Map.of("action", "edit", "dmtsId", "bad", "csrfToken", token)).statusCode() == 400, "Malformed POST ID handled");
        check(get(admin, PATH + "?action=delete&id=" + id).statusCode() == 400 && find(code) != null, "GET cannot delete");
        check(get(admin, PATH + "?trangThai=invalid").statusCode() == 400, "Invalid filter rejected");
        check(get(admin, "/WEB-INF/views/admin/danhmuc/form.jsp").statusCode() == 404, "Protected form cannot be opened directly");
        sql("UPDATE tbldanhmuctaisan SET RequireSerial=1, DefaultUsefulLifeMonths=24 WHERE DMTS_ID=?", id);
        form.put("action", "edit"); form.put("dmtsId", String.valueOf(id)); form.put("version", String.valueOf(saved.getVersion()));
        invalid = new LinkedHashMap<>(form); invalid.put("maDanhMuc", "DM001");
        check(post(admin, invalid).statusCode() == 400, "Edit duplicate code rejected");
        form.put("tenDanhMuc", "Danh mục đã cập nhật"); form.put("trangThai", "false");
        check(post(admin, form).statusCode() == 302 && !DAO.getDanhMucById(id).isTrangThai(), "Update and deactivate persist");
        check(post(admin, form).statusCode() == 409, "Stale edit cannot overwrite another save");
        try (Connection conn = new DBContext().getConnection(); var ps = conn.prepareStatement(
                "SELECT RequireSerial, DefaultUsefulLifeMonths FROM tbldanhmuctaisan WHERE DMTS_ID=?")) {
            ps.setInt(1, id); try (var rs = ps.executeQuery()) { rs.next(); check(rs.getBoolean(1) && rs.getInt(2) == 24, "Other module settings preserved"); }
        }
        check(contains(get(admin, PATH + "?keyword=" + code + "&trangThai=false"), id), "Combined keyword and inactive filter");
        check(!contains(get(admin, PATH + "?keyword=" + code + "&trangThai=true"), id), "Combined active filter excludes inactive row");
        check(get(admin, PATH + "?keyword=NONEXISTENT_CATEGORY_999").body().contains("Không tìm thấy danh mục nào."), "Empty state renders");
        check(get(admin, PATH).body().contains("<strong>" + (originalCount + 1) + "</strong>"), "Reset restores all rows");
        check(post(admin, Map.of("action", "delete", "dmtsId", "1", "csrfToken", token)).statusCode() == 302
                && DAO.getDanhMucById(1) != null, "Cannot delete category used by assets");
        check(get(admin, PATH).body().contains("đang có tài sản"), "Asset reference error explained");
        var referenced = DAO.getDanhMucById(1);
        invalid = new LinkedHashMap<>(form); invalid.put("dmtsId", "1"); invalid.put("version", String.valueOf(referenced.getVersion()));
        invalid.put("maDanhMuc", "RENAMED_USED"); invalid.put("tenDanhMuc", referenced.getTenDanhMuc()); invalid.put("trangThai", "true");
        var blockedEdit = post(admin, invalid);
        check(blockedEdit.statusCode() == 400 && blockedEdit.body().contains("Không thể đổi mã"), "SQL trigger prevents renaming used code");
        check(post(admin, Map.of("action", "delete", "dmtsId", String.valueOf(id), "csrfToken", token)).statusCode() == 302
                && DAO.getDanhMucById(id) == null, "Unused category deleted");
        check(get(admin, PATH).body().contains("Xóa danh mục thành công."), "Delete success shown");
        HttpClient employee = PhongBanCrudCheck.login("NhanVien");
        check(get(employee, PATH).statusCode() == 302, "Employee cannot manage categories");
        check(post(employee, Map.of("action", "delete", "dmtsId", "1", "csrfToken", token)).statusCode() == 302,
                "Employee cannot delete categories");
        check(get(admin, "/admin/taikhoan").statusCode() == 200 && get(admin, "/admin/taisan").statusCode() == 200,
                "Account and asset modules still render");
        check(DAO.searchDanhMuc("' OR 1=1 --", null).isEmpty(), "Search SQL injection treated as data");
        checkAdditionalReferences(admin, token, code);
        System.out.println("CATEGORY CRUD CHECKS PASSED: " + checks);
    }

    private static void checkAdditionalReferences(HttpClient admin, String token, String prefix) throws Exception {
        DanhMuc parent = new DanhMuc();
        parent.setMaDanhMuc(prefix + "_P"); parent.setTenDanhMuc(prefix + " parent"); parent.setMoTa(""); parent.setTrangThai(true);
        DAO.insertDanhMuc(parent, 1);
        int parentId = find(parent.getMaDanhMuc()).getDmtsId();
        sql("INSERT INTO tbldanhmuctaisan(DMTS_MaDanhMuc,DMTS_TenDanhMuc,ParentId) VALUES(?,?,?)", prefix + "_C", prefix + " child", parentId);
        check(post(admin, Map.of("action", "delete", "dmtsId", String.valueOf(parentId), "csrfToken", token)).statusCode() == 302
                && DAO.getDanhMucById(parentId) != null, "Cannot delete parent category");
        check(get(admin, PATH).body().contains("còn danh mục con"), "Child category trigger translated");
        int childId = find(prefix + "_C").getDmtsId();
        DAO.deleteDanhMuc(childId);
        sql("INSERT INTO categoryattributedefinition(CategoryId,Code,Name,DataType) VALUES(?,?,?,'text')", parentId, "test", "Thuộc tính thử");
        post(admin, Map.of("action", "delete", "dmtsId", String.valueOf(parentId), "csrfToken", token));
        check(get(admin, PATH).body().contains("còn thuộc tính"), "Attribute reference trigger translated");
        sql("DELETE FROM categoryattributedefinition WHERE CategoryId=?", parentId);
        sql("INSERT INTO categoryauditlog(CategoryId,ActorId,Action,OccurredAt,AfterJson) VALUES(?,1,'Test',NOW(),'{}')", parentId);
        post(admin, Map.of("action", "delete", "dmtsId", String.valueOf(parentId), "csrfToken", token));
        check(get(admin, PATH).body().contains("lịch sử thay đổi"), "Audit history trigger translated");
        sql("DELETE FROM categoryauditlog WHERE CategoryId=?", parentId);
        DAO.deleteDanhMuc(parentId);
    }
}
