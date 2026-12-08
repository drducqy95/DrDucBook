# Phase 01: Native Engine & Asset Pipeline

Status: ⬜ Pending
Dependencies: None

## Objective
Nhúng toàn bộ các thư viện Native C++ cập nhật từ `vBook_1.1.5.apk` và thiết lập cầu nối JNI `PaddleOcrNative` chuẩn xác theo kiến trúc MNN mới nhất.

## Requirements

### Functional
- [ ] Trích xuất các thư viện `.so` từ `vBook_1.1.5.apk`:
  - `libMNN.so`
  - `libpaddleocr.so` (bản MNN)
  - `libspeechasr.so` (bản 1.1.5)
  - `libaudiocpp.so`
  Vào `app/src/main/jniLibs/arm64-v8a/`, `armeabi-v7a/`, `x86_64/`.
- [ ] Xây dựng lớp cầu nối JNI `com.paddle.ocr.PaddleOcrNative`:
  - `System.loadLibrary("MNN")`
  - `System.loadLibrary("paddleocr")`
  - Khai báo các native methods:
    - `external fun nativeCreate(detModel: String, clsModel: String, recModel: String, keysPath: String, numThreads: Int, useGpu: Int): Long`
    - `external fun nativeDestroy(handle: Long)`
    - `external fun nativeIsLoaded(handle: Long): Boolean`
    - `external fun nativeDetect(handle: Long, argb: IntArray, width: Int, height: Int): String?`
    - `external fun nativeSetOptions(handle: Long, maxSideLen: Int, binThreshold: Float, boxThreshold: Float, unclipRatio: Float, recThreshold: Float)`
- [ ] Mở rộng `OfflineSubtitleModelManager.kt` và `MangaOcrModelManager.kt`:
  - Quản lý tự động nạp / giải nén bộ model PP-OCRv6 MNN (`det.mnn`, `rec.mnn`, `keys.txt`) từ `tools/Vbook/vbook-settings-ai-ocr/vbook-settings-ai-ocr/ocr/mnn/models/ppocr-default.zip` vào bộ nhớ ứng dụng.
  - Hỗ trợ fallback nạp SenseVoice Q8 model từ `tools/Vbook/sensevoice-small-q8.zip`.

### Non-Functional
- Tương thích 100% với ABI `arm64-v8a` và `armeabi-v7a`.
- Quá trình nạp thư viện Native an toàn, có `runCatching` để không gây crash ứng dụng nếu thiếu ABI.

## Implementation Steps
1. [ ] Trích xuất file `.so` từ `vBook_1.1.5.apk` sang thư mục `app/src/main/jniLibs/`.
2. [ ] Tạo file `app/src/main/java/com/paddle/ocr/PaddleOcrNative.kt`.
3. [ ] Cập nhật `OfflineSubtitleModelManager.kt` hỗ trợ đường dẫn model `ppocr-default.zip` và quản lý giải nén.
4. [ ] Viết unit test nhanh kiểm tra việc load thư viện `.so` và khởi tạo handle OCR.

## Files to Create/Modify
- `app/src/main/jniLibs/arm64-v8a/libMNN.so`
- `app/src/main/jniLibs/arm64-v8a/libpaddleocr.so`
- `app/src/main/jniLibs/arm64-v8a/libspeechasr.so`
- `app/src/main/jniLibs/armeabi-v7a/libMNN.so`
- `app/src/main/jniLibs/armeabi-v7a/libpaddleocr.so`
- `app/src/main/java/com/paddle/ocr/PaddleOcrNative.kt`
- `app/src/main/java/io/legado/app/help/media/subtitle/OfflineSubtitleModelManager.kt`
