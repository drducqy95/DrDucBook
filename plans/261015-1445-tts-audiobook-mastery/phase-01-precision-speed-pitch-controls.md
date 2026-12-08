# Phase 01: Precision Speed & Pitch Controls (Bổ Sung Độ Cao Giọng & Bộ Điều Khiển Số Nút Bấm + - & Nhập Tay)

Status: ⬜ Pending
Dependencies: None

## Objective
Hiện tại DrDucBook **chỉ có điều chỉnh tốc độ đọc (`ttsSpeechRate`), hoàn toàn CHƯA CÓ tính năng điều chỉnh độ cao giọng (`ttsPitch`)**.
Theo yêu cầu thiết kế tối ưu diện tích và độ chính xác:
1. **Loại bỏ hoàn toàn thanh kéo trượt (Slider)** để tránh chạm nhầm, tiết kiệm diện tích giao diện trên điện thoại.
2. **Xây dựng bộ điều khiển số tinh gọn (Compact Number Stepper & Direct Input)**:
   - Nút trừ vi sai `[-]`
   - Ô hiển thị số cho phép bấm vào nhập tay trực tiếp (Direct text input dialog / Inline edit) có validation an toàn.
   - Nút cộng vi sai `[+]`
   - Nút reset về mức chuẩn `1.0x`
3. **Xây dựng từ gốc thuộc tính `ttsPitch` (Độ cao giọng)** xuyên suốt từ cấu hình lưu trữ, BaseService tới các Service tổng hợp giọng đọc (`TTSReadAloudService`, `LocalTtsReadAloudService`, `HttpReadAloudService`).

---

## 1. Kiến Trúc Cấu Hình Mới: `ttsPitch` (Độ Cao Giọng)

### 1.1. Lưu trữ & Preference
- Bổ sung `PreferKey.ttsPitch = "ttsPitch"` trong `io/legado/app/constant/PreferKey.kt`.
- Thêm vào `ReadTtsConfig.kt` & `ReadConfig.kt`:
  ```kotlin
  // Mặc định: 10 ứng với 1.0x (bình thường). Khoảng giá trị: 5..20 (ứng với 0.5x..2.0x, step 0.05x hoặc 1)
  var ttsPitch by prefDelegate(PreferKey.ttsPitch, 10)
  val pitchPlay: Float get() = ttsPitch / 10f
  ```

### 1.2. Tích hợp Service Thực Thi
- **`BaseReadAloudService.kt`**: Thêm phương thức `open fun upPitch(reset: Boolean = false)` và phát sự kiện cập nhật pitch.
- **`TTSReadAloudService.kt`**:
  ```kotlin
  override fun upPitch(reset: Boolean) {
      val pitch = ReadConfig.pitchPlay
      textToSpeech?.setPitch(pitch)
  }
  ```
  Gọi `textToSpeech?.setPitch(ReadConfig.pitchPlay)` ngay trong hàm `initTts()` và `speak()`.
- **`LocalTtsReadAloudService.kt`**:
  - Hỗ trợ tinh chỉnh pitch thông qua `SonicAudioProcessor` (ExoPlayer playback parameters) hoặc model length/noise scale.
- **`HttpReadAloudService.kt` & `VbookTtsEngine.kt`**:
  - Truyền `pitch` vào payload JSBridge của VBook TTS Extension nếu script có hỗ trợ.

---

## 2. Thiết Kế Component Giao Diện: `PrecisionStepperInput` (Bỏ Slider)

Xây dựng Composable `PrecisionStepperInput.kt`:
- **Giao diện Compact hàng ngang (Horizontal Stepper Row)**:
  - **Nhãn đề mục**: `⚡ Tốc độ đọc` hoặc `🎵 Độ cao giọng`.
  - **Cụm điều khiển**:
    - `[ - ]` (Nút IconButton bo tròn, bước nhảy `-0.05x`, hỗ trợ nhấn giữ để giảm liên tục).
    - `[ 1.15x ]` (Khung số viền mỏng bo góc; bấm vào -> hiển thị Dialog nhập số trực tiếp bằng bàn phím).
    - `[ + ]` (Nút IconButton bo tròn, bước nhảy `+0.05x`, hỗ trợ nhấn giữ để tăng liên tục).
    - `[ ↺ ]` (Nút Reset nhỏ đưa nhanh về `1.00x`).
- **Phạm vi & Bước nhảy**:
  - **Tốc độ đọc (Speech Rate)**: `0.50x` - `3.00x`, bước nhảy `0.05x`.
  - **Độ cao giọng (Voice Pitch)**: `0.50x` - `2.00x`, bước nhảy `0.05x`.
- **Hộp thoại Nhập số trực tiếp (`NumberInputDialog`)**:
  - Mở bàn phím số (Decimal keyboard).
  - Tự động kiểm tra tính hợp lệ: Chặn số ngoài dải cho phép (`coerceIn`), tự động làm tròn về 2 chữ số thập phân.

---

## 3. Tích Hợp Vào Các Màn Hình

1. **Màn hình Cài đặt TTS (`TtsModelManagerScreen.kt`)**:
   - Thay thế toàn bộ slider bằng 2 cụm `PrecisionStepperInput` (Tốc độ đọc & Độ cao giọng).
2. **Thanh điều khiển nổi khi đọc (`ReadAloudSheet.kt`)**:
   - Xóa bỏ `TinySliderSettingItem` cho tốc độ đọc.
   - Thay bằng 2 hàng `PrecisionStepperInput` nhỏ gọn, tiết kiệm chiều cao của BottomSheet.
3. **Màn hình Sách nói (`TtsAudiobookScreen.kt` - Phase 04)**:
   - Sử dụng chung `PrecisionStepperInput` cho bảng điều khiển âm thanh.

---

## Implementation Steps
1. [ ] Thêm `PreferKey.ttsPitch` vào `io/legado/app/constant/PreferKey.kt`.
2. [ ] Thêm `ttsPitch` và `pitchPlay` vào `ReadTtsConfig.kt` và `ReadConfig.kt`.
3. [ ] Cập nhật `BaseReadAloudService.kt` và `TTSReadAloudService.kt` để áp dụng `setPitch`.
4. [ ] Tạo Composable `PrecisionStepperInput.kt` (nút `[-]`/`[+]` + ô số nhập tay + nút reset, không có slider) và `NumberInputDialog.kt`.
5. [ ] Cập nhật `TtsModelManagerScreen.kt` và `TtsModelManagerViewModel.kt`: Gỡ bỏ slider cũ, đưa `PrecisionStepperInput` vào.
6. [ ] Cập nhật `ReadAloudSheet.kt` và `ReadBookIntent`: Gỡ bỏ slider cũ, đưa `PrecisionStepperInput` vào.
7. [ ] Viết Unit Test `PrecisionPitchAndSpeedTest.kt`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/constant/PreferKey.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/ui/config/readConfig/ReadTtsConfig.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/ui/config/readConfig/ReadConfig.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/service/BaseReadAloudService.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/service/TTSReadAloudService.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/ui/widget/components/settingItem/PrecisionStepperInput.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/ui/widget/components/dialog/NumberInputDialog.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerScreen.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerViewModel.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/ui/book/read/sheet/ReadAloudSheet.kt` (Chỉnh sửa)
- `app/src/test/java/io/legado/app/ui/config/tts/PrecisionPitchAndSpeedTest.kt` (Tạo mới)

## Test Criteria
- [x] Không còn bất kỳ thanh kéo trượt (slider) nào cho tốc độ và cao độ.
- [x] Bấm nút `+` / `-` giá trị thay đổi đúng bước `0.1x`.
- [x] Bấm vào ô số, nhập tay `1.10`, nhấn OK -> áp dụng chính xác `1.1x`.
- [x] Nhập `9.9` -> tự động giới hạn ở mức tối đa an toàn.
- [x] Bấm nút Reset `↺` -> lập tức về chuẩn `1.0x`.
