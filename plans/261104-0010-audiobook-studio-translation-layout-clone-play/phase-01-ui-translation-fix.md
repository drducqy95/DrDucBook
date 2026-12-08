# Phase 01: Dịch Tự Động Tên Sách, Tác Giả & Tiêu Đề Chương Trên UI

**Files to modify:**
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioViewModel.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioContract.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`
- `app/src/main/java/io/legado/app/domain/model/AudiobookModels.kt`

---

## 1. Mục tiêu
1. Tự động dịch tên truyện và tác giả từ chữ Hán sang tiếng Việt cho danh sách chọn truyện giá sách (`bookshelfBooks`) và thẻ thư viện sách nói (`audiobooks`).
2. Làm sạch chuỗi tác giả nếu chứa định dạng ngày giờ ISO (ví dụ: `2026-11-03T15:23:55.083Z`) hoặc rỗng -> hiển thị "Không rõ".
3. Dịch tiêu đề chương (`AudiobookChapterDisplayItem.displayTitle`) theo lô (batch) từ chữ Hán ("第1章 墨画") sang tiếng Việt chuẩn ("Chương 1 Mặc Họa").

---

## 2. Chi tiết thực hiện

### 2.1 Cập nhật Models & Contract
- Trong `AudiobookModels.kt`:
  - `AudiobookChapterDisplayItem` bổ sung trường:
    ```kotlin
    val displayTitle: String = title
    ```
  - `AudiobookSummaryItem` bổ sung trường:
    ```kotlin
    val displayBookName: String = bookName,
    val displayAuthor: String = bookAuthor
    ```
- Trong `AudiobookStudioUiState`:
  - Thêm bản đồ dịch tên sách và tác giả:
    ```kotlin
    val translatedBookMap: ImmutableMap<String, Pair<String, String>> = persistentMapOf() // bookUrl -> (translatedTitle, translatedAuthor)
    ```

### 2.2 Tích hợp `TranslateDynamicUiTextUseCase` vào `AudiobookStudioViewModel`
- Inject `translateDynamicUiTextUseCase: TranslateDynamicUiTextUseCase` vào constructor của `AudiobookStudioViewModel`.
- Hàm làm sạch tác giả `sanitizeAuthor(author: String?)`:
  ```kotlin
  fun sanitizeAuthor(author: String?): String {
      if (author.isNullOrBlank()) return "Không rõ"
      val isoDateRegex = Regex("""^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}.*""")
      if (isoDateRegex.matches(author.trim())) return "Không rõ"
      return author.trim()
  }
  ```
- Khi `loadData()` chạy:
  - Lấy danh sách sách từ database.
  - Chạy `translateDynamicUiTextUseCase.executeLines(...)` cho tên và tác giả của từng cuốn sách có chứa chữ Hán (`containsCjk()`).
  - Cập nhật `translatedBookMap` và `displayBookName`, `displayAuthor` trong `AudiobookSummaryItem`.
- Khi `loadChapterBrowser(bookName)` chạy:
  - Lấy danh sách chapters.
  - Sử dụng `translateDynamicUiTextUseCase.executeChapterTitles(scopeKey, originalLines, book, chapterIndices, contextText)` chia theo batch 50 chương để dịch song song mượt mà.
  - Gán `displayTitle` vào `AudiobookChapterDisplayItem`.

### 2.3 Cập nhật `AudiobookStudioScreen`
- Hiển thị `displayBookName` và `displayAuthor` tại `LibraryTab`, `WizardTab`, và bottom sheet "Chọn truyện từ giá sách".
- Hiển thị `ch.displayTitle` thay vì `ch.title` thô tại `AudiobookChapterBrowserSheet`.
