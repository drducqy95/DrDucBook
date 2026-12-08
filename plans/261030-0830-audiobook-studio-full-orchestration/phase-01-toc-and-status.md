# Phase 01: Mục lục toàn bộ & Trạng thái chương trong Studio

Status: ⬜ Pending
Dependencies: None

## Objective
Hiển thị toàn bộ mục lục của cuốn sách trong Studio Sách Nói, thể hiện rõ ràng từng chương đã có file hay chưa có file, thông tin thời lượng, kích thước, giọng đọc, trạng thái cache văn bản và bản dịch.

## Requirements
### Functional
- Trong Thư Viện Sách Nói (LibraryTab), click vào một cuốn sách sẽ mở `AppModalBottomSheet` hiển thị toàn bộ danh sách chương lấy từ `bookChapterDao.getChapterList(bookUrl)`.
- Mỗi chương hiển thị trạng thái:
  - **Đã có file:** Badge xanh lá, thời lượng `mm:ss`, dung lượng file `MB`, giọng đọc đang dùng. Nút: [Phát], [Xuất riêng], [Chia sẻ], [Tạo lại bằng giọng khác].
  - **Chưa có file:** Badge xám/cam, trạng thái nội dung (Đã tải text / Chưa tải text, Đã dịch / Chưa dịch), nút [Tạo sách nói chương này].
- Bộ lọc nhanh (FilterChips): `Tất cả (X)`, `Đã có file (Y)`, `Chưa có file (Z)`.
- Thanh tác vụ đầu trang: "Xuất toàn bộ sách vào thư mục", "Tạo tất cả chương chưa có".

### Non-Functional
- Tuân thủ Jetpack Compose MVI: Stateless Composable, `@Stable` data class trong Contract, StateFlow trong ViewModel.
- LazyColumn cuộn mượt mà dù sách có hàng nghìn chương (`key = { it.index }`).

## Implementation Steps
1. [ ] Cập nhật `AudiobookStudioContract.kt`:
   - Thêm `AudiobookChapterDisplayItem` chứa metadata chương, thông tin file âm thanh (nếu có), trạng thái cache text và trạng thái dịch.
   - Thêm `selectedBookForBrowse: Book?`, `bookChaptersList: ImmutableList<AudiobookChapterDisplayItem>` vào `AudiobookStudioUiState`.
   - Thêm Intent: `OpenBookChapterBrowser(val book: Book?)`, `FilterChapterStatus(val filter: ChapterFilter)`.
2. [ ] Cập nhật `AudiobookStudioViewModel.kt`:
   - Tải toàn bộ danh sách chương từ `bookChapterDao.getChapterList(bookUrl)`.
   - Đối chiếu với `AudiobookStorage.loadManifest(bookName)` để xác định chương nào đã có file audio.
   - Kiểm tra `BookHelp.hasContent(book, ch)` và `TranslationManager.hasTranslatedCache(book, ch)`.
3. [ ] Cập nhật `AudiobookStudioScreen.kt`:
   - Xây dựng `AudiobookChapterBrowserSheet` bằng `AppModalBottomSheet`.
   - Thiết kế giao diện item chương theo Material 3 Expressive với các nút thao tác nhanh.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioContract.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioViewModel.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`

## Test Criteria
- Mở truyện có 1 chương đã xuất và nhiều chương chưa xuất: hiển thị đầy đủ tất cả các chương với đúng badge trạng thái.
- Lọc theo Đã có file / Chưa có file hoạt động tức thì.
