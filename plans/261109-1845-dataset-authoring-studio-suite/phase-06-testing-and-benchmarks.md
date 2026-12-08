# Phase 06: Integration, Verification & Benchmarks

Status: ✅ Complete
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04, Phase 05

## Objective
Thực hiện kiểm thử tích hợp toàn diện (End-to-End Integration Testing) toàn bộ chu trình tạo dataset và xuất bản:
1. Nạp file raw truyện mới (từ TXT / EPUB) -> Bộ phân tách chương tự động nhận diện -> Nạp vào Catalog.
2. Bộ QT2025 Python Engine tự động sinh cột Convert song song -> Mở giao diện Studio 3 cột.
3. Người dùng đọc, chỉnh sửa, gán thực thể NER, quan hệ xưng hô REL, thay thế hàng loạt, hoàn tác.
4. Xuất Dataset huấn luyện mô hình (ChatML / Alpaca JSONL) -> Xác minh 100% Zero-Pollution (không dính text Convert).
5. Xuất Ebook EPUB 3 -> Kiểm tra tính hợp lệ cú pháp và độ hoàn thiện hiển thị trên máy đọc sách.

## Requirements

### Test Suites to Execute
1. **End-to-End Workflow Test (`tests/test_studio_e2e_workflow.py`):**
   - Giả lập tải lên 1 file văn bản thô 5 chương.
   - Kiểm tra API tách chương và nạp catalog.
   - Kiểm tra nội dung cột Convert QT2025 được sinh ra tự động.
   - Giả lập chỉnh sửa bản dịch và lưu chương.
   - Gọi API xuất Dataset và API xuất EPUB 3.
2. **Zero-Pollution & Dataset Integrity Test (`tests/test_dataset_zero_pollution.py`):**
   - Quét toàn bộ các mẫu SFT được trích xuất từ 270 chương hiện có.
   - Đối chiếu từ vựng đặc thù của Convert QT2025 với Target dịch chuẩn để xác nhận không có bất kỳ câu convert thô nào lọt vào tập huấn luyện.
   - Kiểm tra tính cân bằng độ dài đoạn văn ($0.8 \le \text{ratio} \le 3.2$).
3. **EPUB 3 Conformance & Reader Compatibility Check (`tests/test_epub3_conformance.py`):**
   - Kiểm tra byte đầu tiên `mimetype` đạt chuẩn uncompressed.
   - Kiểm tra tính hợp lệ XML (well-formed) của `content.opf`, `toc.xhtml`, `toc.ncx` và các file `chap_XXX.xhtml`.
4. **Performance Benchmark (`tests/benchmark_authoring_suite.py`):**
   - Benchmark tốc độ QT2025 Engine: đo thời gian convert 100 đoạn văn (mục tiêu: < 25ms).
   - Benchmark tốc độ bóc tách chương từ file TXT 5MB (mục tiêu: < 1.5s).
   - Benchmark tốc độ đóng gói EPUB 3 bộ truyện 100 chương (mục tiêu: < 800ms).

## Implementation Steps
1. [ ] Viết kịch bản kiểm thử tự động `tests/test_studio_e2e_workflow.py`.
2. [ ] Viết kịch bản xác minh Zero-Pollution `tests/test_dataset_zero_pollution.py`.
3. [ ] Viết kịch bản kiểm tra chuẩn EPUB 3 `tests/test_epub3_conformance.py`.
4. [ ] Chạy toàn bộ test suites và ghi nhận kết quả.
5. [ ] Cập nhật trạng thái Milestone trong `project_progress.json` và lưu bài học kinh nghiệm vào bộ nhớ Trinity.

## Files to Create/Modify
- `tests/test_studio_e2e_workflow.py` - Test tích hợp chu trình hoàn chỉnh.
- `tests/test_dataset_zero_pollution.py` - Test xác minh độ sạch 100% của dataset.
- `tests/test_epub3_conformance.py` - Test tính chuẩn mực của file EPUB 3.
- `tests/benchmark_authoring_suite.py` - Đo lường hiệu năng của toàn bộ công cụ.

## Test Criteria
- [ ] 100% bài test vượt qua (Pass all test suites).
- [ ] Tốc độ convert QT2025 và đóng gói EPUB 3 đạt chỉ tiêu hiệu năng cao.
- [ ] Bộ công cụ sẵn sàng phục vụ cho việc sử dụng bền vững, lâu dài.

---
Plan Complete! Ready for execution via `/code phase-01`.
