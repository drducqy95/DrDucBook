# Plan: Khắc Phục Triệt Để Lỗi Bỏ Qua Dịch Tiếng Anh (Silent Bypass), Lệch Cờ Cấu Hình Hiển Thị & Đồng Bộ Bộ Nhớ Đệm (Milestone P155)

## 1. Bối cảnh & Vấn đề
- **Vấn đề 1 (Silent Fallback & Cache Rác Vĩnh Viễn)**:
  Trên các trang truyện tranh tiếng Anh (như *Reincarnator's Stream* Tr. 7), khi provider dịch trực tuyến (`google` hoặc `app_ai`) gặp sự cố mạng/timeout trên thiết bị, `MangaTextTranslationRepository.translateBatch` nuốt ngoại lệ và trả về chuỗi tiếng Anh gốc `text`.
  `TranslateMangaPageUseCase` chỉ kiểm tra CJK (`any { it.code in 0x4e00..0x9fa5 }`) để xác định văn bản chưa dịch (`isUntranslated`). Vì là tiếng Anh, `isUntranslated` trả về `false`, khiến hệ thống coi văn bản tiếng Anh thô là bản dịch thành công, lưu vào cache đĩa JSON và vĩnh viễn không bao giờ dịch lại.
- **Vấn đề 2 (Lệch Cờ Cấu Hình Bật/Tắt Hiển Thị)**:
  Trong `MangaTranslationOverlayController`, luồng hiển thị overlay `overlay.post` kiểm tra `ReadMangaConfig.mangaTranslationEnabled` (cờ toàn cục, mặc định `false`) thay vì `isTranslationActive` (cờ theo từng cuốn truyện, người dùng đã bật `true`). Kết quả: Khi truyện dịch xong, callback vẽ overlay bị chặn đứng, khiến màn hình giữ nguyên hình vẽ của trang trước (Trang 13) đè lên hình ảnh của trang hiện tại (Trang 14).
- **Vấn đề 3 (Thiếu Chuỗi Fallback Ngoại Tuyến Cho Ngôn Ngữ Latin)**:
  Khi mất kết nối Internet, tiếng Trung có Quick Translator offline làm cứu cánh, nhưng tiếng Anh/Nhật/Hàn thiếu tầng fallback tự động sang ML Kit Translation Offline hoặc Google GTX CDN, dẫn đến thất bại toàn tập.
- **Vấn đề 4 (Thiếu Thao Tác Dịch Lại Trang & Xóa Cache Rác Chủ Động)**:
  Người dùng khi thấy trang dịch hỏng hoặc chưa dịch không có cách nào kích hoạt dịch lại trang đó mà không phải xóa toàn bộ ứng dụng.

## 2. Kế hoạch Triển khai (4 Phase)

### Phase 1: Nâng cấp Nhận diện Bản dịch Hỏng/Rác (`isUntranslated`)
- Tập tin: `app/src/main/java/io/legado/app/domain/usecase/TranslateMangaPageUseCase.kt`
- Xóa bỏ việc giới hạn kiểm tra CJK:
  Một kết quả trong cache được coi là `isUntranslated` nếu:
  - `!cached.userEdited`
  - `request.targetLanguage == TranslationConstants.TARGET_VIETNAMESE`
  - `cached.translatedText.trim().equals(region.sourceText.trim(), ignoreCase = true)`
  - Văn bản nguồn chứa ít nhất một từ vựng thực tế (độ dài $\ge 2$ ký tự chữ cái `isLetter()`), loại trừ các ký tự đặc biệt, dấu câu (`...`, `!?`), số (`123`).
- Khi phát hiện `isUntranslated`, loại bỏ bản ghi này khỏi danh sách `translations` để cưỡng chế dịch lại bằng provider hiện hành.

### Phase 2: Sửa Toàn Diện Cờ Cấu Hình Hiển Thị & Fast-Path Disk Cache
- Tập tin: `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOverlayController.kt`
- Đồng bộ hóa cờ hiển thị: Thay thế toàn bộ `ReadMangaConfig.mangaTranslationEnabled` trong `onPartialPage` và `onSuccess` bằng `isTranslationActive`.
- Fast-Path Disk Cache:
  Trong `onImageReady`, nếu bộ nhớ RAM `pages[imageUrl]` chưa có, kiểm tra bất đồng bộ nhanh với `cacheGateway` hoặc nạp trực tiếp để tránh độ trễ màn hình trắng và ngăn chặn ViewHolder cũ vẽ đè lên trang mới.
- Đảm bảo `overlay.clearPage()` triệt để khi `onImageReady` nhận URL mới.

### Phase 3: Xây dựng Chuỗi Fallback Đa Tầng Bền Vững (Multi-tier Fallback)
- Tập tin: `app/src/main/java/io/legado/app/data/repository/MangaTextTranslationRepository.kt`
- Loại bỏ hoàn toàn hành vi nuốt ngoại lệ trả về `text` nguồn khi không dịch được.
- Xây dựng tầng fallback:
  1. Thử Provider chính (`google`, `app_ai`).
  2. Nếu thất bại và có tiếng Trung: Fallback sang `QuickTranslationGateway`.
  3. Nếu thất bại và là tiếng Anh/Latin/Nhật/Hàn: Thử fallback sang `GoogleTranslateWebClient` endpoint dự phòng hoặc ML Kit Translation offline.
  4. Nếu mọi nỗ lực đều thất bại: Ném ngoại lệ để UseCase biết là dịch lỗi $\rightarrow$ KHÔNG lưu bản ghi rác vào cache đĩa, đồng thời hiển thị trạng thái lỗi để người dùng có thể thử lại.

### Phase 4: Bổ sung Thao tác Cưỡng Chế Dịch Lại (Force Retranslate) & Kiểm Thử Toàn Diện
- Tập tin: `app/src/main/java/io/legado/app/ui/book/manga/ReadMangaActivity.kt`, `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOverlayController.kt`
- Hỗ trợ hàm `retranslateCurrentPage(imageUrl: String)`:
  Xóa cache của trang khỏi bộ nhớ RAM và đĩa, sau đó nạp lại trang tức thì.
- Viết Unit Test: `TranslateMangaPageUseCaseTest.kt` kiểm tra chặt chẽ điều kiện `isUntranslated` cho cả Tiếng Anh và Tiếng Trung.
- Biên dịch APK Debug, cài đặt trực tiếp lên Huawei Nova (`2FK0224429001286`) và kiểm tra trực tiếp.
