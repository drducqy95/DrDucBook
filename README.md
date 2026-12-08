---
title: Legado Bilingual Story Dataset Studio
emoji: 📚
colorFrom: indigo
colorTo: blue
sdk: docker
app_port: 7860
pinned: false
---

# DrDucBook – Hướng dẫn sử dụng

## 1. Giới thiệu

DrDucBook là ứng dụng đọc và quản lý nội dung theo mô hình **local-first**. Ứng dụng tương thích với nguồn Legado, plugin VBook, sách điện tử, truyện tranh, audiobook, nội dung video, RSS, công cụ biên soạn và các tính năng AI tùy chọn.

Ứng dụng không cung cấp hoặc lưu trữ sẵn nguồn sách. Người dùng tự thêm nguồn, tài khoản và nội dung; cần bảo đảm các nguồn đó được sử dụng hợp pháp.

## 2. Bố cục chính

| Khu vực | Mục đích |
| --- | --- |
| **Trang chủ** | Module trang chủ, thao tác nhanh và nội dung được cấu hình. |
| **Tủ sách** | Sách đã thêm, nhóm sách, tiến độ đọc, cập nhật chương và quản lý hàng loạt. |
| **Khám phá** | Tìm kiếm sách, duyệt nguồn và các mục khám phá của nguồn. |
| **Không gian làm việc** | Trình duyệt, RSS, trò chuyện AI, Agent và công cụ viết/biên tập. |
| **Cá nhân** | Cài đặt, tài khoản, sao lưu–khôi phục, giao diện và thông tin ứng dụng. |

Tên mục có thể hiển thị bằng tiếng Việt hoặc tiếng Anh tùy ngôn ngữ hệ thống.

## 3. Thiết lập lần đầu

### 3.1. Quyền ứng dụng

Khi được hỏi, cấp các quyền cần thiết:

- **Thông báo**: nhận thông báo cập nhật chương, tải media và tác vụ nền.
- **Chạy nền/không hạn chế pin**: cần cho cập nhật tủ sách, tải nội dung và sao lưu theo lịch.
- **Tệp và thư mục**: chỉ cấp khi nhập sách cục bộ, chọn thư mục sao lưu hoặc dùng thư viện ngoài.

Nếu quyền lưu trữ kiểu cũ không hoạt động, hãy dùng nút **Chọn thư mục** của bộ chọn thư mục hệ thống (SAF). Không nên cấp quyền cho toàn bộ bộ nhớ nếu chỉ cần một thư mục riêng.

### 3.2. Cài đặt nên làm ngay

Vào **Cá nhân → Cài đặt** và kiểm tra:

1. **Đọc**: kiểu chuyển trang, cỡ chữ, lề, nền, thanh tiến độ và thao tác chạm.
2. **Giao diện/Chủ đề**: chủ đề sáng/tối, màu chủ đạo, ảnh nền và biểu tượng điều hướng.
3. **Tải xuống và bộ nhớ đệm**: số luồng tải, chỉ tải khi Wi‑Fi, giới hạn bộ nhớ đệm và tự xóa dữ liệu cũ.
4. **Khác**: tự làm mới, dịch vụ web, tự động cập nhật tủ sách, thông báo và quyền chạy nền.

## 4. Nguồn sách

### 4.1. Nhập nguồn

Có thể nhập nguồn bằng tệp JSON, liên kết chia sẻ hoặc tệp/plugin VBook:

1. Mở **Nguồn sách** trong khu vực Khám phá hoặc Cài đặt.
2. Chọn **Nhập** và chọn tệp/URL.
3. Kiểm tra tên nguồn, địa chỉ nguồn, nhóm nguồn và trạng thái bật/tắt.
4. Nếu nguồn yêu cầu đăng nhập, mở trang chủ nguồn bằng trình duyệt tích hợp và hoàn tất đăng nhập.

Không sửa địa chỉ nguồn nếu chưa hiểu cấu trúc của nguồn. Một nguồn hợp lệ cần có địa chỉ công khai và các quy tắc tương ứng cho tìm kiếm, chi tiết sách, mục lục và nội dung.

### 4.2. Kiểm tra nguồn

Trong **Cài đặt → Khác → Kiểm tra nguồn**, chọn phạm vi:

- **Tìm kiếm**: kiểm tra tìm sách.
- **Khám phá**: kiểm tra các mục đề xuất/danh mục.
- **Thông tin sách**: kiểm tra trang chi tiết.
- **Mục lục**: kiểm tra danh sách chương.
- **Nội dung**: kiểm tra tải và phân tích chương.
- **Media**: dùng cho nguồn audio/video nếu được hỗ trợ.

Nếu chỉ lỗi một giai đoạn, sửa đúng quy tắc của giai đoạn đó thay vì thay toàn bộ nguồn. Kiểm tra lại sau khi lưu.

### 4.3. Tìm và thêm sách

1. Vào **Khám phá** hoặc nhấn biểu tượng tìm kiếm.
2. Chọn phạm vi tìm kiếm: nguồn đang bật, một nguồn cụ thể hoặc tủ sách.
3. Nhập tên sách/tác giả và chờ kết quả.
4. Mở sách, kiểm tra tác giả, nguồn và mục lục.
5. Chọn **Thêm vào tủ sách**.

Nếu trùng tên và tác giả, ứng dụng sẽ cho chọn thay thế bản cũ hoặc thêm bản khác. Nên giữ lại dữ liệu đọc khi thay thế.

## 5. Tủ sách và quản lý sách

- Chạm vào sách để tiếp tục đọc.
- Nhấn giữ hoặc chọn **Quản lý tủ sách** để đổi nhóm, xóa, đánh dấu, cập nhật hoặc thao tác nhiều sách.
- Có thể sắp xếp theo lần đọc, thời gian cập nhật, tên sách, tác giả hoặc thứ tự thủ công.
- Tạo nhóm riêng để phân loại sách; nhóm riêng tư sẽ không hiển thị trong các chế độ công khai.
- Dùng **Làm mới** để lấy mục lục/chương mới từ nguồn.
- Bật **Tự động cập nhật tủ sách** trong phần Khác nếu muốn ứng dụng kiểm tra theo lịch. Có thể bật tự tải chương mới và thông báo.

### Nhập sách cục bộ

Vào **Cá nhân → Nhập sách cục bộ**, chọn EPUB/TXT hoặc tệp được hỗ trợ. Sách cục bộ không phụ thuộc nguồn mạng; tệp nên được giữ nguyên vị trí hoặc sao lưu bằng chế độ đầy đủ để tránh mất nội dung.

## 6. Đọc sách

Trong màn hình đọc, chạm giữa trang để mở thanh công cụ. Các nhóm chức năng chính:

- **Mục lục/chuyển chương**: chọn chương, chương trước hoặc chương sau.
- **Giao diện đọc**: cỡ chữ, kiểu chữ, dòng, lề, nền, màu chữ, thanh trạng thái và hiệu ứng chuyển trang.
- **Tương tác**: cấu hình hành động chạm, vuốt, phím trang và khóa điều khiển.
- **Đánh dấu**: thêm bookmark, bôi chọn, ghi chú và đánh dấu nổi bật.
- **Tìm trong sách**: tìm từ khóa trong chương đã có nội dung.
- **Xử lý nội dung**: áp dụng quy tắc thay thế, làm sạch hoặc định dạng văn bản.
- **Tóm tắt/AI**: chạy tóm tắt chương nếu đã cấu hình AI.
- **Dịch**: dịch chương hoặc đoạn đang chọn nếu đã cấu hình dịch.
- **Đọc thành tiếng**: dùng TTS hệ thống, HTTP TTS hoặc model TTS cục bộ.
- **Tải ngoại tuyến**: lưu chương vào bộ nhớ đệm để đọc khi không có mạng.

### Nội dung đệm

Nội dung chương tải về được quản lý tại **Cá nhân → Tải xuống và bộ nhớ đệm → Quản lý bộ nhớ đệm sách**. Xóa bộ nhớ đệm sẽ giải phóng dung lượng nhưng có thể buộc ứng dụng tải lại chương.

## 7. Truyện tranh, audio và video

### Truyện tranh

Mở sách truyện tranh để dùng giao diện manga/webtoon. Có thể chọn chế độ cuộn, tự đọc, bộ lọc màu và cấu hình chân trang. Hình ảnh đã tải được lưu trong bộ nhớ đệm manga.

### Audio/audiobook

Vào **Không gian làm việc → Media** hoặc mở một chương audio. Chọn tập, biến thể âm thanh, phụ đề/track nếu nguồn cung cấp. Có thể nhập audiobook cục bộ nếu có tệp chương tương ứng.

### Video

1. Mở sách video và chọn **Phát tập**.
2. Chọn biến thể chất lượng nếu nguồn cung cấp nhiều URL.
3. Dùng điều khiển phát/dừng, tua, tốc độ, phụ đề và track âm thanh.
4. Chọn **Tải ngoại tuyến** nếu biến thể cho phép tải.

Ứng dụng không tự nối các trang nội dung kế tiếp khi xử lý nguồn media. Nếu nguồn phản hồi quá lâu, hãy thử lại, đổi biến thể hoặc kiểm tra nguồn bằng phạm vi **Media**. Nguồn vẫn phải trả về URL media hợp lệ và có thể truy cập từ thiết bị.

### Quản lý tải media

Mở **Media → Tải xuống** để xem hàng đợi, tiến độ, lỗi và các tệp đã hoàn tất. Không xóa thủ công thư mục media_downloads khi còn tác vụ đang chạy.

## 8. RSS và trình duyệt

- **RSS**: thêm RSS source, lọc theo nhóm, tìm bài, mở bài và đánh dấu yêu thích.
- **Trình duyệt tích hợp**: mở trang nguồn, đăng nhập, xử lý cookie và truy cập các trang cần JavaScript.
- Nếu đăng nhập nguồn thành công nhưng nguồn vẫn báo chưa đăng nhập, mở lại trang chủ nguồn và dùng nút kiểm tra truy cập sau khi đăng nhập.

## 9. Dịch và bộ nhớ dịch

### Cấu hình dịch

Vào **Cá nhân → Cài đặt AI → Dịch** hoặc **Cài đặt → Dịch**:

1. Chọn ngôn ngữ đích.
2. Chọn cơ chế dịch: NMT cục bộ, ML Kit hoặc AI provider.
3. Với NMT/ML Kit, tải model tương ứng trong **Quản lý model ML Kit/NMT** khi màn hình yêu cầu.
4. Với AI, chọn provider, model và prompt dịch.
5. Thử một đoạn ngắn trước khi dịch cả chương.

Đối với AI provider, model phải tương thích với giao thức của provider. Không dùng endpoint chat-completions cho model chỉ hỗ trợ Responses/CLI/IDE, và ngược lại.

### Bộ nhớ dịch truyện

Bộ nhớ dịch lưu các cặp câu, thuật ngữ, thực thể, quan hệ nhân vật, world-building và timeline theo phạm vi sách. Khi dịch lại, các mục phù hợp được đưa vào ngữ cảnh để giữ tính nhất quán.

- Chỉ ghi nhận bộ nhớ khi bản dịch hợp lệ được hoàn tất.
- Có thể xem/chỉnh sửa bản dịch trong **Lịch sử phiên bản dịch**.
- Dùng **Bộ nhớ truyện/Wiki** để tìm kiếm theo sách, loại dữ liệu hoặc từ khóa.
- Chạm một bản ghi để xem chi tiết và mở lại sách/chương liên quan.
- Không xóa bộ nhớ nếu chưa xuất hoặc sao lưu dữ liệu.

### Lỗi thiếu bộ nhớ khi dịch NMT

Đóng các tác vụ dịch khác, giảm số đoạn/độ dài mỗi lần dịch, giải phóng RAM và bảo đảm model đúng ABI thiết bị. Nếu vẫn lỗi, dùng model nhỏ hơn hoặc chuyển sang dịch theo chương ngắn hơn.

## 10. AI Router, Chat và Agent

### Thêm provider

Vào **Cá nhân → Cài đặt AI → Provider/AI Router → Thêm provider**:

- Đặt tên provider.
- Chọn giao thức được provider hỗ trợ.
- Nhập Base URL đúng tài liệu provider.
- Chọn loại xác thực và nhập API key/token.
- Lưu provider, thêm model ID/model name, giới hạn context/output và temperature.
- Dùng **Kiểm tra API key & lấy model** trước khi đặt làm model mặc định.

Không dán API key vào cuộc trò chuyện hoặc tệp công khai. Nếu báo HTTP 400, kiểm tra đồng thời giao thức, endpoint và model ID; đây thường là lỗi không tương thích định dạng request.

### Codex và Antigravity OAuth

1. Mở **AI Router → OAuth/Accounts**.
2. Chọn Codex hoặc Antigravity và bắt đầu đăng nhập.
3. Hoàn tất OAuth trong trình duyệt hệ thống.
4. Quay lại ứng dụng, làm mới danh sách tài khoản và chọn tài khoản/model.
5. Gửi một câu ngắn để kiểm tra.

Nếu trình duyệt báo đăng nhập thành công nhưng ứng dụng chưa nạp tài khoản, quay lại màn hình OAuth, làm mới tài khoản và kiểm tra quyền mạng. Nếu tài khoản đã nạp nhưng gửi thất bại, kiểm tra model/route được gán cho tài khoản; không dùng route OpenAI thông thường cho endpoint CLI/IDE đặc thù.

### Chat và Agent

- **AI Chat**: trò chuyện, xem trạng thái suy luận và nội dung trả lời.
- **Tóm tắt chương**: dùng model đã chọn để tạo tóm tắt.
- **Prompt editor**: tạo prompt theo tác vụ.
- **Chat bubble**: bật trong cấu hình AI để gọi nhanh từ màn hình khác.
- **Agent Dashboard**: xem lần chạy, trace, đề xuất và audit.
- **Custom tools**: thêm công cụ có manifest, domain được phép và quyền tương ứng.

Các thao tác Agent có thể yêu cầu phê duyệt. Chỉ bật quyền ghi, cài plugin hoặc thay đổi dữ liệu khi hiểu rõ tác động.

## 11. Viết và biên tập ebook

Trong **Không gian làm việc**:

- **Writing**: tạo dự án, tiền kỳ, dàn ý, nhân vật và nội dung.
- **Ebook Editor**: quản lý chương/block, chỉnh sửa và xem trước.
- **Ebook Preview**: kiểm tra bố cục trước khi xuất.

Lưu dự án thường xuyên và dùng sao lưu đầy đủ nếu dự án có ảnh, tệp phụ trợ hoặc dữ liệu authoring.

## 12. Tài khoản, Premium và quản trị

Mở **Cá nhân → Tài khoản** để đăng ký/đăng nhập, đăng nhập Google/OAuth, xem vai trò Free/Premium/Admin, hạn mức sử dụng, thời hạn Premium và đổi mật khẩu.

Tài khoản có quyền Admin còn có thể quản lý vai trò của tài khoản khác. Khi gán quyền, chọn đúng vai trò và loại thời hạn, sau đó **Lưu quyền**. Nếu báo lỗi migration quyền có thời hạn, cập nhật lại phiên đăng nhập và thử lưu với vai trò + thời hạn hoàn chỉnh; không bỏ trống ngày hết hạn cho quyền có thời hạn.

## 13. Sao lưu và khôi phục

### 13.1. Phạm vi dữ liệu

| Đích sao lưu | Phạm vi |
| --- | --- |
| **Supabase/đám mây tài khoản** | Metadata logic: tủ sách, nguồn, lịch sử/thiết lập cá nhân và quy tắc liên quan; không gồm nội dung tải, cache hay media nhị phân. |
| **Google Drive** | Full: metadata, thiết lập, chương, nội dung đệm, EPUB, media đã tải và tài sản app-managed. |
| **SAF** | Full: giống Google Drive; dùng thư mục do người dùng cấp quyền. |
| **WebDAV** | Full: giống Google Drive. |
| **Cục bộ** | Full: dữ liệu app-managed, tủ sách, nguồn, chương, nội dung đã tải và thiết lập cá nhân. Không tự quét tệp ngoài phạm vi dữ liệu của ứng dụng. |

### 13.2. Sao lưu cục bộ

1. Vào **Cá nhân → Sao lưu và khôi phục**.
2. Chọn **Sao lưu cục bộ**.
3. Nếu chưa có thư mục, chọn **Chọn thư mục** trong bộ chọn hệ thống.
4. Cấp quyền đọc/ghi cho thư mục.
5. Chờ thông báo sao lưu thành công; không đóng ứng dụng khi đang tạo file ZIP.

Nếu đổi thiết bị, sao chép file ZIP sang thiết bị mới và giữ nguyên tên file.

### 13.3. Khôi phục cục bộ

1. Mở **Sao lưu và khôi phục → Khôi phục từ tệp**.
2. Chọn file ZIP.
3. Đọc cảnh báo và xác nhận.
4. Chờ hoàn tất rồi khởi động lại ứng dụng nếu giao diện hoặc nguồn chưa cập nhật.

Khôi phục là thao tác nhập dữ liệu vào ứng dụng hiện tại. Nên sao lưu trạng thái hiện tại trước khi khôi phục bản cũ.

### 13.4. Google Drive, SAF, WebDAV và Supabase

- Đặt mật khẩu sao lưu tối thiểu 8 ký tự và ghi nhớ mật khẩu này.
- Google Drive: hoàn tất OAuth và cấp quyền Drive trước khi tải lên/khôi phục.
- SAF: chọn một thư mục riêng, giữ quyền truy cập lâu dài và không đổi tên thư mục sau khi lập lịch.
- WebDAV: kiểm tra URL, tài khoản, mật khẩu và thư mục trước khi bật lịch.
- Supabase: đăng nhập đúng tài khoản; khôi phục bản mới nhất có thể yêu cầu xác nhận vì sẽ cập nhật dữ liệu logic hiện tại.

## 14. Cài đặt phòng thí nghiệm

Vào **Cài đặt → Lab/Phòng thí nghiệm** để bật các tính năng thử nghiệm như Agent, plugin, media download hoặc giao diện đặc biệt. Một số thay đổi yêu cầu khởi động lại ứng dụng. Chỉ bật những tính năng cần thiết; khi gặp lỗi, tắt từng cờ thử nghiệm để khoanh vùng.

## 15. Xử lý sự cố nhanh

| Hiện tượng | Cách xử lý |
| --- | --- |
| Không tìm thấy sách | Kiểm tra nguồn đang bật, phạm vi tìm kiếm và quy tắc tìm kiếm. |
| Có sách nhưng không có mục lục | Chạy kiểm tra nguồn ở phạm vi Mục lục; kiểm tra URL chi tiết và quy tắc TOC. |
| Chương trống/lỗi tải | Kiểm tra đăng nhập cookie, header, rule nội dung và mạng; thử lại sau khi mở trang nguồn. |
| Video treo | Thử lại hoặc đổi biến thể; kiểm tra nguồn ở phạm vi Media; tránh URL hết hạn. |
| AI báo HTTP 400 | Giao thức, Base URL hoặc model ID không khớp. Kiểm tra bằng nút lấy model. |
| Codex/Antigravity đã đăng nhập nhưng không dùng được | Làm mới tài khoản, chọn đúng route/model OAuth và thử câu ngắn; không dùng endpoint khác giao thức. |
| NMT thiếu bộ nhớ | Giảm kích thước batch/đoạn dịch, đóng tác vụ khác hoặc dùng model nhỏ hơn. |
| Sao lưu không chạy | Chọn lại thư mục bằng SAF, cấp quyền ghi, kiểm tra dung lượng và thử sao lưu cục bộ trước. |
| Khôi phục xong nhưng chưa thấy nội dung | Chờ đồng bộ DB, mở lại tủ sách hoặc khởi động lại ứng dụng; kiểm tra file ZIP có dữ liệu full. |
| Tải nền dừng | Cấp quyền thông báo, chạy nền/không hạn chế pin và kiểm tra hàng đợi Media/Tải xuống. |

Khi cần báo lỗi, vào **Cá nhân → Giới thiệu → Nhật ký ứng dụng**, ghi lại thao tác tái hiện, tên nguồn/provider, model, thời điểm và thông báo lỗi. Không gửi API key, mật khẩu, token OAuth hoặc cookie.

## 16. Khuyến nghị an toàn dữ liệu

- Sao lưu trước khi xóa hàng loạt, đổi nguồn hoặc khôi phục bản cũ.
- Dùng mật khẩu sao lưu riêng, không trùng mật khẩu tài khoản.
- Không chia sẻ file backup mã hóa cùng mật khẩu trong một kênh công khai.
- Không nhập nguồn hoặc plugin không rõ nguồn gốc.
- Xóa token/API key khi không còn sử dụng và không đưa thông tin xác thực vào prompt AI.
- Nội dung tải và cache có thể chiếm nhiều dung lượng; kiểm tra định kỳ tại **Tải xuống và bộ nhớ đệm**.
