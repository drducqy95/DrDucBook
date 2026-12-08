# Phase 01: Chuẩn Hóa Vòng Đời ViewHolder & Gắn Tag Overlay 1-1

## 1. Mục Tiêu
- Khắc phục triệt để hiện tượng lệch overlay giữa các trang manga khi cuộn dọc liên tục (Webtoon RecyclerView).
- Ngăn chặn hoàn toàn việc dữ liệu trang cũ vẽ đè lên trang mới, và loại bỏ hiện tượng bong bóng bị rỗng hoặc mất chữ tiếng Việt.

## 2. Chi Tiết Thực Thi

### 2.1 Cập nhật `MangaAdapter.kt`
- Trong `MangaAdapter.onViewRecycled(vh)`:
  - Lấy `overlay = vh.binding.root.children.filterIsInstance<MangaTranslationOverlay>().firstOrNull()`.
  - Gọi `overlay?.clearPage()`.
  - Xóa tag liên kết: `overlay?.tag = null`.
  - Thông báo controller hủy job đang gắn với ảnh bị recycle (nếu đang xử lý): `onViewRecycledListener?.invoke(imageUrl)`.

### 2.2 Cập nhật `MangaTranslationOverlayController.kt`
- **Khởi tạo và gán Tag**:
  - Khi `onImageReady(imageUrl, drawable, imageView)` được gọi:
    ```kotlin
    overlay.tag = imageUrl
    imageView.tag = imageUrl
    ```
  - **Cache-First tức thì**:
    - Kiểm tra `val cachedPage = synchronized(pages) { pages[imageUrl] }`.
    - Nếu đã có trong memory: lập tức gọi `overlay.showPage(cachedPage)` ngay trên main thread! Người dùng thấy ngay bản dịch trong 0ms khi cuộn qua lại mà không phải chờ.
    - Nếu chưa có trong memory: gọi `overlay.clearPage()` ngay để không hiển thị rác từ ViewHolder cũ!
  - **Bảo vệ Callback Coroutine**:
    - Trong mọi callback (`onProgress`, `onPartialPage`, `onSuccess`, `onFailure`):
      ```kotlin
      overlay.post {
          if (overlay.tag == imageUrl && imageView.tag == imageUrl &&
              FeatureFlags.mangaTranslation && ReadMangaConfig.mangaTranslationEnabled
          ) {
              overlay.showPage(page)
          }
      }
      ```
    - Nếu ViewHolder đã bị cuộn sang trang khác (`overlay.tag != imageUrl`), callback sẽ bị bỏ qua và KHÔNG BAO GIỜ vẽ nhầm lên trang mới!

## 3. Tiêu Chí Nghiệm Thu (Acceptance Criteria)
- [ ] Cuộn nhanh qua lại 10 trang manga trên Huawei Nova không bị văng chữ của trang khác vào trang hiện tại.
- [ ] Các trang đã dịch trong cache hiển thị ngay tức thì (0ms) khi cuộn tới.
- [ ] 100% bóng thoại trên trang hiện tại hiển thị đúng vị trí tương ứng.
