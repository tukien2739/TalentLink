# T4E7942 · Kiểm thử thủ công luồng Sprint 2

## Môi trường và dữ liệu

1. Chạy JDK 17, MySQL và profile `dev` theo [README](../../README.md#chạy-trên-máy-local). Dùng schema thử riêng có seed dev.
2. Dùng ba phiên trình duyệt. Đăng nhập quản trị bằng `admin@talentlink.example` và đối tác bằng `doitac01@talentlink.example` với tài khoản mẫu trong README. Dành phiên còn lại cho sinh viên mới.
3. Tạo tên và email giả chưa tồn tại, ví dụ Nguyễn An Xuyên Suốt và `sprint2-e2e@example.test`. Nhập mật khẩu thử đáp ứng yêu cầu trang đăng ký. Chọn lịch phỏng vấn ở tương lai, theo giờ Việt Nam.

## Thao tác và kết quả mong đợi

| Ca | Vai trò và thao tác | Kết quả mong đợi |
|---|---|---|
| E2E-01 | Mở **Đăng ký**, điền tên, email, mật khẩu và xác nhận. Đăng nhập bằng tài khoản mới. | Đăng ký chuyển về màn đăng nhập. Tài khoản vào khu vực sinh viên. |
| E2E-02 | Mở **Hồ sơ**. Lưu ngày sinh, điện thoại, giới thiệu, vị trí Lập trình viên, nơi làm việc Hà Nội. Thêm học vấn Đại học Mẫu, ngành Công nghệ thông tin, bắt đầu 2021-09-01. Thêm Java, Spring Boot và MySQL, mỗi kỹ năng mức 3. | Quay lại hồ sơ vẫn thấy dữ liệu đã lưu. Hồ sơ có đủ thông tin, học vấn và kỹ năng để gửi duyệt. |
| E2E-03 | Sinh viên bấm **Gửi duyệt**. Đối tác tìm theo tên đầy đủ lúc này. | Sinh viên thấy trạng thái Chờ duyệt. Đối tác chưa tìm thấy hồ sơ. |
| E2E-04 | Quản trị mở **Duyệt hồ sơ**, chọn đúng sinh viên, xem và chọn **Duyệt**. | Hồ sơ rời hàng chờ và được công khai. |
| E2E-05 | Đối tác tìm lại theo tên và mở chi tiết hồ sơ. | Tìm thấy đúng sinh viên. Có nội dung hồ sơ và không hiển thị email hay số điện thoại của sinh viên. |
| E2E-06 | Trên chi tiết, lưu vào shortlist với ghi chú “Ghi chú QA xuyên suốt”. Mở **Shortlist**. | Một mục đúng ứng viên và đúng ghi chú. |
| E2E-07 | Mở **Gửi yêu cầu phỏng vấn**, nhập vị trí Lập trình viên QA, hình thức Trực tuyến, giờ tương lai và ghi chú. | Danh sách yêu cầu của đối tác có mục mới đang chờ quản trị xử lý. |
| E2E-08 | Quản trị mở **Yêu cầu phỏng vấn** và chuyển đúng yêu cầu cho sinh viên. | Yêu cầu được chuyển, sinh viên nhìn thấy lời mời và thời gian đề xuất. |
| E2E-09 | Sinh viên mở **Lời mời phỏng vấn** và chấp nhận. Đối tác tải lại danh sách. | Cả hai thấy trạng thái Đã chấp nhận, thời gian đã chốt khớp thời gian đề xuất. |

## Ghi nhận và xử lý lỗi

Với mỗi ca, ghi SHA, trình duyệt, kích thước màn hình, thời điểm, kết quả thực tế và PASS hoặc FAIL. Khi có FAIL, mở GitHub Issue với mã ca, vai trò, bước tái hiện, mong đợi, thực tế và ảnh hoặc log đã lọc dữ liệu cá nhân. Liên kết PR sửa lỗi vào issue, chạy lại ca lỗi và các ca phụ thuộc, rồi ghi bằng chứng chạy lại trước khi đóng.

## Biên bản 01/12/2026

- Baseline kiểm thử: `aeb74dac954ed95eca899688012757375c3d3a03`. JDK 17, MySQL dùng riêng Worker03, Chrome ở 1366 px.
- E2E-01 đến E2E-09 đều PASS khi chạy qua form trình duyệt, gồm kiểm tra hồ sơ chưa công khai và thông tin liên hệ.
- Không phát hiện lỗi sản phẩm trong chín ca, số issue mới: 0.
