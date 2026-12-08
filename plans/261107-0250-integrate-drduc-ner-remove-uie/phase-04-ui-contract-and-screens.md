# Phase 04: UI Contract & Screen Polish

Status: ✅ Completed
Dependencies: Phase 01, Phase 03

## Objective
Cập nhật toàn bộ giao diện người dùng và contract liên quan đến tính năng phân tích thực thể để phản ánh chính xác mô hình DrDuc MiniRBT NER:
1. Sửa `EntityAnalyzerContract.kt`:
   - Đổi `EntityAnalysisEngineMode.FAST_UIE` thành `EntityAnalysisEngineMode.FAST_MINIRBT_NER("Quét siêu tốc (DrDuc MiniRBT NER)")`.
2. Sửa `EntityAnalyzerScreen.kt`:
   - Cập nhật text hiển thị, tooltip, và card hướng dẫn tải model nếu chưa cài đặt.
3. Sửa `TranslationConfigScreen.kt`:
   - Cập nhật text mô tả gói dữ liệu ngoại tuyến: đổi "UIE-Micro" thành "DrDuc MiniRBT NER (11.9 MB)".

## Implementation Steps
1. [x] **Step 1 - Contract Updates**:
   - Trong `EntityAnalyzerContract.kt`, đổi enum `FAST_UIE` sang `FAST_MINIRBT_NER` với displayName phù hợp.
2. [x] **Step 2 - Screen Updates**:
   - Trong `EntityAnalyzerScreen.kt`, cập nhật các vị trí hiển thị badge và chế độ quét.
   - Thêm nút / banner dẫn tới trang Gói ngoại tuyến nếu máy chưa cài đặt model MiniRBT NER.
3. [x] **Step 3 - Config Description Polish**:
   - Trong `TranslationConfigScreen.kt`, làm mới nội dung giới thiệu các model ngoại tuyến.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/book/entity/EntityAnalyzerContract.kt` (Modify)
- `app/src/main/java/io/legado/app/ui/book/entity/EntityAnalyzerScreen.kt` (Modify)
- `app/src/main/java/io/legado/app/ui/config/translation/TranslationConfigScreen.kt` (Modify)

## Test Criteria
- [x] Giao diện phân tích thực thể hiển thị rõ ràng "Quét siêu tốc (DrDuc MiniRBT NER)".
- [x] Khi chọn chế độ quét và bấm Bắt đầu, app kích hoạt đúng pipeline MiniRBT NER mà không bị crash.
