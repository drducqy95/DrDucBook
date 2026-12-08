# Phase 04: Giao Diện Tùy Chọn & Menu Điều Khiển Song Ngữ (UI Controls & Settings)

Status: 🟢 Completed (100%)
Target Files:
- `app/src/main/java/io/legado/app/data/entities/Book.kt`
- `app/src/main/java/io/legado/app/constant/PreferKey.kt`
- `app/src/main/java/io/legado/app/ui/book/read/ReadBookContract.kt`
- `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt`
- `app/src/main/java/io/legado/app/ui/book/read/sheet/TranslationProgressSheet.kt`
- `app/src/main/res/values/strings.xml`

## 1. Lưu Trữ Cấu Hình (State & Entity Persistence)
- Mở rộng `BookConfig` trong `Book.kt`:
  ```kotlin
  var bilingualStyle: String = "RUBY_FLOW", // RUBY_FLOW, RUBY_LINE, PARALLEL_COLUMN, BLOCK_CARD, TARGET_ONLY
  ```
  - Bổ sung hàm getter/setter: `getBilingualStyle(): String` và `setBilingualStyle(style: String)`.
  - Giá trị mặc định lưu trong `PreferKey.bilingualStyle`.

## 2. Nâng Cấp Giao Diện `TranslationProgressSheet.kt`
- Khi công tắc `Chế độ đọc song ngữ` được bật:
  - Hiển thị thông tin Cặp Ngôn Ngữ hiện tại: ví dụ `Tiếng Anh (EN) → Tiếng Việt (VI)` hoặc `Tiếng Trung (ZH) → Tiếng Việt (VI)`.
  - Bổ sung nhóm nút tùy chọn 5 kiểu dáng:
    - 🌸 **Ruby Cụm** (Ruby Flow - Dàn đều ngôn ngữ gốc trên câu dịch)
    - 📏 **Ruby Từng Dòng** (Ruby Line - Mỗi cặp cụm một dòng riêng)
    - 📑 **Đối Chiếu 2 Khối** (Parallel - Nguyên tác và dịch song song)
    - 🗂️ **Đối Chiếu Khối Đoạn** (Block Card - Khung đoạn nguyên tác và bản dịch)
    - 📖 **Thuần Bản Dịch** (Target Only - Đọc bản dịch liền mạch)
  - Đồng bộ thiết kế theo chuẩn Material 3 Expressive.

## 3. Tương Tác Sự Kiện (ViewModel & Events)
- Trong `ReadBookContract.kt`:
  - Thêm intent: `data class SetBilingualStyle(val style: String) : ReadBookIntent`.
  - Thêm thuộc tính `bilingualStyle: String` vào `TranslationProgressState`.
- Trong `ReadBookViewModel.kt`:
  - Nhận intent, cập nhật `bilingualStyle` cho sách hiện tại.
  - Xóa cache phân trang `ReadBook.clearTextChapter()` và gọi `ReadBook.loadContent(false)` để cập nhật màn hình đọc tức thời mà không cần reload activity.
