# Kịch bản TalentLink Sprint 2 trong 15 phút

## Chuẩn bị

- Chạy JDK 17 và MySQL 8.4 cùng profile `dev` theo [README](../README.md#chạy-trên-máy-local). Tạo schema demo riêng. Flyway nạp người dùng, công ty, kỹ năng và hồ sơ giả từ seed dev.
- Mở ba phiên trình duyệt riêng cho sinh viên, quản trị và đối tác. Dùng `admin@talentlink.example` và `doitac01@talentlink.example` với mật khẩu dev trong [README](../README.md#tài-khoản-mẫu-trên-profile-dev). Sinh viên tạo tài khoản ở phút 2.
- Dùng email giả chưa đăng ký, ví dụ `demo-defense@example.test`, và đặt mật khẩu thử ngay lúc đăng ký. Nếu trình diễn lại trên schema cũ, chọn email giả khác để tạo hồ sơ mới.

## Dữ liệu nhập trong demo

| Mục | Dữ liệu |
|---|---|
| Hồ sơ | Nguyễn Minh Demo · 2000-01-01 · 0912345678 · Backend Developer · Hà Nội · Tìm cơ hội thực tập backend |
| Học vấn | Đại học Mẫu · Công nghệ thông tin · bắt đầu 2021-09-01 |
| Kỹ năng | Java, Spring Boot và MySQL, mỗi kỹ năng mức 3 |
| Tìm kiếm | Tên Nguyễn Minh Demo, Hà Nội, Java tối thiểu mức 3 |
| Shortlist | Phù hợp vị trí Backend Developer |
| Phỏng vấn | Backend Developer, Trực tuyến, một thời điểm sau hiện tại theo giờ Việt Nam, ghi chú “Demo phỏng vấn” |

## Trình diễn

| Phút | Vai trò và thao tác | Kết quả nói với hội đồng |
|---|---|---|
| 0–2 | Trang chủ và đăng nhập. Mở dashboard quản trị. | Giới thiệu ba vai trò và số liệu từ MySQL. |
| 2–5 | Sinh viên đăng ký, nhập thông tin cá nhân, học vấn và ba kỹ năng mẫu. | Thanh hoàn thiện đạt ít nhất 60%. Hồ sơ mới vẫn riêng tư. |
| 5–7 | Sinh viên bấm **Gửi duyệt**. Đối tác tìm thử trước khi ADMIN duyệt. ADMIN mở **Duyệt hồ sơ**, xem và duyệt. | Hồ sơ Chờ duyệt vắng mặt trong tìm kiếm. Sau khi duyệt, hồ sơ chuyển Công khai và sinh viên có thông báo. |
| 7–10 | Đối tác tìm lại bằng bộ lọc, mở chi tiết và lưu shortlist cùng ghi chú mẫu. | Kết quả có đúng hồ sơ, che email và điện thoại. Shortlist chỉ hiện cho chủ sở hữu. |
| 10–13 | Đối tác gửi yêu cầu phỏng vấn. ADMIN mở thông báo và chuyển yêu cầu cho sinh viên. Sinh viên mở lời mời và chấp nhận. | Chuỗi trạng thái Chờ xử lý → Đã chuyển → Đã chấp nhận. Lịch chốt theo giờ đề xuất. |
| 13–15 | Đối tác mở thông báo phản hồi. Sinh viên đối chiếu lượt xem. Quay về dashboard quản trị. | Minh họa link thông báo mở đúng yêu cầu, số chưa đọc thay đổi và thống kê sau luồng. |

## Ảnh giao diện

Ảnh chụp ở 1366 px từ bản Sprint 2 chạy với schema QA và dữ liệu giả.

- [Trang chủ](demo/screens/home.png)
- [Hồ sơ sinh viên](demo/screens/student-profile.png)
- [Dashboard quản trị](demo/screens/admin-dashboard.png)
- [Tìm ứng viên](demo/screens/partner-search.png)
- [Chi tiết ứng viên](demo/screens/partner-candidate.png)
- [Danh sách shortlist](demo/screens/partner-shortlist.png)
- [Xử lý yêu cầu phỏng vấn](demo/screens/admin-interviews.png)
- [Lời mời của sinh viên](demo/screens/student-interviews.png)
- [Hộp thông báo](demo/screens/notifications.png)
