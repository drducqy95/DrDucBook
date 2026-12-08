# Plan: Tinh Gọn Kệ Sách, Mở Rộng Trình Biên Tập Cao Độ & Chuẩn Hóa Toàn Diện Chất Lượng Dataset (270 Chương)

- **ID Kế hoạch:** `261109-2140-studio-ui-compact-books-expanded-editor-dataset-qc`
- **Milestone:** P195
- **Ngày tạo:** 2026-11-09
- **Trạng thái:** 🟢 Completed (100% Verified)
- **Kiến trúc:** Antigravity Trinity Kernel v1.0 (Governance - Infrastructure - Knowledge)

---

## 1. Bối Cảnh & Vấn Đề Cốt Lõi (Context & Problem Statement)

Qua ảnh chụp màn hình và phản hồi thực tế của người dùng:
1. **Giao diện Kệ Sách (`#bookshelfView`) quá cồng kềnh:**
   - Card sách cao tới 300px+, padding lớn, chiếm quá nhiều diện tích dọc, khiến người dùng phải cuộn trang liên tục để tìm sách.
   - Nút bấm và các thông số hiển thị to bất hợp lý, làm phân tán sự tập trung.
2. **Trình biên tập nội dung bị gò bó, khó sửa đổi (`#splitWorkspaceView`):**
   - Vùng hiển thị [ZH], [QT], [VI] bị chia thành các ô nhỏ với thanh cuộn cục bộ (`max-height: 280px; overflow-y: auto;`).
   - Ô nhập tiếng Việt (`<textarea>`) có chiều cao nhỏ (~80px) bị thanh cuộn cắt ngang các câu dài (ví dụ: đoạn #02 của Vạn Yêu Chi Tổ bị cắt đứt giữa câu `...trong tiếng hổ [cuộn]`). Người dùng không thể bao quát toàn bộ câu văn.
   - Cột mục lục bên trái cố định 320px, không thể thu gọn khiến diện tích soạn thảo bị thu hẹp đáng kể trên màn hình máy tính.
   - Cột Convert [QT2025] hiển thị `(Chưa có bản convert)` chiếm 1/3 diện tích màn hình một cách vô ích.
3. **Chất lượng Dataset chưa đảm bảo (Critical Quality Issue):**
   - **267 / 270 chương** hoàn toàn chưa có nội dung Convert QT2025 (`(Chưa có bản convert)`).
   - Quá trình căn chỉnh tự động Dynamic Programming (DP) trước đây giữa file Raw TXT và file EPUB mạng đã gây ra **lệch ngữ nghĩa nghiêm trọng**:
     - Hơn 14.000 đoạn có tỷ lệ ký tự lệch bất thường.
     - Nhiều câu miêu tả tiếng Hán rất dài bị gán nhầm vào các từ cảm thán ngắn cụn như `BONG!!`, `RẦM RẦM!!`, `TÍT TÍT TÍT!!`, `"Đi dạo sao?"`, `"Tiếp tục?"`, hoặc nhân vật gọi tên nhau (`"A Luân huynh!"`, `"Cass!"`).
   - Catalog hiển thị `100% Hoàn Thành` là **ảo (False Positive)**, gây hiểu lầm rằng dataset đã sẵn sàng để huấn luyện.

---

## 2. Mục Tiêu Kỹ Thuật Cụ Thể (Verifiable Goals)

1. **Thu gọn Kệ Sách (Compact Bookshelf UI):**
   - Thiết kế lại Card sách thành dạng **Compact Library Card** siêu gọn gàng (chiều cao card giảm ~55%, banner chỉ còn ~60-70px, icon-tools trực quan).
   - Bố cục lưới linh hoạt `repeat(auto-fill, minmax(240px, 1fr))` cho phép hiển thị toàn bộ 9 bộ truyện ngay trên 1 màn hình mà không cần cuộn.
2. **Mở Rộng Không Gian Soạn Thảo (High-Visibility Expanded Editor):**
   - **Collapsible TOC Sidebar:** Bổ sung nút thu gọn / mở rộng cột mục lục (Toggle `◀ / ▶`). Khi thu gọn, diện tích trình soạn thảo chiếm **98% chiều ngang màn hình**.
   - **Auto-Expanding Textarea & Boxes:** Loại bỏ hoàn toàn thanh cuộn cục bộ gây cản trở tầm nhìn. Textarea [VI] và các ô [ZH], [QT] tự động giãn nở chiều cao theo đúng độ dài văn bản (`autoResize`). Toàn bộ đoạn văn hiển thị 100% không bị che khuất.
   - **Column View Modes:** Bổ sung nút bật/tắt cột Convert QT (`Ẩn / Hiện QT`). Khi ẩn QT, cột [ZH] và [VI] chiếm trọn tỷ lệ 50% - 50% song song, cực kỳ rộng rãi.
   - Thu gọn cột `# Đoạn` và `Công Cụ` thành dạng thanh công cụ nhỏ gọn, tinh tế.
3. **Pre-fill Toàn Bộ Bản Convert QT2025 (270 Chương):**
   - Sử dụng engine `tools/qt2025_engine.py` kết hợp từ điển 840.000 từ và bộ nhớ NER toàn truyện (`novel_knowledge_base.json`) để batch-convert toàn bộ 270 chương.
   - Đảm bảo 100% các đoạn trong cả 9 bộ truyện đều có bản Convert QT chuẩn xác, không còn bất kỳ dòng `(Chưa có bản convert)` nào.
4. **Bộ Quét & Sửa Lỗi Dataset (Dataset Anomaly Scanner & Re-alignment):**
   - Xây dựng `tools/dataset_quality_auditor.py` quét toàn bộ 270 chương:
     - Phát hiện các đoạn có tỷ lệ lệch cực đoan (`ratio < 0.25` hoặc `ratio > 3.5`).
     - Phát hiện các đoạn chứa từ cảm thán rác (`BONG`, `RẦM`, `TÍT`, từ cụt lửng).
     - Phát hiện các đoạn lệch dấu ngoặc kép hội thoại.
   - Tự động sửa chữa (Heuristic Re-alignment) hoặc bổ sung bản dịch hiệu chuẩn chất lượng cao.
   - Cập nhật lại chỉ số thực tế trong `audit_catalog.json` (chỉ những chương đạt chuẩn 100% mới được gắn nhãn `🟢 Đã checkin`, các chương có lỗi đánh dấu `🟡 Đang làm` hoặc `⚪ Chưa làm`).

---

## 3. Lộ Trình Triển Khai Chi Tiết (Phases Breakdown)

| Phase | Tên Giai Đoạn | Mục Tiêu Chính | Trạng Thái |
|---|---|---|---|
| **Phase 01** | **UI: Compact Bookshelf & Collapsible TOC** | Thu gọn Card sách trên Kệ sách; tạo nút ẩn/hiện Sidebar mục lục để tối đa hóa không gian làm việc. | ✅ Complete |
| **Phase 02** | **UI: High-Visibility Editor & Auto-Resize** | Loại bỏ thanh cuộn trong ô text, tự giãn dòng theo nội dung; toggle bật/tắt cột QT; tối ưu typography. | ✅ Complete |
| **Phase 03** | **Batch QT2025 Pre-fill Toàn Bộ 270 Chương** | Chạy convert tự động cho toàn bộ 267 chương còn thiếu bằng engine QT2025 ưu tiên NER, xóa sạch `(Chưa có bản convert)`. | ✅ Complete |
| **Phase 04** | **Dataset Quality Scanner & Anomaly Fixer** | Quét và phát hiện các đoạn lệch ngữ nghĩa, từ cảm thán rác (`BONG!!`, `RẦM!!`); tự động căn chỉnh và vá dữ liệu. | ✅ Complete |
| **Phase 05** | **Re-Cataloging, Quality Gate & E2E Verification** | Cập nhật lại tiến độ thực tế của Catalog; kiểm thử E2E giao diện và kiểm thử Zero-Pollution của dataset. | ✅ Complete |

---

## 4. Công Cụ & Tệp Tin Tác Động (Impacted Files)

- `data/audit_dataset_readable/index.html`: Nâng cấp giao diện Kệ sách, Sidebar Collapsible, Auto-resize Textarea, Column Toggles.
- `tools/batch_prefill_qt2025.py`: Script chạy batch convert QT cho 270 chương.
- `tools/dataset_quality_auditor.py`: Bộ quét và kiểm định chất lượng ngữ nghĩa song ngữ Hán - Việt.
- `tools/dataset_anomaly_repair.py`: Bộ sửa lỗi và tái căn chỉnh các đoạn bị lệch.
- `data/audit_dataset_readable/audit_catalog.json`: Cập nhật trạng thái chất lượng thực tế.
- `tests/test_ui_compact_and_editor_expanded.py`: Kiểm thử giao diện và layout.
- `tests/test_dataset_quality_guarantee.py`: Kiểm thử chất lượng dữ liệu sạch không còn rác.

---

## 5. Quy Chuẩn Đánh Giá Hoàn Thành (Definition of Done)

1. Mở trang Kệ Sách: Tất cả 9 bộ truyện hiển thị gọn gàng trong 1 khung nhìn màn hình, không bị to cồng kềnh.
2. Mở chương truyện:
   - Cột mục lục có thể thu gọn bằng 1 click (`◀`), mở rộng vùng soạn thảo ra toàn màn hình.
   - Các đoạn văn hiển thị trọn vẹn 100% không bị thanh cuộn cắt cụt.
   - Có nút ẩn/hiện cột QT để xem chế độ 2 cột Hán - Việt rộng rãi.
3. Không còn bất kỳ đoạn nào hiển thị `(Chưa có bản convert)`.
4. Không còn các câu tiếng Hán dài bị gán nhầm vào `BONG!!`, `RẦM!!`, `TÍT TÍT!!` hay từ rác.
5. Tiến độ trong Catalog phản ánh đúng chất lượng thực tế.
