# TalentLink — Quy tắc dành cho AI Coding Agent

Áp dụng cho mọi AI Coding Agent làm việc trên TalentLink. Tuân thủ phạm vi, điểm dừng và chỉ định cụ thể của người quản lý. Khi yêu cầu nghiệp vụ, tài liệu hoặc chính sách GitHub mâu thuẫn, xác minh nguồn và báo cáo phần bị chặn trước khi thực hiện thao tác liên quan.

## 1. Kiến trúc dự án

- Trước khi sửa mã, đọc [kiến trúc](docs/architecture/ARCHITECTURE.md) và áp dụng toàn bộ tiêu chuẩn liên quan trong [docs/architecture](docs/architecture/), gồm [mã và UI](docs/architecture/CODING_STANDARDS.md), [bảo mật](docs/architecture/SECURITY_STANDARDS.md), [MySQL/Flyway](docs/architecture/DATABASE_STANDARDS.md), [phát triển song song](docs/architecture/PARALLEL_DEVELOPMENT.md) và [kiểm thử](docs/architecture/TESTING_STANDARDS.md). Dùng [audit](docs/architecture/ARCHITECTURE_AUDIT.md) và [backlog](docs/architecture/TECHNICAL_DEBT.md) làm ngữ cảnh khi chạm vùng liên quan.
- Giữ modular monolith, JDK 17, Spring Boot MVC, Thymeleaf, Bootstrap WebJars, Bean Validation, JdbcClient, MySQL và Flyway. Thay đổi kiến trúc, framework, database hoặc dependency cần phạm vi được phê duyệt. Giữ phiên bản Spring do Boot parent quản lý, trừ phụ thuộc có yêu cầu phiên bản riêng đã được chốt.
- Tìm route, service, repository, validator, layout, fragment và flash message hiện có. Tái sử dụng khi cùng ngữ nghĩa. Tránh sao chép quy tắc nghiệp vụ hoặc tách lớp khi chưa có trách nhiệm độc lập hay nhu cầu tái sử dụng. Giữ hợp đồng hiện tại ngoài phạm vi task.
- Gắn lỗi validation vào trường tương ứng và giữ dữ liệu nhập an toàn. Giữ các thao tác ghi liên quan trong cùng transaction. Dùng constraint database cho trùng lặp đồng thời và tránh truy vấn theo từng bản ghi.

- Worker không được tự sửa AGENTS.md, Quality Gate hoặc tiêu chuẩn kiến trúc để hợp thức hóa giải pháp của mình. Thay đổi các quy chuẩn này cần nhiệm vụ quản trị riêng và phê duyệt của người quản lý.

## 2. Cách ly Worker

- Mỗi Worker dùng worktree, nhánh, schema MySQL, cổng HTTP và storage riêng, gồm `CERTIFICATE_UPLOAD_DIR` và thư mục OTP nếu bật. Một task dùng một phiên agent, một feature branch và một worktree được chỉ định. Không dùng một feature branch cho nhiều task.
- Trước khi làm việc, chạy `git rev-parse --show-toplevel`, xác minh có `pom.xml`, xem `git worktree list --porcelain`, `git status --short --branch` và staged diff. Bảo toàn thay đổi ngoài phạm vi. Chỉ ghi trong worktree và database được giao.
- Trước khi chạy ứng dụng hoặc test ghi, xác minh JDK, build, profile, process, schema, port và đường dẫn lưu tệp. Dùng `DB_URL`, `DB_USERNAME` và `DB_PASSWORD` cho cấu hình local. Kiểm tra đích kết nối mà không in bí mật.

## 3. An toàn Git

- `main`, `integration/sprint-1` và `integration/sprint-2` là nhánh được bảo vệ bởi [Ruleset 28370307](https://github.com/tukien2739/TalentLink/rules/28370307). Tích hợp qua PR. Giữ nguyên chính sách branch protection riêng của `main`, gồm yêu cầu 1 approval.
- Cấm push trực tiếp lên nhánh bảo vệ, force push và dùng quyền ADMIN để bypass. Không tự ý merge, rebase, reset, xóa nhánh, chỉnh Ruleset hoặc Branch Protection. Không đổi Git config toàn cục. Nếu ref protected lệch SHA dự kiến, ghi nhận bằng chứng và báo người quản lý.
- Chỉ push feature branch của task với refspec đủ nguồn và đích. Trước mỗi lần push, xác minh repository, URL remote, worktree, branch, upstream, SHA local, SHA đích remote và phạm vi diff. Nếu upstream sai, đích đã tiến ngoài dự kiến hoặc SHA không khớp, dừng lần push để đối chiếu. Không dùng lệnh push chỉ dựa trên upstream hoặc `push.default`.
- Mẫu lệnh sau khi xác minh, với `task_branch` mang tên feature branch đúng task.

  ```sh
  git push -u origin "refs/heads/${task_branch}:refs/heads/${task_branch}"
  ```

- Ưu tiên Git CLI và credential helper của GitHub CLI cho riêng lệnh khi cần. Chỉ dùng IntelliJ Push khi xác minh được refspec nguồn và đích trước khi gửi. Sau push, dùng `git ls-remote` hoặc GitHub API xác minh SHA remote trùng SHA đã kiểm tra.
- Nếu push hoặc tạo PR timeout, đọc lại remote và PR trước khi thử lại. Khi Git metadata, quyền mạng hoặc localhost bị chặn, dùng đường thực thi đã được phép hoặc báo blocker.

## 4. Quy trình thực hiện task

1. Đọc yêu cầu và xác định mã task nếu có, deliverables, acceptance criteria, phạm vi, phụ thuộc và điểm dừng.
2. Xác minh môi trường Worker. Fetch đúng nhánh nền đã được giao và đối chiếu SHA với GitHub. Chốt base nộp bài, các PR phụ thuộc và quyền sửa vùng dùng chung.
3. Tạo hoặc dùng lại đúng nhánh `feature/<task-id-viết-thường>-<tên-ngắn>` từ baseline đã xác minh. Giữ lịch sử và công việc đang có.
4. Phân tích luồng hiện tại, triển khai thay đổi tối thiểu, chạy test, sửa lỗi trong phạm vi và chạy lại ca lỗi cùng regression chịu ảnh hưởng.
5. Đối chiếu Quality Gate. Review worktree, staged diff và diff so với base. Chạy `git diff --check` và `git diff --cached --check`. Chỉ stage tệp thuộc task.
6. Với task có mã, dùng một trong các dạng commit `feat: <TASK-ID> ...`, `fix: <TASK-ID> ...` hoặc `docs: <TASK-ID> ...`. Sau khi commit, push feature branch theo mục 3, tạo PR bằng `gh pr create`, xác minh bằng `gh pr view` hoặc GitHub API và trả link minh chứng thực tế.

Nhiệm vụ quản trị ngoài Worklane dùng tên nhánh, commit và tiêu đề PR theo chỉ định của người quản lý. Không tự tạo mã Worklane.

Tự thực hiện các bước thông thường đã được giao quyền. Dừng khi chạm điểm dừng của task, thiếu quyền, cần thao tác phá hủy hoặc có blocker thực sự. Các yêu cầu audit, draft hoặc dừng trước commit chỉ thực hiện đến giới hạn được giao.

## 5. Tiêu chuẩn Pull Request

- PR tích hợp nội bộ Sprint 2 mặc định nhắm `integration/sprint-2`. Yêu cầu nộp bài chính thức vẫn theo chỉ dẫn của giảng viên. Dùng base khác khi người quản lý chỉ định. Xác minh SHA base và head thực tế trên GitHub, quan hệ commit và phạm vi diff trước khi tạo.
- Tìm PR theo head và mã task nếu có trước khi tạo. Dùng lại PR đúng task, đúng head và đúng base nếu có. Báo bất thường khi có PR sai base hoặc diff lẫn task. Bảo toàn PR minh chứng cũ.
- Tiêu đề có tên thay đổi và mã task nếu có. Dùng [mẫu PR](.github/pull_request_template.md) để ghi acceptance criteria, giải pháp, kết quả kiểm thử, minh chứng, Quality Gate, giới hạn, phụ thuộc và vùng có thể xung đột.
- Sau khi tạo, xác minh URL, số PR, trạng thái, base, head và SHA. Báo mergeability nếu có bằng chứng từ API. Khi tạo PR bị chặn hoặc không có diff, báo trạng thái thực tế. Việc merge và nghiệm thu do người quản lý quyết định.

## 6. Kiểm thử và Quality Gate

- Áp dụng đầy đủ 12 tiêu chí trong [TESTING_STANDARDS.md](docs/architecture/TESTING_STANDARDS.md). Ghi kết quả, số ca đạt/lỗi/bỏ qua và bằng chứng theo SHA đã kiểm. Đánh dấu riêng hạng mục không áp dụng hoặc chưa xác minh.
- Dùng JDK 17 và Maven Wrapper của repo. Xác nhận bằng `./mvnw --version`. Với task thay đổi mã nguồn, mặc định chạy `./mvnw clean verify`. Pha verify bao gồm package theo tiêu chuẩn kiểm thử. Nếu có ngoại lệ, ghi rõ lý do và phạm vi kiểm thử chưa thực hiện. Viết test cho chức năng mới và lỗi đã sửa, chạy regression trước commit.
- Phân biệt unit test, MVC có mock, integration với MySQL/HTTP và kiểm thử trình duyệt. Thử thực tế input hợp lệ/sai, phân quyền, ownership và CSRF theo phạm vi. Kiểm tra rollback hoặc đồng thời khi tác động. Với UI, xác minh desktop và mobile. Với sơ đồ tài liệu, render nếu có công cụ và đối chiếu schema.
- Mọi task đổi schema phải được phân bổ phiên bản Flyway qua điều phối tập trung trước khi tạo migration. Khi nhiều Worker cùng thay đổi database, Worker không tự chọn phiên bản. Đặt migration mới tại `src/main/resources/db/migration`, giữ checksum migration đã áp dụng. Đặt seed giả tại `src/main/resources/db/dev`, kiểm tra chế độ dev và giữ `ddl-auto=validate`. Thử schema trống và nâng cấp từ mốc trước trên MySQL dùng riêng.
- Với runtime, chạy bản build hiện tại trên localhost và profile thích hợp. Đọc startup log và HTTP. Khi kiểm tra lỗi, tìm nguyên nhân, sửa nhỏ nhất và chạy lại. Dùng đường mạng được cấp phép để tải artifact thiếu. Xác minh process khi cổng có bản dựng cũ và dùng DB thử riêng khi cần khởi tạo lại. Lưu minh chứng theo yêu cầu task, đã loại bỏ dữ liệu nhạy cảm.

## 7. Phát triển song song

- Xác định dependency và phần dùng chung trước khi sửa. Kiểm tra PR đang mở, đặc biệt với controller, template, layout, CSS, SecurityConfig, cấu hình, migration và hợp đồng liên module. Ghi tệp chồng lấn, SHA phụ thuộc và tác động trong PR.
- Nếu phụ thuộc vào PR chưa nhập, ghi base và SHA của phụ thuộc. Chỉ dùng nhánh phụ thuộc làm nền khi đã được chỉ định. Không merge PR khác để tự gỡ blocker.
- Nếu phát hiện xung đột với Worker khác, ghi tệp và phần chồng lấn, báo người quản lý quyết định thứ tự và người xử lý. Giữ phạm vi đã giao. Không tự đồng bộ baseline giữa task đang thực hiện. Chỉ cập nhật baseline Worker sau khi được chỉ định ở điểm dừng an toàn trước task tiếp theo. Chạy lại regression trên SHA tích hợp theo tiêu chuẩn phát triển song song.

## 8. Bảo mật

- Tuân thủ [Security Standards](docs/architecture/SECURITY_STANDARDS.md). Giữ CSRF cho form ghi. Lấy identity từ principal và kiểm tra role cùng ownership ở backend, kể cả trong truy vấn ghi khi áp dụng. Dùng route và role mapping hiện có.
- Giữ secrets, token, mật khẩu, OTP, thông tin cá nhân, cấu hình local và database dùng thử khỏi commit, log và minh chứng. Không in hoặc trích xuất thông tin xác thực. Không trả mật khẩu, OTP hoặc stack trace trong giao diện lỗi.
- Chỉ cài đặt hoặc nâng cấp dependency trong phạm vi đã được phê duyệt. Xác minh phiên bản thực tế trong artifact khi task liên quan đến phụ thuộc hoặc bảo mật.

## 9. Definition of Done

Worker không tự miễn trừ acceptance criteria. Giải pháp thay thế chỉ đủ điều kiện ghi PASS sau khi người có thẩm quyền chấp nhận và có bằng chứng đạt tiêu chí. Ghi trạng thái cho từng tiêu chí.

- **PASS** — Có bằng chứng đáp ứng tiêu chí.
- **FAIL** — Kiểm tra xác nhận tiêu chí chưa đạt.
- **NOT APPLICABLE** — Tiêu chí nằm ngoài phạm vi áp dụng, có lý do được ghi rõ.
- **NOT VERIFIED** — Chưa có đủ bằng chứng để kết luận.
- **CONDITIONAL** — Còn điều kiện phải đáp ứng hoặc giải pháp thay thế đang chờ phê duyệt. Ghi rõ điều kiện còn mở.

- **DEVELOPMENT COMPLETE** khi các acceptance criteria áp dụng đều PASS, các test bắt buộc đạt, Quality Gate đã được đối chiếu và giới hạn được ghi rõ, commit đã xác minh trên remote và PR thực tế có URL. Nếu thiếu điều kiện bắt buộc, nêu rõ phần đã xong và blocker thay vì báo hoàn thành.
- **PR OPEN** là trạng thái PR xác minh trên GitHub. Báo riêng với trạng thái phát triển vì PR có thể mở khi test hoặc review còn thiếu.
- **MERGED** khi GitHub xác nhận PR đã được merge vào base đúng.
- **ACCEPTED** khi người có thẩm quyền xác nhận nghiệm thu. Với task chỉ audit hoặc draft, báo deliverable và điểm dừng đã đạt theo phạm vi được giao.

## 10. Báo cáo

Báo cáo cuối bằng tiếng Việt. Ghi mã task nếu có, kết quả từng acceptance criterion, thay đổi chính, test thực tế và môi trường, kết quả Quality Gate, branch, commit SHA đầy đủ, push status, URL và trạng thái PR, rủi ro xung đột, giới hạn, blocker và trạng thái theo mục 9. Chỉ công bố kết quả có bằng chứng. Sau điểm dừng của task, chờ chỉ định tiếp theo.
