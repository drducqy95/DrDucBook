# Phase 02: TTS Bundled Assets Pruning & Downloadable Catalog Alignment

Status: 🟡 Planned
Owner: VieNeu TTS Audio Specialist & DevOps
Dependencies: Phase 01

## 1. Mục tiêu
1. Chỉ nạp sẵn duy nhất `VieNeu TTS v3 Nano` (48M Flow-Matching) trong asset APK.
2. Gỡ bỏ việc tự động cài đặt `Valtec` trong bản build debug (`ensureBundledDebugModel`).
3. Đưa `Valtec Vietnamese TTS` và các model khác (Piper, ZeroTTS, VieNeu GGUF) vào danh sách hỗ trợ khi tải về (`computeDownloadableModels` trong `TtsModelManagerViewModel.kt`).
4. Kiểm tra danh mục voice trong Legado: Đảm bảo chỉ hiển thị các giọng của VieNeu Nano (9 preset + giọng clone), loại bỏ phần thừa, code mock và model rác.

## 2. Chi tiết Kỹ thuật Triển khai

### 2.1. Cập nhật `LocalTtsModelRegistry.kt`
- Trong `ensureBundledOobTtsModels()`:
  ```kotlin
  private fun ensureBundledOobTtsModels() {
      cleanupLegacyDummyModels()
      // GỠ BỎ ensureBundledDebugModel() - không tự động bundle Valtec
      ensureBundledVieNeuNano()
  }
  ```
- Dọn dẹp hàm `ensureBundledDebugModel()` hoặc vô hiệu hóa việc tạo model Valtec cục bộ tự động.

### 2.2. Thêm Valtec vào danh mục tải về trong `TtsModelManagerViewModel.kt`
- Trong `computeDownloadableModels()`:
  ```kotlin
  val allCatalog = listOf(
      TtsDownloadableModelUi(
          id = "76616c7465632d7669303031",
          name = "Valtec Vietnamese TTS",
          engineName = "VITS ONNX",
          sizeText = "42.5 MiB",
          description = "Mô hình VITS tiếng Việt đa giọng đọc, tốc độ nhanh, chất lượng ổn định",
          downloadUrl = AssetDeliveryCatalog.downloadUri("tts-valtec-vits-vi"),
      ),
      // VieNeu Turbo, Piper Ngọc Ngạn, Piper Ngọc Huyền...
  )
  ```

### 2.3. Kiểm tra và dọn dẹp danh mục voice
- Đảm bảo khi người dùng mở Voice Selector, chỉ có 1 model được cài sẵn là `VieNeu TTS v3 Nano (Flow-Matching 48M)` với đúng 9 giọng đọc:
  1. Minh Quân Pro
  2. Trúc Ly
  3. Quỳnh Anh
  4. Mỹ Duyên
  5. Đức Trí
  6. Kim Thanh
  7. Thùy Dung
  8. Ngọc Huyền
  9. Adam
  và các giọng clone người dùng đã tạo (nếu có).
- Không có bất kỳ model nào khác bị chèn ngầm.

## 3. Tiêu chí Hoàn thành
- APK build ra chỉ chứa asset `tts_models/vieneu_nano`.
- Danh mục voice sạch sẽ, không có giọng rác hay model mock.
- Valtec hiển thị đầy đủ trong danh sách "Model có thể tải về".
