# API tìm ứng viên cho đối tác

Tài liệu Swagger ở `/api-docs/index.html`. Gọi GET `/api/candidates` với
header `X-API-Key`. API và trang tìm kiếm dùng cùng bộ lọc, thứ tự và kích
thước trang. Kết quả chỉ chứa hồ sơ công khai và không có email hay điện thoại.

Người vận hành cấp riêng cho mỗi đối tác một khóa ngẫu nhiên tối thiểu 32 byte
được mã hóa base64url không padding. Lưu SHA-256 dạng hex của chuỗi khóa trong
biến môi trường `TALENTLINK_CANDIDATE_API_KEYS`, theo dạng
`email-đối-tác=sha256-hex`. Phân tách nhiều mục bằng dấu phẩy. Bỏ mục khỏi biến
môi trường và khởi động lại để thu hồi. Tài khoản bị khóa mất quyền ngay.
Khi biến trống, mọi API key đều bị từ chối. Giao khóa cho đối tác qua kênh bảo
mật, dùng HTTPS ngoài localhost và loại header khỏi log của proxy.
