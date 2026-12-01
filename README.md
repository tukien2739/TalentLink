# TalentLink

## Chạy trên máy local

Cần Git, JDK 17 và MySQL 8.4. Repo có Maven Wrapper, nên không cần cài Maven riêng.

Cài JDK 17 và đặt `JAVA_HOME` trỏ đến JDK đó. Trên macOS, có thể chạy `export JAVA_HOME="$(/usr/libexec/java_home -v 17)"`. Từ thư mục gốc của dự án, chạy `./mvnw --version` (Windows dùng `.\mvnw.cmd --version`) để xác nhận Maven dùng Java 17. Maven Wrapper sẽ tải phiên bản Maven của dự án nếu máy chưa có bản đã tải.

Khởi động MySQL. Nếu chưa có database và tài khoản cho TalentLink, đăng nhập bằng tài khoản quản trị MySQL và chạy khối SQL sau. Đổi `your-local-password` thành mật khẩu bạn chọn.

```sql
CREATE DATABASE IF NOT EXISTS talentlink_dev CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'talentlink_dev'@'127.0.0.1' IDENTIFIED BY 'your-local-password';
GRANT ALL PRIVILEGES ON talentlink_dev.* TO 'talentlink_dev'@'127.0.0.1';
```

Đặt các biến môi trường sau trong terminal dùng để chạy ứng dụng. Nếu tài khoản đã tồn tại, dùng thông tin đăng nhập hiện tại của bạn.

```sh
export SPRING_PROFILES_ACTIVE=dev
export DB_URL='jdbc:mysql://127.0.0.1:3306/talentlink_dev'
export DB_USERNAME='talentlink_dev'
export DB_PASSWORD='your-local-password'
```

Trên Windows PowerShell, đặt các biến theo dạng `$env:DB_USERNAME = 'talentlink_dev'`. Có thể bỏ `DB_PASSWORD` nếu tài khoản MySQL local dùng mật khẩu rỗng.

Từ thư mục gốc của dự án, chạy các lệnh sau để build và khởi động ứng dụng.

```sh
./mvnw clean package
./mvnw spring-boot:run
```

Trên Windows, dùng `.\mvnw.cmd clean package` và `.\mvnw.cmd spring-boot:run`.

Mở `http://localhost:8080/`. Trang chủ trả HTTP 200 cho khách, dùng layout chung và có tiêu đề tab **TalentLink**.

Profile `dev` lấy cấu hình kết nối từ `application-dev.properties`. Flyway chạy các migration trong `src/main/resources/db/migration` và nạp dữ liệu giả lập từ V2 trong `src/main/resources/db/dev`. Hibernate kiểm tra schema khi khởi động với `ddl-auto=validate`. Dùng schema riêng cho demo để không ghi vào dữ liệu đang dùng.

### Chạy trực tiếp từ IntelliJ IDEA

Mở đúng thư mục worktree, import Maven từ `pom.xml` và chọn Project SDK 17. Cấu hình **TalentLink dev** trong `.run/` chạy lớp `TalentLinkApplication` với profile `dev` và dùng thư mục gốc của worktree làm thư mục làm việc.

Trong mỗi worktree, tạo tệp `.talentlink-dev.properties` ở thư mục gốc. Tệp đã được Git bỏ qua. Điền thông tin của tài khoản MySQL local có quyền trên schema phát triển riêng của worktree và giới hạn quyền đọc tệp, ví dụ `chmod 600 .talentlink-dev.properties` trên macOS/Linux.

```properties
DB_URL=jdbc:mysql://127.0.0.1:3306/talentlink_worktree_dev
DB_USERNAME=your-local-user
DB_PASSWORD=
server.port=8081
```

Điền mật khẩu local sau dấu `=` nếu tài khoản yêu cầu. Đặt `server.port` khác nhau nếu chạy nhiều worktree đồng thời. Chọn **TalentLink dev** trên thanh công cụ IntelliJ rồi bấm **Run** hoặc **Debug**. Mở `http://127.0.0.1:<server.port>/`.

#
### Chạy bản demo bằng Docker Compose

Cần Docker Engine hoặc Docker Desktop có Compose v2. Tại thư mục repo, chạy `docker compose up --build` rồi mở `http://127.0.0.1:8080`. Compose build ứng dụng JDK 17, chờ MySQL 8.4 sẵn sàng, sau đó Flyway tạo schema và nạp dữ liệu mẫu theo profile `dev`. Dùng các tài khoản mẫu bên dưới.

MySQL chỉ có cổng nội bộ trong mạng Compose. Đây là cấu hình chạy demo cá nhân, với thông tin đăng nhập giả. Nếu 8080 đang dùng, chạy `TALENTLINK_HTTP_PORT=8084 docker compose up --build` với cổng local trống. Dùng `docker compose down` để dừng. Các volume giữ MySQL và tệp tải lên cho lần chạy sau.

GitHub Actions chạy Maven JDK 17 và khởi động Compose để kiểm tra HTTP, Flyway và storage trên PR đến `integration/sprint-2` hoặc `main`, và sau cập nhật các nhánh đó.

## Tài khoản mẫu trên profile dev

Mở `http://localhost:8080/login` và nhập email cùng mật khẩu mẫu `TalentLinkDev2026!`. MySQL lưu hash BCrypt có salt riêng cho từng tài khoản. Chỉ dùng bộ dữ liệu và mật khẩu mẫu trên database phát triển.

| Vai trò | Email mẫu |
| --- | --- |
| Quản trị viên | `admin@talentlink.example` |
| Đối tác tuyển dụng | `doitac01@talentlink.example`, `doitac02@talentlink.example`, `doitac03@talentlink.example` |
| Sinh viên | Từ `sinhvien01@talentlink.example` đến `sinhvien15@talentlink.example` |

V2 tạo một công ty cho mỗi đối tác, 15 hồ sơ sinh viên có học vấn, kỹ năng, dự án và chứng chỉ, cùng 30 kỹ năng trong danh mục. Bộ dữ liệu còn có các ví dụ về lịch sử duyệt, danh sách lưu, lời mời phỏng vấn, thông báo và lượt xem.

Mỗi tài khoản được chuyển tới trang chủ theo quyền sau khi đăng nhập. `ADMIN` vào dashboard `/admin`, `PARTNER` vào `/partner`, và `STUDENT` vào `/me`. Ứng dụng ánh xạ `RECRUITER` và `CANDIDATE` trong MySQL thành quyền `PARTNER` và `STUDENT`.

Tùy chọn **Giữ đăng nhập** có hiệu lực 14 ngày. Đặt biến môi trường `TALENTLINK_REMEMBER_ME_KEY` bằng một giá trị ngẫu nhiên riêng nếu cần giữ hiệu lực cookie qua lần khởi động lại. Khi biến này trống, Spring Security tạo khóa mới khi ứng dụng khởi động. Đăng xuất kết thúc phiên và xóa cookie ghi nhớ trong trình duyệt.

### Đăng ký sinh viên

Mở `http://localhost:8080/register` để tạo tài khoản sinh viên. Mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte UTF-8. Khi biểu mẫu có lỗi, ứng dụng giữ họ tên và email, rồi yêu cầu nhập lại mật khẩu. Sau khi đăng ký, người dùng được chuyển về trang đăng nhập.

Migration V3 bổ sung `profiles.visibility` với giá trị mặc định `PRIVATE`. Tài khoản sinh viên mới và hồ sơ riêng tư chỉ chứa họ tên được tạo trong cùng một giao dịch.

### Đổi và đặt lại mật khẩu

Sau khi đăng nhập, chọn **Đổi mật khẩu** trên thanh điều hướng. Cần nhập đúng mật khẩu hiện tại. Sau khi đổi, ứng dụng kết thúc phiên hiện tại và yêu cầu đăng nhập lại.

Đặt lại mật khẩu cục bộ mặc định tắt. Dùng DB dữ liệu giả trên máy cá nhân, bind HTTP vào `127.0.0.1`, và thêm profile `otp-local` bên cạnh `dev`. Tạo thư mục nằm ngoài repo bằng `mktemp -d`, xác nhận quyền `0700` và truyền đường dẫn qua `TALENTLINK_OTP_LOCAL_DIRECTORY`. Không bật profile này trên môi trường dùng chung hoặc thông qua proxy/tunnel.

Tại trang đăng nhập, chọn **Quên mật khẩu?** và gửi yêu cầu. Lấy mã từ tệp `reset-*.otp` mới trong thư mục riêng. Ứng dụng tạo tệp với quyền `0600` và chỉ ghi mã, không ghi email. Xóa tệp sau khi đọc và xóa thư mục thử khi kết thúc. Migration V4 lưu hash của OTP. Mã hết hạn sau 10 phút, bị chặn sau 5 lần nhập sai, chỉ dùng được một lần và có thể yêu cầu lại sau 60 giây. Môi trường triển khai cần kênh giao mã riêng trước khi mở tính năng.

### Quản trị tài khoản

Đăng nhập bằng tài khoản `ADMIN`, rồi mở `/admin/users`. Danh sách hiển thị tối đa 10 tài khoản mỗi trang và lọc được theo tên hoặc email, vai trò và trạng thái khóa. Khi tạo đối tác, nhập tên người dùng, email, mật khẩu ban đầu và tên công ty. Ứng dụng tạo công ty và tài khoản trong cùng một giao dịch. V5 bổ sung tên hiển thị của tài khoản.

Khóa hoặc mở khóa cần xác nhận trên trang riêng. Quản trị viên không thể tự khóa. Một tài khoản bị khóa sẽ mất phiên đang dùng ở lần truy cập trang tiếp theo và chỉ đăng nhập lại được sau khi mở khóa.

### Hồ sơ sinh viên

Sinh viên đăng nhập rồi mở `/me/profile` để xem và cập nhật hồ sơ của mình. Họ tên là trường bắt buộc. Ngày sinh dùng định dạng `YYYY-MM-DD`. Số điện thoại nhận 10 chữ số bắt đầu bằng `0` hoặc định dạng quốc tế bắt đầu bằng `+`. V6 bổ sung ngày sinh, số điện thoại, vị trí và nơi làm việc mong muốn cho bảng `profiles`.

Mục **Học vấn** trên cùng trang cho phép thêm, sửa và xác nhận xóa. Nhập ngày theo `YYYY-MM-DD` và để trống ngày kết thúc nếu đang học. GPA là tùy chọn, nhận giá trị từ 0 đến 4. Migration V7 bổ sung cột GPA và kiểm tra miền giá trị trong MySQL.

## Demo Sprint 2

[Kịch bản bảo vệ 15 phút, dữ liệu mẫu và bộ ảnh](docs/demo.md) đi qua ba vai trò, từ đăng ký sinh viên đến chốt lịch phỏng vấn.

| Sinh viên | Đối tác | Quản trị |
|---|---|---|
| [Hồ sơ sinh viên](docs/demo/screens/student-profile.png) | [Tìm ứng viên](docs/demo/screens/partner-search.png) | [Dashboard thống kê](docs/demo/screens/admin-dashboard.png) |
| [Lời mời phỏng vấn](docs/demo/screens/student-interviews.png) | [Chi tiết ứng viên](docs/demo/screens/partner-candidate.png) | [Xử lý phỏng vấn](docs/demo/screens/admin-interviews.png) |

## Quy ước làm việc nhóm

- Đặt tên nhánh `feature/<tên-task>`. Khi task có mã, dùng dạng `feature/<mã-task-viết-thường>-<tên-ngắn>`, ví dụ `feature/t4e791f-bootstrap-talentlink`.
- Khi task có mã, viết commit theo dạng `<loại>: <mã-task> <mô-tả>`. Dùng `feat` cho tính năng, `fix` cho sửa lỗi và `docs` cho tài liệu. Ví dụ `feat: T4E791F khởi tạo TalentLink`.
- Mở PR từ nhánh feature vào base được giao. PR tích hợp nội bộ Sprint 2 mặc định vào `integration/sprint-2`. Yêu cầu nộp bài chính thức vẫn theo chỉ dẫn của giảng viên.
- Đặt mã task trong tiêu đề PR khi có mã và điền kết quả kiểm tra theo [mẫu PR](.github/pull_request_template.md). Quy trình dành cho AI Coding Agent được ghi trong [AGENTS.md](AGENTS.md).
- Mỗi PR vào `main` cần ít nhất một thành viên khác phê duyệt trước khi merge. Quy tắc bảo vệ `main` trên GitHub thực thi yêu cầu này.

## Layout cho trang mới

Gọi fragment `fragments/layout :: page` với tiêu đề tab và phần nội dung của trang. Header, footer, Bootstrap và vùng thông báo được lấy từ layout.

```html
<!DOCTYPE html>
<html lang="vi" xmlns:th="http://www.thymeleaf.org"
      th:replace="~{fragments/layout :: page('Tiêu đề · TalentLink', ~{::#page-content})}">
<body>
<section id="page-content">
    <h1>Tiêu đề trang</h1>
</section>
</body>
</html>
```

Đặt `successMessage`, `errorMessage` hoặc `infoMessage` trong model để dùng vùng thông báo. Sau khi chuyển hướng có thể đặt các giá trị này bằng `RedirectAttributes.addFlashAttribute`. Menu lấy vai trò và email đăng nhập từ Spring Security. Khi thêm route bên dưới `/me`, `/partner` hoặc `/admin`, quy tắc bảo mật áp dụng theo vai trò tương ứng.

## Xử lý lỗi và thông báo flash

Dùng `BusinessRuleException` khi thao tác vi phạm quy tắc nghiệp vụ và `ResourceNotFoundException` khi bản ghi không tồn tại. `GlobalExceptionHandler` hiển thị trang tương ứng với HTTP 422, 404 hoặc 403 cho lỗi quyền truy cập. Spring Boot dùng các trang lỗi chung cho lỗi được chuyển qua `/error`, gồm lỗi 500. Nội dung trang lỗi dùng thông báo cố định dành cho người dùng.

Khi một thao tác cần chuyển hướng, gọi `redirectAttributes.addFlashAttribute("successMessage", "Đã lưu thay đổi.")` hoặc dùng `errorMessage` cho lỗi, rồi trả về `redirect:` đến trang đích. Layout hiển thị thông báo ở lần mở trang đó. Đăng xuất và đăng nhập thất bại đã dùng cơ chế này.

### Email thử nghiệm với MailHog

Dùng dữ liệu giả và chỉ mở các cổng trên localhost. Chạy [MailHog](https://github.com/mailhog/MailHog) với cấu hình sau:

```bash
MailHog -smtp-bind-addr=127.0.0.1:1025 -api-bind-addr=127.0.0.1:8025 -ui-bind-addr=127.0.0.1:8025
```

Khởi động ứng dụng với `SPRING_PROFILES_ACTIVE=dev,mailhog` và `SERVER_ADDRESS=127.0.0.1`. Trong chế độ này, mã đặt lại mật khẩu và thông báo phỏng vấn đến hộp thư MailHog tại `http://127.0.0.1:8025`. SMTP cố định tại `127.0.0.1:1025`. Đóng MailHog sau khi thử và tránh dùng chức năng chuyển tiếp thư. Profile `dev,otp-local` vẫn dùng thư mục OTP riêng để kiểm thử không cần SMTP.
