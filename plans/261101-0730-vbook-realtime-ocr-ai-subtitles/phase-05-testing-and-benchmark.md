# Phase 05: Testing, Performance Benchmark & Verification

Status: ⬜ Pending
Dependencies: Phase 01, 02, 03, 04

## Objective
Thực thi kiểm thử toàn diện, biên dịch mã nguồn Kotlin, đo lường benchmark hiệu năng thực tế để đảm bảo tốc độ OCR và dịch truyện tranh đạt <150ms/trang và tính năng phụ đề AI chạy mượt mà như video demo Vbook.

## Requirements

### Functional Testing
- [ ] Unit test cho `PaddleOcrNative`:
  - Khởi tạo thư viện, kiểm tra handle != 0.
  - Chạy `nativeDetect` trên mẫu ảnh test tiếng Trung/Nhật và xác nhận JSON trả về chứa đầy đủ polygons + text.
- [ ] Unit test cho thuật toán gom cụm bóng thoại (`BubbleClusteringTest`):
  - Kiểm tra các trường hợp bóng thoại nhiều dòng, bóng thoại chữ dọc, trang đôi tách trục giữa.
- [ ] Unit test cho `VideoSpeechToTextGenerator`:
  - Kiểm tra việc giải mã mảng `Array<Any?>` từ SenseVoice: xác nhận `startMs` và `endMs` được gán chính xác theo thời gian thực.
- [ ] Compilation Check:
  - Chạy `.\gradlew.bat :app:compileAppDebugKotlin` xác nhận 0 lỗi biên dịch.

### Performance Benchmark
- [ ] Đo thời gian OCR cho 1 trang truyện tranh độ phân giải chuẩn (1080x1920 hoặc 1440x2560):
  - Mục tiêu: < 100ms.
- [ ] Đo thời gian dịch từ điển QuickTranslator cho toàn bộ bóng thoại 1 trang:
  - Mục tiêu: < 10ms.
- [ ] Tổng thời gian dịch manga realtime:
  - Mục tiêu: < 150ms/trang (đạt chuẩn cuộn trang mượt mà không khựng).
- [ ] Thử nghiệm phát video và đồng bộ phụ đề:
  - Kiểm tra video chạy mượt mà, phụ đề tiếng Việt xuất hiện đúng lúc nhân vật nói hoặc phụ đề cứng tiếng Trung hiện lên, không bị trễ hay sớm.

## Implementation Steps
1. [ ] Viết các file unit test trong `app/src/test/java/io/legado/app/`.
2. [ ] Chạy `.\gradlew.bat testDebugUnitTest` hoặc test cụ thể.
3. [ ] Chạy `.\gradlew.bat :app:compileAppDebugKotlin`.
4. [ ] Lắp ghép APK và test trực tiếp trên thiết bị/LDPlayer.

## Files to Create/Modify
- `app/src/test/java/io/legado/app/domain/manga/MangaOcrPaddleTest.kt`
- `app/src/test/java/io/legado/app/help/media/subtitle/VideoSpeechToTextGeneratorTest.kt`
