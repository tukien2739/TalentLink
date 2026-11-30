# T4E7934 — Gửi duyệt và rút công khai hồ sơ

`profiles.visibility` là nguồn trạng thái. V13 mở rộng CHECK hiện có, giữ mặc định `PRIVATE` và bảo toàn giá trị `PRIVATE`, `PUBLIC` đã lưu.

| Trạng thái hiện tại | Sinh viên gửi duyệt | Sinh viên rút về Riêng tư |
|---|---|---|
| `PRIVATE` (Riêng tư) | → `PENDING` nếu đủ điều kiện | Từ chối |
| `PENDING` (Chờ duyệt) | Từ chối | → `PRIVATE` |
| `PUBLIC` (Công khai) | Từ chối | → `PRIVATE` |
| `REJECTED` (Bị từ chối) | → `PENDING` nếu đủ điều kiện | → `PRIVATE` |

Gửi duyệt dùng điểm từ `ProfileCompletionService` và yêu cầu ít nhất 60% cùng ba ID kỹ năng phân biệt, hợp lệ theo cùng quy tắc với điểm hoàn thiện. Kỹ năng đã gắn hợp lệ vẫn được tính khi danh mục ẩn kỹ năng để ngừng gắn mới. Chỉnh sửa dữ liệu không tự đổi trạng thái. Hai POST chỉ định hành động cố định và xác định chủ hồ sơ từ phiên đăng nhập.

## Hợp đồng cho T4E7935

- Quản trị chỉ quyết định khi trạng thái đang là `PENDING`. Duyệt chuyển đến `PUBLIC`, từ chối chuyển đến `REJECTED`.
- Mở rộng `ProfileVisibilityService` và tái sử dụng enum `ProfileVisibility`. Dùng principal quản trị và kiểm tra quyền ở backend. Mã định danh hồ sơ chỉ xác định đích của thao tác quản trị.
- Khóa cùng dòng `profiles` trong giao dịch, kiểm tra trạng thái sau khi có khóa và cập nhật với điều kiện `visibility = 'PENDING'`. Chỉ ghi lịch sử duyệt nếu đúng một dòng chuyển trạng thái. Cập nhật và ghi lịch sử trong cùng giao dịch.
- Sinh viên rút hồ sơ trong lúc quản trị quyết định sẽ được tuần tự hóa trên cùng dòng. Nếu yêu cầu rút lấy khóa trước, quyết định duyệt phải bị từ chối vì hồ sơ đã rời `PENDING`.
- Task này cung cấp trạng thái và thao tác sinh viên. Trang quản trị và ghi lịch sử thuộc T4E7935.

## Minh chứng kiểm thử

- JDK 17 và Maven Wrapper `clean verify` đạt 53 ca, gồm 15 ca mới, 0 lỗi và 0 bỏ qua. Unit test kiểm tra đủ ma trận, ngưỡng 59/60, 2/3 kỹ năng phân biệt, kỹ năng không hợp lệ và kiểm tra số dòng cập nhật.
- HTTP với MySQL riêng của Worker 01 trên cổng 8082 kiểm tra hai trường hợp chỉ đủ một điều kiện, đủ cả hai, gửi lại, rút, gửi/rút lặp, quyền, ownership, CSRF và không có luồng tự duyệt. Hai phiên của cùng sinh viên đồng thời gửi một hồ sơ đủ điều kiện. Một yêu cầu thành công, yêu cầu kia nhận thông báo từ chối và trạng thái lưu là `PENDING`. Fixture đã được dọn.
- T4E7932 và T4E7933 giữ nguyên các bài kiểm thử. HTTP xác nhận liên kết xem trước và mức hoàn thiện vẫn xuất hiện, đồng thời `/me/profile/preview` vẫn ẩn trường liên hệ có cấu trúc. Chrome hiển thị khối trạng thái trên desktop và ở viewport responsive 289 px.
- Flyway nâng schema Worker 01 từ V12 lên V13. Một MySQL tạm với schema trắng đã chạy đủ 12 migration dev, kiểm tra 15 hồ sơ seed mặc định `PRIVATE` và xác nhận CHECK chặn giá trị ngoài enum.
- Điểm 60% và ba kỹ năng được kiểm tra chính xác tại biên trong unit test. Với bộ trọng số hiện tại, fixture HTTP đủ điều kiện dùng 70%.
