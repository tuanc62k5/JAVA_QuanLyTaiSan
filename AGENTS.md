# Quy ước phát triển JAVA_QUANLYTAISAN

- Đây là Java Web Servlet, JSP, JDBC, Maven theo MVC, chạy trên Eclipse với Tomcat. VS Code và Codex dùng để phát triển mã nguồn.
- Giữ `src/main/java`, `src/main/webapp` và các package `context`, `controller`, `dao`, `filter`, `model`.
- Không chuyển sang Spring Boot, React hoặc framework khác.
- Java 17 là phiên bản người dùng đã chọn. Giữ đồng bộ `pom.xml`, `.classpath`, compiler và Java facet của Eclipse.
- Không tự thay đổi phiên bản Java, Tomcat, thư viện hay Maven plugin khi chưa được người dùng đồng ý.
- Bảo toàn `.project`, `.classpath`, `.settings`. Chỉ sửa cấu hình khi cần thiết và giải thích lý do. Không ghi đè thay đổi cấu hình đang được người dùng hoặc IDE cập nhật mà chưa kiểm tra.
- Không chỉnh sửa trực tiếp `.class` hoặc `build/classes`. Các tệp biên dịch phải được tạo bởi compiler/build và không được stage vào Git.
- Giữ toàn bộ chức năng của các thành viên. Khi hợp nhất, đọc cả phần tracked và untracked trong stash; giữ nguyên stash và các bản sao lưu.
- Ưu tiên mã đơn giản, dễ đọc và phù hợp để sinh viên giải thích khi báo cáo.
- Sau mỗi chức năng, kiểm tra biên dịch, Servlet mapping, JSP, DAO, phân quyền và kết nối database. Ghi rõ giới hạn nếu database hoặc môi trường chạy thực tế chưa sẵn sàng.
- Kiểm thử ghi dữ liệu trên database riêng; không sửa dữ liệu thật chỉ để chạy kiểm thử.
- Không tự commit, push, xóa stash hoặc dùng `git reset --hard`.
