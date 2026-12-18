# Kiểm kê tài sản

Mở `/QuanLyTaiSan/admin/kiemke` bằng tài khoản Admin. Menu Kiểm kê tài sản hiện có trong bảng `adminmenu` đã trỏ đến đường dẫn này.

Chức năng dùng trực tiếp `tblkiemketaisan`, `tblchitietkiemke`, `tblsukienkiemke` cùng dữ liệu tài sản, cấp phát, phòng ban và tài khoản hiện có. Không cần migration hay nhập lại dữ liệu.

## Luồng sử dụng

1. Lập đợt nháp: chọn toàn bộ, phòng ban hoặc tài sản chưa cấp phát.
2. Bắt đầu: chốt thông tin dự kiến của các tài sản đang quản lý, chưa thanh lý. Phạm vi phòng ban dựa vào hồ sơ cấp phát, kể cả hồ sơ cũ cần xác minh; tài sản chưa rõ phòng ban có thể được rà soát trong phạm vi toàn bộ.
3. Ghi nhận từng tài sản: đã tìm thấy/chưa tìm thấy, mã nhận diện, serial, vị trí, người dùng, tình trạng, hư hỏng, phụ kiện và bằng chứng. Có thể thêm tài sản phát hiện ngoài sổ.
4. Đối soát chênh lệch: lý do, căn cứ và hướng xử lý. Mỗi lần sửa kết quả thực tế sẽ yêu cầu đối soát lại. Dữ liệu nguồn thay đổi sau ghi nhận cũng phải được kiểm tra lại trước khi gửi duyệt hoặc phê duyệt.
5. Gửi duyệt, trả lại để bổ sung hoặc duyệt hoàn thành. Việc duyệt cần kết luận; hủy cần lý do. Không xóa hồ sơ hay nhật ký. Hồ sơ có `KK_LaDuLieuCu=1` chỉ được tra cứu.
6. Theo dõi xử lý sau duyệt, kèm chứng từ/căn cứ khi hoàn tất; xuất CSV và xem nhật ký trước/sau.

Người kiểm kê là thông tin phân công trong hồ sơ. Theo phân quyền `/admin/*` hiện tại của dự án, các thao tác quản lý chỉ dành cho Admin. Ghi nhận kiểm kê không tự đổi trách nhiệm bàn giao, tạo tài sản chính thức, lập phiếu bảo trì hay thanh lý. Các nghiệp vụ đó cần chứng từ riêng; có thể lưu mã chứng từ tại phần xử lý sau kiểm kê.

## Kiểm tra tích hợp

Các lệnh sau chạy tại thư mục dự án bằng PowerShell, sử dụng Java/Maven/Tomcat đã cấu hình trong `.local/environment.json`. Bộ kiểm tra không cài thêm thư viện.

```powershell
$cfg = Get-Content -Raw .local/environment.json | ConvertFrom-Json
$env:JAVA_HOME = $cfg.javaHome
& (Join-Path $cfg.mavenHome 'bin/mvn.cmd') --offline --batch-mode --no-transfer-progress package
$java = Join-Path $cfg.javaHome 'bin/java.exe'
$cp = 'target/classes;src/main/webapp/WEB-INF/lib/mysql-connector-j-8.3.0.jar'

# Đọc database cấu hình hiện tại và sao chép sang database qlts_kiemke_<timestamp> mới.
# Tài khoản MySQL cần quyền CREATE DATABASE. Không ghi dữ liệu kiểm thử vào database gốc.
& $java -cp $cp scripts/KiemKeCheck.java --prepare

# Kiểm thử nghiệp vụ chỉ chấp nhận database qlts_kiemke_<timestamp>.
& $java '-Dquanlytaisan.db.config=.local/database-check/kiemke.properties' -cp $cp scripts/KiemKeCheck.java
```

Để kiểm tra HTTP/JSP, chạy một Tomcat riêng với WAR đã build và tham số JVM `-Dquanlytaisan.db.config=<đường dẫn tuyệt đối tới .local/database-check/kiemke.properties>`. Sau khi chạy kiểm thử nghiệp vụ ở trên:

```powershell
& $java '-Dquanlytaisan.db.config=.local/database-check/kiemke.properties' -cp $cp scripts/KiemKeCheck.java --http http://127.0.0.1:8082/QuanLyTaiSan
```

Không đặt `DB_URL` trỏ tới database gốc khi chạy kiểm thử: biến môi trường được `DBContext` ưu tiên hơn file properties. Mỗi lượt kiểm thử nghiệp vụ cần một bản sao mới. Database bản sao và file cấu hình kiểm thử nằm riêng để có thể kiểm tra lại kết quả; không commit thông tin cấu hình hoặc mật khẩu.
