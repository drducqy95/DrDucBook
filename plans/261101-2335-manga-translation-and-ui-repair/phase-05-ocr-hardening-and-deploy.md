# Phase 05: Native OCR Concurrency Hardening & Deploy (Khắc Phục Crash MNN & Đóng Gói Kiểm Thử)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

## 1. Mục Tiêu (Objective)
- Khắc phục triệt để lỗi crash `libMNN.so (std::__ndk1::mutex::~mutex()+12)` do gọi `nativeDestroy` đồng thời khi hủy coroutine.
- Đảm bảo an toàn luồng (Thread-safety) tuyệt đối cho PaddleOCR MNN trong cả Manga Reader và Video Subtitle Pipeliner.
- Đóng gói APK Debug mới nhất, cài đặt lên thiết bị Huawei Nova (`2FK0224429001286`) và kiểm thử logcat thực tế.

## 2. Yêu Cầu & Phân Tích (Requirements)

### A. Vấn đề phát hiện từ Logcat thiết bị Huawei
```
11-01 23:28:43.236 F DEBUG : pid: 18761, tid: 15790, name: DefaultDispatch >>> com.drducbook.app.debug <<<
11-01 23:28:43.236 F DEBUG : #04 pc 004b0a04 libMNN.so (std::__ndk1::mutex::~mutex()+12)
11-01 23:28:43.236 F DEBUG : #05 pc 000053a4 libpaddleocr.so
11-01 23:28:43.236 F DEBUG : #13 pc ... VideoRealtimeSubtitlePipeliner.releaseNativeOcr+36
```
- **Nguyên nhân**:
  - `nativeOcr.nativeDestroy(nativeHandle)` bị gọi đồng thời từ 2 luồng: luồng gọi `stop()` và khối `finally` của coroutine bị `cancel()`.
  - Biến `nativeHandle` không được gán `= 0L` trước khi hủy, và không có `Mutex` bảo vệ khối giải phóng tài nguyên C++.

### B. Giải pháp
1. **Mutex Synchronization cho Vòng Đời Native**:
   - Sử dụng `Mutex.withLock` trong `releaseNativeOcr()` cho cả `VideoRealtimeSubtitlePipeliner` và `MangaOcrRepository`.
   - Lấy giá trị handle và gán `nativeHandle = 0L` ngay lập tức trước khi gọi `nativeOcr.nativeDestroy(handleToDestroy)`.
   - Nhờ vậy, nếu có 2 luồng cùng kích hoạt hủy, luồng thứ hai sẽ thấy `nativeHandle == 0L` và bỏ qua ngay lập tức, ngăn ngừa 100% lỗi Double-Free / Race Condition.
2. **Đóng gói & Cài đặt Huawei**:
   - Biên dịch Kotlin: `.\gradlew.bat :app:compileAppDebugKotlin`.
   - Đóng gói APK: `.\gradlew.bat assembleAppDebug`.
   - Cài đặt ADB lên Huawei Nova (`2FK0224429001286`): `adb install -r ...`.
   - Mở truyện tranh trực tiếp và kiểm tra hình ảnh rendering thực tế.

## 3. Các Tệp Cần Chỉnh Sửa
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoRealtimeSubtitlePipeliner.kt`: Khắc phục `releaseNativeOcr`.
- `app/src/main/java/io/legado/app/data/repository/MangaOcrRepository.kt`: Đồng bộ an toàn `nativeDestroy`.

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Không có bất kỳ crash native nào liên quan đến `libMNN.so` hay `libpaddleocr.so` trong logcat.
- [ ] Truyện tranh dịch nhanh, mượt mà trên thiết bị Huawei.
