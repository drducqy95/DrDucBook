# Phase 05: Hợp Nhất Hub Model Dịch Offline & Live Verification Tổng Thể

Status: ⬜ Pending  
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04  
Estimated Time: 1 session  

---

## 1. Mục Tiêu

1. **Hợp nhất Hub Model Dịch Offline:**
   - Gom toàn bộ tính năng tải model dịch (Hachimi NMT, Hachimi QT, Gói làm sạch QT, Google ML Kit) vào hệ thống **Asset Delivery** chuẩn, tương đồng với trải nghiệm tải "Danh mục Giọng đọc TTS".
2. **Kiểm thử Toàn Diện & Live Verification trên Giả lập LDPlayer (`emulator-5554`):**
   - Chạy 100% JVM Unit Tests cho cả 5 phase.
   - Biên dịch APK debug và cài đặt lên LDPlayer để chụp ảnh kiểm chứng thực tế từng màn hình.

---

## 2. Chi Tiết Triển Khai

### 2.1. Đăng Ký Catalog `translation-models` trong Asset Delivery
* Trong `ExternalAssetCatalog.kt` và `AssetDeliveryModels.kt`:
  - Định nghĩa Catalog:
    ```kotlin
    const val CATALOG_TRANSLATION_MODELS = "translation-models"
    ```
  - Khai báo danh mục 3 artifacts chính:
    1. **`translation-hachimi-onnx-arm64`**:
       * Tên: `HachimiMT zh-vi ONNX (arm64-v8a)`
       * Dung lượng: ~58.3 MB
       * Mô tả: Model nơ-ron dịch Trung - Việt tốc độ cao, tối ưu CPU ARM64.
    2. **`translation-hachimi-qt-onnx`**:
       * Tên: `HachimiMT-60-QT zh-vi ONNX (Toàn diện)`
       * Dung lượng: ~176.5 MB
       * Mô tả: Model dịch nơ-ron kết hợp Quick Translation chất lượng cao nhất.
    3. **`translation-quick-clean`**:
       * Tên: `Gói Quy Tắc Làm Sạch Dịch QT`
       * Dung lượng: ~575 KB
       * Mô tả: Bộ từ điển làm sạch rác, lọc text thừa khi dịch Quick Translation.

### 2.2. Tái Cấu Trúc Giao Diện Cài Đặt Dịch (`TranslationConfigScreen.kt`)
* Mục "Mô hình Dịch Ngoại Tuyến (Offline Translation)":
  - **Thẻ Hành Động Nhanh:**
    * Nút 1: `[ 📥 Nhập Gói ZIP ]` (mở SAF chọn file zip model ngoài).
    * Nút 2: `[ 🌐 Danh Mục Model Dịch ]` (mở ngay `AssetDeliveryRouteScreen(catalogId = "translation-models")` với thanh tiến trình tải %, tải ngầm và giải nén tự động).
  - **Danh Sách Model Đã Cài:** Hiển thị thẻ card từng model kèm radio button chọn model mặc định, nút xóa và thông tin kích thước.
  - **Quản lý Google ML Kit:** Nút tải và trạng thái gói ngôn ngữ tiếng Trung/tiếng Việt.

---

### 2.3. Ma Trận Kiểm Thử Tự Động (JVM Unit Tests)

Chạy bộ test suite hoàn chỉnh để bảo đảm tính toàn vẹn:
```bash
.\gradlew.bat test --tests "io.legado.app.data.repository.QuickTranslationLatinSpacingTest"
.\gradlew.bat test --tests "io.legado.app.ui.config.tts.replace.TtsWordReplaceTest"
.\gradlew.bat test --tests "io.legado.app.model.tts.piper.CascadingG2pComprehensiveTest"
.\gradlew.bat test --tests "io.legado.app.model.tts.piper.PiperDirectOnnxEngineTest"
.\gradlew.bat test --tests "io.legado.app.domain.model.TranslationAssetCatalogTest"
```

---

### 2.4. Live Verification Trên Giả Lập LDPlayer (`emulator-5554`)

Thực hiện quy trình kiểm thử trực tiếp trên thiết bị:
1. **Biên dịch & Cài đặt:**
   ```bash
   .\gradlew.bat :app:assembleAppDebug
   adb -s emulator-5554 install -r app/build/outputs/apk/app/debug/app-app-universal-debug.apk
   ```
2. **Chụp Ảnh Màn Hình & Xác Nhận 5 Tính Năng:**
   - **Màn hình 1 (Khám phá):** Tiêu đề `"Khám phá"` hiển thị đầy đủ không bị co giật; Header nguồn hiển thị Avatar VBook/Web sắc nét; Bấm mở `BookSourceSelectSheet` kiểm tra ô tìm kiếm và chip nhóm.
   - **Màn hình 2 (Đọc sách & QT):** Mở truyện tiếng Trung dịch QT, kiểm tra các từ tiếng Anh (`Scour`, `ify`, `API`) hiển thị liền mạch không bị tách chữ.
   - **Màn hình 3 (Từ điển TTS Form):** Mở Cài đặt TTS $\rightarrow$ Từ điển phát âm: Kiểm tra 5 mẫu Form Wizard, bấm Gợi ý `API` $\rightarrow$ `Ây _ Pi _ Ai`, kiểm tra Xuất/Nhập JSON.
   - **Màn hình 4 (Đọc To TTS Piper):** Kích hoạt Đọc to: Nghe phát âm tiếng Việt, tiếng Anh và tên Nhật/Hàn mượt mà, kiểm tra highlight trên trang sách không bị trôi vị trí.
   - **Màn hình 5 (Hub Model Dịch):** Mở Cài đặt Dịch $\rightarrow$ Danh mục Model Dịch: Tải thử gói Hachimi qua Asset Delivery với thanh tiến trình %.

---

## 3. Danh Sách Files Cần Sửa Đổi & Tạo Mới

- `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt`
- `app/src/main/java/io/legado/app/domain/model/AssetDeliveryModels.kt`
- `app/src/main/java/io/legado/app/ui/config/translation/TranslationConfigScreen.kt`
- `app/src/test/java/io/legado/app/domain/model/TranslationAssetCatalogTest.kt`

---

## 4. Tiêu Chí Nghiệm Thu
- [ ] 100% JVM Unit Tests chạy thành công (Passed).
- [ ] Màn hình Asset Delivery tải và cài đặt model dịch offline trơn tru.
- [ ] Toàn bộ 5 kịch bản kiểm chứng thực tế trên LDPlayer đạt kết quả xuất sắc.
