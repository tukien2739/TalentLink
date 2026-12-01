# T4E793E · Rà soát bảo mật Sprint 2

Dùng dữ liệu giả trong môi trường QA. Các ca dưới đây chạy qua Spring MVC, bộ lọc Spring Security và mẫu Thymeleaf đang dùng.

| Điểm kiểm tra | Điều kiện đạt | Minh chứng MockMvc |
|---|---|---|
| Quyền theo đối tượng | Tải minh chứng dùng danh tính phiên và mã chứng chỉ. Đối tượng ngoài quyền trả 404. | `evidenceOfAnotherStudentIsNotReturned` kiểm tra mã ngoài quyền và xác nhận controller truyền đúng chủ phiên vào truy vấn. |
| CSRF | Form thay đổi trạng thái thiếu CSRF trả 403 trước khi chạm kho dữ liệu. | `missingCsrfCannotRemoveCertificate` và các ca tham số trong `Sprint2AuthorizationMvcTest`. |
| Tệp tải lên | Tệp không đạt kiểm tra loại, kích thước và chữ ký bị từ chối trước khi lưu. | `bytesThatAreNotPngAreRejectedBeforeStorage` gửi fixture văn bản mang tên PNG và kiểm tra lỗi ngay tại trường. |
| Thông tin liên hệ | Chi tiết công khai chỉ dùng projection đã loại trường email và điện thoại của ứng viên. | `publicCandidatePageDoesNotRenderStructuredContactFields`. |
| Mã hóa HTML | Nội dung tự nhập hiển thị như văn bản qua `th:text`. | `candidateDescriptionRendersMarkupAsText` kiểm tra ký tự đánh dấu được mã hóa trong HTML kết xuất. |

Kiểm thử nằm trong [Sprint2SecurityMvcTest](../src/test/java/com/example/talentlink/controller/Sprint2SecurityMvcTest.java). MockMvc ở đây kiểm chứng phân quyền HTTP và việc truyền đúng danh tính xuống repository; truy vấn SQL được kiểm tra riêng trong môi trường MySQL QA. Kiểm tra tệp xác nhận các quy tắc định dạng đã triển khai. Kiểm tra thông tin liên hệ áp dụng cho các trường có cấu trúc. Dữ liệu sinh viên chủ động nhập vào đoạn giới thiệu được hiển thị như văn bản trong giao diện web.
