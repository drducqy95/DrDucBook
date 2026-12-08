# Kế hoạch cải thiện dịch, định dạng văn bản, QT và NER

**Ngày rà soát:** 2026-10-17  
**Trạng thái:** Đã triển khai và kiểm thử các sửa lỗi cốt lõi; xác thực thực địa QT/NER còn cần benchmark trên LDPlayer và tập truyện gán nhãn.

## Phạm vi

1. Khắc phục chữ bị dính ở đầu/cuối các mảnh dịch của mọi provider.
2. Chuẩn hóa viết hoa và xuống dòng hội thoại mà không làm sai các thuật ngữ đặt trong dấu nháy.
3. Đối chiếu luồng QT, mapping bôi đen và dịch metadata với VBook.
4. Nâng chất lượng phân tích thực thể NER.

## Phát hiện đã xác nhận

### 1. Chữ bị dính giữa các mảnh dịch

- `domain/model/ContentChunker.kt` chia đoạn quá dài nhưng không giữ dấu phân cách nội bộ của văn bản gốc. `merge()` nối nội dung bằng chuỗi rỗng, nên ranh giới chunk có thể làm hai từ dính nhau.
- `TranslateChapterUseCase.kt` có các đường ghép kết quả Google và ML Kit bằng `joinToString("")`; ranh giới câu con cũng có thể mất khoảng trắng.
- `TranslationContentSanitizer.normalize()` chỉ chuẩn hóa khoảng trắng còn tồn tại, không thể khôi phục khoảng trắng đã mất. Hậu xử lý hiện tại vì thế không sửa được lỗi chung cho mọi provider.
- QuickTranslator đã có xử lý dấu phân cách riêng, nhưng chưa phải quy tắc dùng chung.

### 2. Viết hoa và hội thoại

- `VietnameseTranslationPostProcessor.capitalizeSentences()` xử lý đầu câu, dấu kết câu và đầu đoạn; không xử lý dấu phẩy.
- `indentNarrativeParagraphs()` chỉ định dạng những dòng đã tách sẵn; chưa phải bộ nhận diện và tách hội thoại.
- Chưa có bộ phân tích thống nhất để phân biệt lời thoại trực tiếp với thuật ngữ/tên riêng đặt trong dấu nháy.
- Viết hoa sau **mọi** dấu phẩy sẽ sai chính tả tiếng Việt. Mặc định chỉ viết hoa đầu câu/đoạn và sau ranh giới lời thoại được xác định chắc chắn; dấu phẩy chỉ tạo ranh giới câu khi bộ phân tích nhận diện được câu độc lập.

### 3. QT, VBook, mapping và metadata

- QT hiện có cache pack/project trie và log hiệu năng `QT-PERF`; đã có một số kiểm thử về khoảng trắng và tra cứu. Chưa có số đo P50/P95 trên LDPlayer cho thời gian tải lạnh, tra cứu ấm và tổng thời gian trả kết quả.
- Mã VBook tại `tools/Vbook/vBook_1.0.9-arm64-v8a/sources` là mã JADX giải dịch; thuật toán QT cốt lõi bị làm rối. Có thể đối chiếu luồng thao tác/cấu hình, không nên xem đây là đặc tả thuật toán hoặc sao chép suy đoán.
- QT đã có `translateMapped()`, `MappedDisplayText` và luồng chọn từ điển chính xác. Các chế độ dịch khác dựa nhiều hơn vào căn chỉnh đoạn và heuristic; cần mở rộng provenance nguồn-hiển-thị thay vì viết lại mapping QT.
- Metadata đã được dịch ở `TranslateDynamicBookUiUseCase.kt`, `TranslateDynamicUiTextUseCase.kt` và luồng sửa thông tin sách. Chính sách chưa đồng nhất; xử lý dòng trong `executeLines` có thể làm phẳng phần giới thiệu nhiều đoạn.

### 4. NER

- `AnalyzeDownloadedEntitiesUseCase.kt` tạo ứng viên chủ yếu bằng n-gram chữ Hán độ dài 2–6, mặc định cần lặp ít nhất hai lần. Cách này dễ sinh nhiều cụm chồng lấn và bỏ sót tên dài/hiếm.
- UIE tùy chọn hiện chủ yếu phân loại ứng viên đã có; thực thể UIE tìm được nhưng không nằm trong tập n-gram không được bổ sung thành ứng viên độc lập.
- Phân loại dự phòng dựa vào hậu tố/từ dừng; quan hệ dự phòng từ đồng xuất hiện cùng dòng có thể suy diễn nhầm.
- Bộ kiểm thử hiện có chưa thay thế được tập truyện gán nhãn để đo precision/recall theo loại thực thể.

## Thứ tự triển khai đề xuất

### P0 — Tạo ca tái hiện và mốc đo

- Bổ sung golden cases cho ranh giới chunk, đầu/cuối câu Google/ML Kit, tiếng Việt có dấu, chữ Latin/CJK, dấu câu và xuống dòng.
- Ghi lại provider, ngôn ngữ, nội dung nguồn, từng mảnh đầu ra và kết quả sau ghép để xác định chính xác ranh giới làm mất dấu cách.
- Đo QT trên cùng thiết bị: tải lạnh, truy vấn ấm, xử lý hậu kỳ và tổng thời gian; báo P50/P95 cùng bộ dữ liệu cố định.
- Chuẩn bị tập NER gán nhãn theo truyện, tách tập đánh giá theo sách để tránh rò rỉ dữ liệu.

**Hoàn tất khi:** mỗi lỗi có ca tái hiện ổn định và có baseline so sánh.

### P1 — Sửa ghép văn bản dùng chung cho mọi provider

- Giữ dấu phân cách gốc hoặc metadata ranh giới khi chia/ghép trong `ContentChunker`; không ghép chunk mặc định bằng chuỗi rỗng.
- Sửa các đường Google/ML Kit để chỉ ghép câu con bằng dấu phân cách phù hợp, tránh thêm khoảng trắng kép trước dấu câu.
- Đặt bộ chuẩn hóa tại ranh giới đã biết, không tự chèn dấu cách toàn cục giữa mọi chữ: tiếng Việt/Latin cần phân cách từ; CJK thường không cần.
- Kiểm tra nội dung đơn đoạn, nhiều đoạn, văn bản không có dấu cách, dấu câu, chunk cuối ngắn và đầu ra rỗng.

**Hoàn tất khi:** không còn dính chữ ở seam trong golden cases của tất cả provider, đồng thời không tạo khoảng trắng sai trong tiếng Trung/Nhật/Hàn và trước dấu câu.

### P2 — Chuẩn hóa chữ hoa và tách hội thoại

- Tạo bước hậu xử lý có thể chạy lặp an toàn: đầu câu, đầu đoạn và sau dấu kết câu; giữ nguyên tên riêng/viết hoa có chủ ý.
- Dùng parser theo cặp dấu nháy và ngữ cảnh để phân biệt lời thoại trực tiếp với thuật ngữ được trích dẫn. Không coi mọi cụm trong `"…"`, `“…”`, `「…」` là hội thoại.
- Chỉ tách lời thoại thành dòng riêng khi có tín hiệu đáng tin cậy như mẫu dẫn thoại, đổi người nói hoặc ranh giới câu thoại; giữ dấu nháy và dấu câu.
- Không viết hoa sau mọi dấu phẩy. Nếu cần xử lý trường hợp câu độc lập sau dấu phẩy, nhận diện theo ngữ cảnh và có ca kiểm thử riêng.

**Hoàn tất khi:** định dạng ổn định qua nhiều lần hậu xử lý, giữ nguyên thuật ngữ trong ngoặc kép và không làm thay đổi nghĩa/nhịp đoạn văn.

### P3 — QT, mapping bôi đen và metadata

- Đọc luồng cài đặt/từ điển và cách gọi dịch trong VBook như dữ liệu tham khảo về trải nghiệm; không suy diễn thuật toán QT từ mã đã giải dịch và làm rối.
- Tối ưu QT theo số đo P0; giữ cache trie hiện có và đo riêng nạp dữ liệu, tra cứu, mapping, hậu xử lý. Chỉ thay cấu trúc nếu baseline chỉ ra nút thắt.
- Mở rộng mapping nguồn-hiển-thị cho đầu ra provider khác bằng provenance theo đoạn/mảnh; khi căn chỉnh thiếu tin cậy, yêu cầu xác nhận lựa chọn trước khi thêm từ điển.
- Dịch metadata theo trường: bảo toàn tên tác giả/tên riêng và số chương; giữ xuống dòng phần giới thiệu; dịch thể loại/tiêu đề theo cụm; không sửa dữ liệu nguồn.
- Khóa cache metadata theo nguồn, phiên bản/nội dung, provider và ngôn ngữ đích để tránh hiện bản dịch cũ khi dữ liệu nguồn thay đổi.

**Hoàn tất khi:** kết quả QT không chậm hơn baseline ngoài sai số đo, thao tác bôi đen trỏ đúng đoạn nguồn hoặc có bước xác nhận, metadata giữ định dạng và không ghi đè nội dung gốc.

### P4 — Nâng chất lượng NER

- Tạo mô hình ứng viên hợp nhất từ n-gram, UIE và tín hiệu cấu trúc; UIE có thể bổ sung thực thể dài/hiếm độc lập với n-gram.
- Lưu span, loại, nguồn phát hiện, ngữ cảnh và độ tin cậy; không ghi đè âm thầm khi cùng chuỗi có nhiều loại khả dĩ.
- Xếp hạng bằng độ tin cậy, số chương xuất hiện, tần suất, tiêu đề/hậu tố, độ phủ và xử lý chồng lấn; cho phép UIE độ tin cậy cao vượt ngưỡng tần suất.
- Tách quan hệ có bằng chứng ngữ cảnh khỏi quan hệ chỉ do đồng xuất hiện; giảm điểm hoặc yêu cầu xác nhận cho trường hợp yếu.
- Đánh giá precision/recall/F1 theo loại và theo truyện, ở cả chế độ có và không có model UIE.

**Hoàn tất khi:** chất lượng tăng trên tập truyện chưa dùng để phát triển, đồng thời không làm tăng mạnh số ứng viên nhiễu.

### P5 — Hồi quy tích hợp

- Chạy golden tests cho mọi provider, các kiểu chữ/kịch bản hội thoại, mapping, metadata và NER.
- Kiểm tra luồng dịch tịnh tiến: nội dung thay đổi không làm tái sử dụng mapping/cache sai phiên bản.
- Cài bản debug lên LDPlayer để nghe các đoạn đại diện và đối chiếu log hiệu năng; ghi lại thiết bị, provider, model và trạng thái cache.

## Rủi ro và quyết định cần giữ

- Không áp dụng quy tắc viết hoa sau mọi dấu phẩy vì sẽ làm sai tiếng Việt; chỉ xử lý ranh giới câu được nhận diện.
- Không thể kết luận VBook có QT tốt/nhanh hơn chỉ từ APK JADX; cần benchmark trực tiếp nếu có thể chạy ứng dụng và cùng bộ dữ liệu.
- Tách hội thoại quá quyết liệt có thể biến thuật ngữ trích dẫn thành lời thoại; parser phải ưu tiên độ chính xác và giữ nguyên văn bản khi không chắc.
- Mapping heuristic có thể trỏ nhầm từ nguồn; trường hợp confidence thấp cần xác nhận, không âm thầm thêm sai mục từ.

## Trình tự bắt đầu khi chuyển sang thực thi

1. P0: khóa ca tái hiện và baseline.
2. P1: sửa lỗi ghép khoảng trắng dùng chung trước, vì ảnh hưởng trực tiếp mọi provider.
3. P2: triển khai parser viết hoa/lời thoại trên golden cases.
4. P3: đo QT, hoàn thiện mapping và chính sách metadata.
5. P4: xây tập đánh giá rồi hợp nhất nguồn NER.
6. P5: hồi quy và nghe kiểm tra trên LDPlayer.

## Cập nhật thực thi — 2026-10-17

### Đã triển khai

- P1: `ContentChunker` giữ khoảng trắng ở ranh giới khi chia đoạn quá dài; ghép bản dịch thêm dấu cách chỉ ở ranh giới câu đã biết và chỉ cho ngôn ngữ dùng dấu cách. Google/ML Kit dùng cùng quy tắc khi ghép các mảnh câu; nhánh retry/fallback của dịch AI cũng dùng phép ghép có nhận biết ranh giới. Hash chunk đã tính cả layout để không tái dùng cache khi dấu phân cách nguồn thay đổi.
- P2: thêm bước tách lời thoại có dấu nháy và thoại bắt đầu bằng gạch ngang thành dòng riêng khi có dấu câu/dấu dẫn thoại rõ ràng; thuật ngữ trong dấu nháy không có cấu trúc câu được giữ nguyên. Viết hoa đầu câu/đoạn vẫn theo dấu kết câu; không viết hoa máy móc sau dấu phẩy.
- P3: metadata giữ xuống dòng CRLF/LF khi chuẩn hóa; mapping heuristic dùng vị trí lựa chọn để thu hẹp vùng nguồn nhưng vẫn giữ mức tin cậy thấp để yêu cầu xác nhận. Mapping QT chính xác hiện có tiếp tục được dùng.
- P4: UIE giờ có thể bổ sung ứng viên độc lập với n-gram; ứng viên một lần chỉ nhận khi độ tin cậy cao, xung đột loại được gom theo điểm thay vì ghi đè theo thứ tự cuối. Xếp hạng n-gram cân nhắc tần suất và độ phủ chương trước độ dài đơn thuần; quan hệ heuristic chỉ dò trong vùng gần hai thực thể.

### Xác minh đã chạy

- Unit tests của ContentChunker, ghép mảnh dịch, hậu xử lý câu/lời thoại, mapping, metadata và phân tích NER: **44 test, 0 failure, 0 error** (6 nhóm kiểm thử chạy cùng lượt sau thay đổi cuối).
- `:app:assembleAppDebug`: build thành công.
- Cài APK x86_64 và mở `MainActivity` trên Android emulator đang kết nối: Activity ở trạng thái resumed, tiến trình còn sống và không thấy `FATAL EXCEPTION`/`AndroidRuntime` trong log. Lệnh chờ `am start -W` hết thời gian chờ, nhưng kiểm tra trạng thái Activity sau đó xác nhận màn hình đã mở.
- Thiết bị ADB nhận diện là emulator x86_64; chưa xác minh đây là LDPlayer nên không ghi nhận kết quả như kiểm thử LDPlayer.

### Còn cần đo/xác nhận ngoài kiểm thử logic

- Chưa có tập truyện gán nhãn để chứng minh precision/recall/F1 của NER đã tăng trên truyện chưa dùng khi phát triển.
- Chưa đo P50/P95 QT lạnh/ấm trên LDPlayer và chưa tối ưu thuật toán QT; log `QT-PERF` hiện có để làm mốc. Chưa có căn cứ số liệu để thay cache trie hoặc đổi lõi QT.
- Mapping ngoài QT vẫn là căn chỉnh heuristic: nó thu hẹp vị trí tìm kiếm nhưng không thể bảo đảm căn chỉnh từ-đối-từ cho mọi provider. Ca tin cậy thấp cần xác nhận trước khi lưu từ điển.
- APK VBook đang dùng là bản JADX giải dịch; phần QT cốt lõi bị làm rối, nên đối chiếu hiện chỉ xác nhận luồng thao tác chứ không đủ dữ kiện để sao chép hoặc kết luận chất lượng/tốc độ thuật toán.
