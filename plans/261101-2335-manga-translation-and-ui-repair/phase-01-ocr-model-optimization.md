# Phase 01: Offline MNN OCR Models Optimization & Multi-Script Activation

Status: ⬜ Pending
Dependencies: None

## 1. Mục Tiêu (Objective)
- Kiểm tra toàn bộ các gói model OCR trong kho lưu trữ (`assets/offline/ocr/` và `tools/Vbook/`).
- Khắc phục triệt để hiểu lầm và rào cản khiến Manga Reader bị gắn mác hoặc fallback sang Google ML Kit.
- Kích hoạt 100% động cơ ngoại tuyến **PaddleOCR PP-OCRv6 MNN siêu tốc (<30ms)** chuẩn Vbook cho cả 4 ngôn ngữ truyện tranh phổ biến nhất thế giới: **Trung, Nhật, Anh / Latin, Hàn**.
- Dọn dẹp 8.88 MB mô hình NCNN thừa (`ppocrv5-default.zip`) không tương thích với Native lib hiện tại để tối ưu kích thước APK.

---

## 2. Kết Quả Kiểm Tra & Phân Tích Thực Tế

### A. Tình trạng các gói Model OCR trong Repo
1. **`app/src/main/assets/offline/ocr/ppocr-default.zip` (6.62 MB, SHA-256 `771e5041b312...`)**:
   - Chứa `det.mnn` (2.64 MB), `rec.mnn` (5.69 MB), `keys.txt` (18,707 keys).
   - **Đã kiểm tra mã ký tự**:
     - `Kanji / Hanzi`: Hỗ trợ đầy đủ tiếng Trung (Giản thể + Phồn thể) và chữ Hán trong tiếng Nhật.
     - `Kana (Hiragana & Katakana)`: Hỗ trợ 100% tiếng Nhật.
     - `Latin`: Hỗ trợ 100% chữ cái Latin, số, ký tự đặc biệt cho tiếng Anh, Pháp, Đức, Tây Ban Nha, tiếng Việt không dấu...
   - -> **Đây là mô hình MNN đa ngôn ngữ cực mạnh, hoàn toàn nhận diện tốt cả tiếng Trung, tiếng Nhật và tiếng Anh/Latin ngoại tuyến.**

2. **`tools/Vbook/vbook-settings-ai-ocr/.../ocr/mnn/models/ppocr-korean.zip` (3.85 MB, SHA-256 `0f6112f74d...`)**:
   - Chứa `det.mnn`, `rec.mnn`, `keys.txt` (11,945 keys Hangul + Latin).
   - Chuẩn MNN của Vbook dành riêng cho tiếng Hàn.
   - **Hiện trạng**: Chưa được đóng gói vào `assets/offline/ocr/`, khiến app bắt buộc phải fallback sang Google ML Kit khi đọc manhwa tiếng Hàn.

3. **`app/src/main/assets/offline/ocr/ppocrv5-default.zip` (8.88 MB)**:
   - Chứa các file `det.ncnn.bin`, `rec.ncnn.bin` (chuẩn NCNN của vBook 1.0.9 cũ).
   - Ứng dụng hiện tại đã nâng cấp lên `libMNN.so` và `libpaddleocr.so` (vBook 1.1.5). Thư viện Native hiện tại KHÔNG liên kết NCNN.
   - -> File này hoàn toàn là rác không dùng đến, làm phình APK thêm 8.88 MB.

---

## 3. Nguyên Nhân Gốc Rễ Khiến Người Dùng Thấy "Manga Vẫn Dùng ML Kit"

1. **Giao diện cài đặt (`MangaTranslationOptionsSheet.kt`) ghi nhãn sai lệch**:
   ```kotlin
   val ocrScripts = listOf(
       MangaOcrScript.CHINESE to "Trung Quốc (MNN Siêu tốc / ML Kit)",
       MangaOcrScript.JAPANESE to "Nhật Bản (ML Kit)",
       MangaOcrScript.KOREAN to "Hàn Quốc (ML Kit)",
       MangaOcrScript.LATIN to "Chữ Latin / Anh (ML Kit)",
   )
   ```
   - Ghi cứng chữ "(ML Kit)" cạnh tiếng Nhật, Hàn, Anh và chú thích *"⚡ Động cơ PaddleOCR MNN (chuẩn Vbook) tự động ưu tiên cho tiếng Trung..."*.
   - Điều này làm người dùng tưởng rằng tiếng Nhật, Anh và Hàn chỉ có thể chạy qua Google ML Kit.

2. **Thiếu mô hình MNN tiếng Hàn trong assets**:
   - Khi người dùng chọn tiếng Hàn, app không tìm thấy model MNN phù hợp nên bắt buộc phải fallback sang Google ML Kit.

3. **Cơ chế nạp model trong `OfflineSubtitleModelManager.kt` chưa hỗ trợ đa gói**:
   - Chỉ giải nén `ppocr-default.zip` vào 1 thư mục `ocr/` cố định, chưa có cơ chế chuyển đổi giữa `default` (Trung/Nhật/Latin) và `korean` (Hàn).

4. **Hành vi ngắt dòng thô sơ tương tự ML Kit**:
   - Do thuật toán gom cụm cũ `MangaReadingOrder.kt` xé nhỏ bounding box của PaddleOCR thành từng dòng đơn lẻ và vẽ viền đen quanh từng chữ (như `Cái`, `Năm`, `Là`, `20XX`), tạo cảm giác OCR hoạt động thô sơ như ML Kit.

---

## 4. Kế Hoạch Triển Khai Chi Tiết (Action Items)

### Task 1: Tối ưu kho tài nguyên Assets & Bổ sung Mô hình Tiếng Hàn
- Xóa `app/src/main/assets/offline/ocr/ppocrv5-default.zip` (tiết kiệm 8.88 MB).
- Sao chép `ppocr-korean.zip` từ `tools/Vbook/vbook-settings-ai-ocr/vbook-settings-ai-ocr/ocr/mnn/models/ppocr-korean.zip` vào `app/src/main/assets/offline/ocr/ppocr-korean.zip` (+3.85 MB).
- **Kết quả tổng**: Giảm ròng ~5.03 MB dung lượng APK trong khi bổ sung hỗ trợ ngoại tuyến 100% cho tiếng Hàn.

### Task 2: Nâng cấp `OfflineSubtitleModelManager.kt` Hỗ Trợ Đa Gói MNN
- Thêm đường dẫn asset `PPOCR_KOREAN_MNN_ZIP_ASSET = "offline/ocr/ppocr-korean.zip"`.
- Bổ sung cấu trúc thư mục mô hình theo script:
  - Thư mục default: `ocr/default/` (chứa `det.mnn`, `rec.mnn`, `keys.txt` cho Trung, Nhật, Latin).
  - Thư mục korean: `ocr/korean/` (chứa `det.mnn`, `rec.mnn`, `keys.txt` cho Hàn).
- Bổ sung phương thức `ensureOcrModel(script: MangaOcrScript): File?` và `getOcrModelFiles(script: MangaOcrScript): Triple<File, File, File>?`.

### Task 3: Tối ưu Hóa Cơ Chế Nhận Diện Trong `MangaOcrRepository.kt`
- Hỗ trợ cache `nativeHandle` theo script hiện tại: nếu người dùng chuyển từ truyện tiếng Nhật sang tiếng Hàn, giải phóng handle cũ và khởi tạo handle mới an toàn bằng `Mutex`.
- Kích hoạt Native MNN cho cả 4 scripts:
  - `MangaOcrScript.CHINESE` -> Model `default`
  - `MangaOcrScript.JAPANESE` -> Model `default`
  - `MangaOcrScript.LATIN` -> Model `default`
  - `MangaOcrScript.KOREAN` -> Model `korean`
- Google ML Kit chỉ đóng vai trò fallback khi `PaddleOcrNative.isSupported()` trả về false hoặc thiết bị không load được thư viện C++.

### Task 4: Cập Nhật & Minh Bạch Hóa UI Cài Đặt Trong `MangaTranslationOptionsSheet.kt`
- Đổi nhãn trong `MangaTranslationOptionsSheet.kt`:
  - `MangaOcrScript.CHINESE to "Trung Quốc (PaddleOCR MNN Ngoại tuyến)"`
  - `MangaOcrScript.JAPANESE to "Nhật Bản (PaddleOCR MNN Ngoại tuyến)"`
  - `MangaOcrScript.LATIN to "Chữ Latin / Anh (PaddleOCR MNN Ngoại tuyến)"`
  - `MangaOcrScript.KOREAN to "Hàn Quốc (PaddleOCR MNN Ngoại tuyến)"`
- Cập nhật dòng thông điệp hướng dẫn:
  - *"⚡ 100% Động cơ PaddleOCR PP-OCRv6 MNN ngoại tuyến siêu tốc (<30ms) chuẩn Vbook hỗ trợ tiếng Trung, Nhật, Anh/Latin và Hàn."*

---

## 5. Tiêu Chí Nghiệm Thu (Verification Criteria)
- [ ] APK debug build thành công, dung lượng giảm hơn 5 MB.
- [ ] Cài đặt lên thiết bị Huawei, mở manga tiếng Anh (*Meoroboco*) và tiếng Nhật, logcat ghi nhận 100% qua `PaddleOCR MNN` với thời gian trích xuất < 50ms/trang.
- [ ] Giao diện Options Sheet hiển thị rõ ràng thông tin MNN ngoại tuyến cho cả 4 ngôn ngữ, không còn chữ "(ML Kit)".
