# Phase 03: Khắc Phục Triệt Để 0.0 MiB & Cơ Chế Auto-Purge / Trích Xuất Trên Thiết Bị

Milestone: P127  
File Tác Động: `app/src/main/java/io/legado/app/model/tts/LocalTtsModelRegistry.kt`  
Mục Tiêu: Tự động thanh trừng thư mục cũ bị lỗi 41 bytes, trích xuất streaming bộ tệp ONNX từ assets sang `filesDir`, đảm bảo dung lượng hiển thị luôn là dung lượng thật (~320.8 MiB).

---

## 1. Chi Tiết Triển Khai Trong `LocalTtsModelRegistry.kt`

1. **Cập nhật `VIENEU_NANO_REQUIRED_FILES`**:
   ```kotlin
   val VIENEU_NANO_REQUIRED_FILES = setOf(
       "vector_estimator.onnx",
       "codec_decoder.onnx",
       "text_encoder.onnx",
       "duration_predictor.onnx",
       "config.json",
       "constants.npz",
   )
   ```
2. **Nâng cấp `ensureBundledVieNeuNano()`**:
   - Kiểm tra thư mục đích `target = File(root, "7669656e65752d6e616e6f31")`:
     ```kotlin
     val isInstalledProperly = File(target, MANIFEST_FILE).isFile &&
         VIENEU_NANO_REQUIRED_FILES.all { File(target, it).isFile } &&
         target.directorySize() >= 250_000_000L
     if (isInstalledProperly) return
     ```
   - Nếu `target` hiện có kích thước nhỏ hơn 250 MB (ví dụ: bản cũ 41 bytes) hoặc thiếu bất kỳ tệp ONNX nào:
     + Xóa sạch thư mục lỗi cũ `target.deleteRecursively()`.
     + Mở assets từ `tts_models/vieneu_nano/` sao chép qua thư mục `staging`.
     + Đọc cấu hình từ `config.json` thật.
     + Tính dung lượng thực tế `staging.directorySize()`.
     + Ghi manifest `tts-model.json` với `sizeBytes = staging.directorySize()`.
     + Đổi tên `staging` thành `target`.
3. **Cải tiến hàm `read(directory)`**:
   - Khi tính toán `sizeBytes`:
     ```kotlin
     val diskSize = directory.directorySize()
     val sizeBytes = if (diskSize >= 100_000_000L) {
         diskSize
     } else {
         json.optLong("sizeBytes", diskSize).coerceAtLeast(diskSize)
     }
     ```
   - Chấm dứt vĩnh viễn trường hợp trả về 41 bytes hay 0 bytes.

## 2. Tiêu Chí Nghiệm Thu
1. Khi app khởi động trên thiết bị đã có thư mục 41 bytes cũ, hệ thống tự động nhận diện và thay thế bằng bộ tệp đầy đủ từ assets.
2. `tts-model.json` ghi nhận kích thước thật $\approx 320.8$ MB (hoặc 281.7 MB).
3. Giao diện `TtsModelManagerScreen` hiển thị `~320.8 MiB`, không bao giờ hiển thị `0.0 MiB`.
