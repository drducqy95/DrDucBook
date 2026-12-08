# Phase 04: Two-Tier UI Integration & Verification

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## Objective
Hoàn thiện giao diện người dùng (Jetpack Compose MVI/UDF) cho phép quản lý, cấu hình và trực quan hóa kết quả phân tích bộ nhớ truyện từ cả 2 Tier mô hình:
- Tích hợp điều khiển chế độ phân tích vào `EntityAnalyzerScreen` & `BookStoryMemoryScreen`.
- Bổ sung cấu hình chọn mô hình dịch Offline vào `TranslationConfigScreen`.
- Tự động gợi ý mô hình phù hợp theo dung lượng RAM thiết bị.
- Đo kiểm thực tế (Smoke test & Benchmark) trên Android Emulator / thiết bị thực tế về độ trễ, RAM và nhiệt lượng.

## UI / UX Enhancements

### 1. Màn hình Phân tích Thực thể (`EntityAnalyzerScreen`)
- **Chuyển đổi chế độ (Segmented Tabs / Chips):**
  - `Quét siêu tốc (UIE-Micro ONNX)`: Dành cho việc bóc tách hàng loạt thực thể và quan hệ cơ bản từ các chương đã tải.
  - `Phân tích chuyên sâu (Qwen2.5 / RWKV-6)`: Kích hoạt tổng hợp Timeline sự kiện, phân tầng Cảnh giới và xây dựng Thế giới quan.
- **Thanh tiến độ thời gian thực (Real-time Progress Dashboard):**
  - Hiển thị số chương đã xử lý / tổng số chương.
  - Tốc độ xử lý: `X chương/giây` hoặc `Y ms/chương`.
  - Số lượng thực thể đã phát hiện phân theo 6 màu danh mục (Nhân vật, Địa danh, Tông môn, Công pháp, Bảo vật, Cảnh giới).
  - Nút Tạm dừng / Hủy quét an toàn.

### 2. Màn hình Bộ nhớ Truyện (`BookStoryMemoryScreen`)
- **Tab Dòng thời gian (Timeline View):**
  - Danh sách Milestone sự kiện sắp xếp theo thứ tự chương tăng dần.
  - Huy hiệu mức độ ảnh hưởng của sự kiện (Major / Minor).
- **Tab Thế giới quan (World Building View):**
  - Thẻ phân cấp cảnh giới tu vi (Hierarchy Cultivation Cards) trực quan.
  - Bản đồ các thế lực, tông môn và quan hệ đồng minh/thù địch.
- **Tab Mạng lưới Quan hệ (Relationship Graph):**
  - Danh sách thẻ nhân vật kèm các chip quan hệ trực tiếp (Sư đồ, Đạo lữ, Thù địch).

### 3. Màn hình Cấu hình Dịch thuật (`TranslationConfigScreen`)
- **Tùy chọn Local Engine:**
  - Bổ sung mục chọn Provider: `Mô hình AI Cục bộ (Offline ONNX)`.
  - Bộ chọn mô hình: `Qwen2.5-0.5B-Instruct` vs `RWKV-6-World-0.4B`.
- **Hệ thống tư vấn phần cứng thông minh (Hardware-Aware Advisor):**
  - Kiểm tra `ActivityManager.MemoryInfo`:
    * Nếu RAM thiết bị $< 6\text{GB}$: Gợi ý tự động chọn `RWKV-6-World-0.4B` (Tiết kiệm RAM $O(1)$).
    * Nếu RAM thiết bị $\ge 6\text{GB}$: Đánh dấu `Qwen2.5-0.5B-Instruct (Khuyên dùng - Dịch mượt nhất)`.
  - Cảnh báo trực quan nếu mô hình chưa được tải về, kèm nút tắt chuyển nhanh sang `AssetDeliveryScreen` để tải.

## Verification & Benchmarks

### 1. Kịch bản Kiểm thử Đo đạc Thực tế
- **Test Set:** 50 chương tiểu thuyết kinh điển (ví dụ: *Đấu Phá Thương Khung* chương 1 - 50).
- **Chỉ số cần đo lường:**
  - **Thời gian quét Tier 1:** Mục tiêu $\le 8$ giây cho toàn bộ 50 chương trên chip di động tầm trung.
  - **Mức tiêu thụ RAM tối đa:**
    * Tier 1 (UIE-Micro): $\le 150\text{MB}$ RAM tổng của app.
    * Tier 2 (Qwen2.5): $\le 600\text{MB}$ RAM tổng của app.
    * Tier 2 (RWKV-6): $\le 400\text{MB}$ RAM tổng của app.
  - **Tốc độ dịch Offline:** Đạt tối thiểu 8 - 15 tokens/giây.
  - **Độ chính xác ghim thực thể (Prompt Anchoring):** Đảm bảo $100\%$ tên nhân vật chính được dịch đúng theo từ điển bóc tách, không bị đổi tên giữa chừng.

### 2. Compile & Unit Test Verification
- Biên dịch thành công với `.\gradlew.bat :app:compileAppDebugKotlin`.
- Chạy toàn bộ test suite liên quan đến NLP và dịch thuật: `.\gradlew.bat test --tests "io.legado.app.model.nlp.*"`.

## Implementation Steps
1. [ ] Cập nhật `EntityAnalyzerUiState`, `EntityAnalyzerIntent` và giao diện Compose trong `EntityAnalyzerScreen.kt`.
2. [ ] Cập nhật `BookStoryMemoryScreen.kt` hiển thị các thẻ Timeline và World Building.
3. [ ] Cập nhật `TranslationConfigScreen.kt` với tùy chọn Local AI ONNX Provider và Memory Advisor.
4. [ ] Khởi chạy trên thiết bị kiểm thử / emulator, ghi nhận log đo đạc RAM và hiệu năng thực tế.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/book/ai/entity/EntityAnalyzerContract.kt`
- `app/src/main/java/io/legado/app/ui/book/ai/entity/EntityAnalyzerScreen.kt`
- `app/src/main/java/io/legado/app/ui/book/ai/storymemory/BookStoryMemoryScreen.kt`
- `app/src/main/java/io/legado/app/ui/config/translation/TranslationConfigScreen.kt`
- `app/src/test/java/io/legado/app/ui/book/ai/entity/EntityAnalyzerViewModelTest.kt`
