# Phase 03: Hoàn Thiện Tính Năng Dịch Truyện Tranh (Manga Inpainting & Typesetting)

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Hoàn thiện toàn diện tính năng dịch truyện tranh trong `ReadMangaActivity`: kết nối trọn vẹn luồng OCR phát hiện bóng thoại, tẩy sạch chữ gốc (inpainting nền trắng/màu chủ đạo của bóng thoại), thuật toán Smart Typesetting tự động ngắt dòng và co giãn cỡ chữ để văn bản tiếng Việt vừa khít khung tranh, hiển thị đè tự nhiên và lưu cache trang dịch.

## Requirements

### Functional
- [ ] **Kích hoạt luồng OCR và bóng thoại:**
  - Nhận diện khung văn bản trên trang manga bằng Google ML Kit (hỗ trợ tiếng Nhật, Trung, Hàn, Anh) qua `MangaOcrRepository`.
  - Gom cụm các đoạn văn bản thuộc cùng một bóng thoại thành một vùng chữ thống nhất (`MangaRect`).
- [ ] **Tẩy nền bóng thoại (Inpainting & Bubble Cleaning):**
  - Quét màu nền bao quanh văn bản trong bóng thoại (thường là màu trắng hoặc màu đơn sắc).
  - Vẽ đè lớp phủ màu nền để tẩy sạch hoàn toàn chữ gốc nước ngoài mà không làm lem viền khung tranh.
- [ ] **Căn chữ thông minh (Smart Typesetting):**
  - Tự động tính toán kích thước font (font size), chiều cao dòng (line height), và căn giữa văn bản tiếng Việt trong khung chữ.
  - Hỗ trợ cả chiều dọc (Vertical) và chiều ngang (Horizontal) tùy theo hướng đọc của truyện tranh.
- [ ] **Giao diện & Trải nghiệm người dùng:**
  - Nút bấm 1-chạm "Dịch trang này" và công tắc "Tự động dịch khi lướt trang" trên thanh menu truyện tranh (`MangaMenu`).
  - Lưu cache bản dịch vào `MangaTranslationCacheRepository`: khi người đọc quay lại trang cũ, trang dịch hiển thị ngay lập tức với độ trễ 0ms.

### Non-Functional
- [ ] Thời gian xử lý OCR + Dịch 1 trang: $< 1.5$s trên mạng ổn định hoặc với model offline.
- [ ] Không gây rò rỉ bộ nhớ (Bitmap recycle đúng quy trình) khi lướt qua hàng chục trang truyện tranh.

## Implementation Steps
1. [ ] Cải tiến `TranslateMangaPageUseCase`: kết nối hoàn chỉnh với `MangaOcrRepository` và `MangaTextTranslationRepository`.
2. [ ] Hoàn thiện thuật toán làm sạch nền bóng thoại và Smart Typesetting trong `MangaTranslationOverlay.kt`.
3. [ ] Nối `MangaTranslationOverlayController` vào `ReadMangaActivity` và `MangaAdapter`.
4. [ ] Thêm nút bật tắt chế độ dịch truyện tranh vào `MangaMenu.kt` và thanh công cụ của `ReadMangaActivity`.
5. [ ] Viết Unit Test kiểm thử logic tính toán kích thước chữ và gom cụm bóng thoại.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOverlay.kt` - Vẽ inpainting và smart text rendering.
- `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOverlayController.kt` - Điều phối dịch và hiển thị overlay.
- `app/src/main/java/io/legado/app/ui/book/manga/ReadMangaActivity.kt` - Tích hợp overlay vào giao diện đọc manga.
- `app/src/main/java/io/legado/app/ui/book/read/MangaMenu.kt` - Menu bật/tắt dịch truyện tranh và cấu hình ngôn ngữ nguồn.
- `app/src/test/java/io/legado/app/domain/manga/MangaTypesettingTest.kt` - Unit test kiểm thử căn chỉnh cỡ chữ bóng thoại.

## Test Criteria
- [ ] Mở một trang manga tiếng Nhật/Trung $\to$ nhấn "Dịch trang" $\to$ bóng thoại gốc được xóa sạch, thay bằng chữ tiếng Việt dịch chuẩn nghĩa, vừa khít khung tranh.
- [ ] Lướt trang tiếp theo khi bật chế độ "Tự động dịch" $\to$ trang tự động nhận diện và dịch đè mượt mà.
- [ ] Chuyển qua lại giữa các trang đã dịch $\to$ hiển thị tức thì từ cache mà không cần chạy lại OCR.

---
Next Phase: [phase-04-testing-and-verification.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261027-0925-vieneu-nano-voices-video-subtitles-manga-translation/phase-04-testing-and-verification.md)
