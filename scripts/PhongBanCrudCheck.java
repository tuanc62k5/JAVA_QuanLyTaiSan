// Run after mvn package against a local test server:
// java -cp "target/classes;target/QuanLyTaiSan/WEB-INF/lib/*" scripts/PhongBanCrudCheck.java http://127.0.0.1:8080/QuanLyTaiSan
// Uses .local/database.properties, creates temporary fixtures, and removes them in finally.
import context.DBContext;
import dao.PhongBanDAO;
import model.PhongBan;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.time.Duration;

class PhongBanCrudCheck {
    static String base;
    static int checks;
    static final PhongBanDAO dao = new PhongBanDAO();

    static HttpClient client() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .connectTimeout(Duration.ofSeconds(10)).build();
    }

    static void check(boolean success, String label) {
        if (!success) throw new AssertionError(label);
        checks++;
        System.out.println("PASS: " + label);
    }

    static HttpResponse<String> get(HttpClient client, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(20))
                .GET().build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    static HttpResponse<String> post(HttpClient client, Map<String, String> data) throws Exception {
        return postTo(client, "/admin/phongban", data);
    }

    static HttpResponse<String> postTo(HttpClient client, String path, Map<String, String> data) throws Exception {
        String body = data.entrySet().stream().map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .reduce((left, right) -> left + "&" + right).orElse("");
        return client.send(HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    static String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }

    static HttpClient login(String role) throws Exception {
        try (Connection connection = new DBContext().getConnection();
             var statement = connection.prepareStatement("SELECT TK_TenDangNhap, TK_MatKhau FROM tbltaikhoan "
                     + "WHERE TK_VaiTro = ? AND TK_TrangThai = 1 ORDER BY TK_ID LIMIT 1")) {
            statement.setString(1, role);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) throw new IllegalStateException("Need an active " + role + " test account.");
                HttpClient client = client();
                check(postTo(client, "/login", Map.of("username", rows.getString(1), "password", rows.getString(2)))
                        .statusCode() == 302, role + " login");
                return client;
            }
        }
    }

    static String token(String html) {
        var match = Pattern.compile("name=\"csrfToken\" value=\"([^\"]+)\"").matcher(html);
        if (!match.find()) throw new AssertionError("CSRF token missing from form");
        return match.group(1);
    }

    static PhongBan find(String code) throws Exception {
        return dao.searchPhongBan(code, null).stream().filter(pb -> code.equals(pb.getMaPhongBan())).findFirst().orElse(null);
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Supply the local application URL.");
        URI uri = URI.create(args[0]);
        if (!"http".equals(uri.getScheme()) || !("localhost".equals(uri.getHost()) || "127.0.0.1".equals(uri.getHost()))) {
            throw new IllegalArgumentException("Only a local HTTP test server is supported.");
        }
        base = args[0].replaceAll("/+$", "");
        String code = "CHECK_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String updatedCode = code + "_U";
        String fixtureUsername = "phongban_" + UUID.randomUUID().toString().replace("-", "");
        int departmentId = 0;
        try {
            HttpClient guest = client();
            check(get(guest, "/admin/phongban").statusCode() == 302, "Guest cannot list departments");
            check(post(guest, Map.of("action", "create")).statusCode() == 302, "Guest cannot create departments");
            HttpClient admin = login("Admin");
            var listing = get(admin, "/admin/phongban");
            if (listing.statusCode() != 200) {
                System.out.println("Department list status=" + listing.statusCode() + ", redirect="
                        + listing.headers().firstValue("Location").orElse("none"));
            }
            check(listing.statusCode() == 200 && listing.body().contains("Quản lý phòng ban"), "List JSP compiles and renders UTF-8");
            for (PhongBan existing : dao.searchPhongBan("", null)) {
                check(listing.body().contains("data-department-id=\"" + existing.getPbId() + "\""), "Database row appears in list");
            }
            var createPage = get(admin, "/admin/phongban?action=create");
            check(createPage.statusCode() == 200 && createPage.body().contains("Thêm phòng ban mới"), "Create form renders");
            String csrf = token(createPage.body());
            check(post(admin, Map.of("action", "edit", "pbId", "bad", "csrfToken", csrf)).statusCode() == 400,
                    "Malformed edit ID rejected without null unboxing");
            check(post(admin, Map.of("action", "delete", "pbId", "bad", "csrfToken", csrf)).statusCode() == 400,
                    "Malformed delete ID rejected without null unboxing");
            check(post(admin, Map.of("action", "edit", "csrfToken", csrf)).statusCode() == 400,
                    "Missing edit ID rejected without null unboxing");
            var form = new LinkedHashMap<>(Map.of("action", "create", "csrfToken", csrf,
                    "maPhongBan", code, "tenPhongBan", "<b>Phòng thử nghiệm & kiểm tra</b>",
                    "diaChi", "Tầng 3, tòa nhà thử nghiệm", "soDienThoai", "0901234567",
                    "nguoiPhuTrach", "Nguyễn Văn Kiểm Tra", "trangThai", "true"));
            var invalid = new LinkedHashMap<>(form);
            invalid.remove("csrfToken");
            check(post(admin, invalid).statusCode() == 403 && find(code) == null, "Missing CSRF token rejected without insert");
            invalid = new LinkedHashMap<>(form);
            invalid.put("maPhongBan", " ");
            check(post(admin, invalid).statusCode() == 400 && find(code) == null, "Blank code rejected");
            invalid = new LinkedHashMap<>(form);
            invalid.put("tenPhongBan", " ");
            check(post(admin, invalid).statusCode() == 400 && find(code) == null, "Blank name rejected");
            invalid = new LinkedHashMap<>(form);
            invalid.put("maPhongBan", "X".repeat(31));
            check(post(admin, invalid).statusCode() == 400, "Overlong code rejected");
            invalid = new LinkedHashMap<>(form);
            invalid.put("soDienThoai", "invalid");
            check(post(admin, invalid).statusCode() == 400 && find(code) == null, "Invalid phone rejected");
            invalid = new LinkedHashMap<>(form);
            invalid.put("trangThai", "invalid");
            check(post(admin, invalid).statusCode() == 400 && find(code) == null, "Invalid status rejected");
            check(post(admin, form).statusCode() == 302, "Create redirects after save");
            PhongBan saved = find(code);
            check(saved != null, "Created department persisted in MySQL");
            departmentId = saved.getPbId();
            check(form.get("tenPhongBan").equals(saved.getTenPhongBan()) && saved.isTrangThai()
                    && form.get("diaChi").equals(saved.getDiaChi()) && form.get("soDienThoai").equals(saved.getSoDienThoai())
                    && form.get("nguoiPhuTrach").equals(saved.getNguoiPhuTrach()) && saved.getNgayTao() != null,
                    "All form fields and creation date persisted");
            var filtered = get(admin, "/admin/phongban?keyword=" + encode(code) + "&trangThai=true");
            check(filtered.statusCode() == 200 && filtered.body().contains("data-department-id=\"" + departmentId + "\""), "Search and active filter find new row");
            check(filtered.body().contains("&lt;b&gt;Phòng thử nghiệm &amp; kiểm tra&lt;/b&gt;")
                    && !filtered.body().contains("<b>Phòng thử nghiệm"), "Stored text escaped in list");
            check(post(admin, form).statusCode() == 400, "Duplicate department code rejected");
            var editPage = get(admin, "/admin/phongban?action=edit&id=" + departmentId);
            check(editPage.statusCode() == 200 && editPage.body().contains("&lt;b&gt;Phòng thử nghiệm"), "Edit form prefilled and escaped");
            form.put("action", "edit");
            form.put("pbId", String.valueOf(departmentId));
            form.put("maPhongBan", updatedCode);
            form.put("tenPhongBan", "Phòng đã cập nhật");
            form.put("trangThai", "false");
            check(post(admin, form).statusCode() == 302, "Update redirects after save");
            saved = dao.getPhongBanById(departmentId);
            check(updatedCode.equals(saved.getMaPhongBan()) && "Phòng đã cập nhật".equals(saved.getTenPhongBan())
                    && !saved.isTrangThai(), "Edit changes persisted in MySQL");
            check(post(admin, form).statusCode() == 302, "Saving unchanged department succeeds");
            filtered = get(admin, "/admin/phongban?keyword=" + encode(updatedCode) + "&trangThai=false");
            check(filtered.statusCode() == 200 && filtered.body().contains("data-department-id=\"" + departmentId + "\""), "Inactive filter finds updated row");
            filtered = get(admin, "/admin/phongban?keyword=" + encode(updatedCode) + "&trangThai=true");
            check(filtered.statusCode() == 200 && !filtered.body().contains("data-department-id=\"" + departmentId + "\""), "Active filter excludes inactive row");
            check(get(admin, "/admin/phongban?action=edit&id=bad").statusCode() == 400, "Malformed ID handled");
            check(get(admin, "/admin/phongban?action=edit&id=2147483647").statusCode() == 404, "Missing department handled");
            check(get(admin, "/admin/phongban?action=delete&id=" + departmentId).statusCode() == 400
                    && dao.getPhongBanById(departmentId) != null, "GET cannot delete data");
            check(get(admin, "/WEB-INF/views/admin/phongban/form.jsp").statusCode() == 404, "JSP cannot be accessed directly");

            HttpClient employee = login("NhanVien");
            check(get(employee, "/admin/phongban").statusCode() == 302, "Employee cannot access department management");
            var deletion = Map.of("action", "delete", "pbId", String.valueOf(departmentId), "csrfToken", csrf);
            check(post(employee, deletion).statusCode() == 302 && dao.getPhongBanById(departmentId) != null,
                    "Employee cannot delete department");

            try (Connection connection = new DBContext().getConnection();
                 var statement = connection.prepareStatement("INSERT INTO tbltaikhoan "
                         + "(TK_TenDangNhap, TK_MatKhau, TK_HoTen, TK_VaiTro, TK_TrangThai, PB_ID) VALUES (?, ?, ?, 'NhanVien', 0, ?)")) {
                statement.setString(1, fixtureUsername);
                statement.setString(2, UUID.randomUUID().toString());
                statement.setString(3, "Temporary department integration fixture");
                statement.setInt(4, departmentId);
                statement.executeUpdate();
            }
            check(post(admin, deletion).statusCode() == 302 && dao.getPhongBanById(departmentId) != null,
                    "Referenced department cannot be deleted");
            check(get(admin, "/admin/phongban").body().contains("Không thể xóa phòng ban đang có tài khoản"),
                    "Reference error shown to user");
            removeFixtureAccount(fixtureUsername);
            check(post(admin, deletion).statusCode() == 302 && dao.getPhongBanById(departmentId) == null,
                    "Unreferenced department deleted from MySQL");
            check(get(admin, "/admin/phongban").body().contains("Xóa phòng ban thành công."), "Delete success shown to user");
            System.out.println("DEPARTMENT CRUD CHECKS PASSED: " + checks);
        } finally {
            removeFixtureAccount(fixtureUsername);
            // Only remove this run's uniquely named fixtures, even if a check failed midway.
            for (String fixtureCode : new String[]{code, updatedCode}) {
                PhongBan fixture = find(fixtureCode);
                if (fixture != null) dao.deletePhongBan(fixture.getPbId());
            }
            System.out.println("Temporary fixtures cleaned up.");
        }
    }

    static void removeFixtureAccount(String username) throws Exception {
        try (Connection connection = new DBContext().getConnection();
             var statement = connection.prepareStatement("DELETE FROM tbltaikhoan WHERE TK_TenDangNhap = ?")) {
            statement.setString(1, username);
            statement.executeUpdate();
        }
    }
}
