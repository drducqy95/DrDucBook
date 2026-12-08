# Master Plan - Milestone P154: Khắc Phục Toàn Diện Lỗi Manga Bubble Lifecycle, Sửa Bug FitLines Tràn Viền & Chống Va Chạm Chồng Chéo Bóng Thoại

Created: 2026-11-02T01:25:00+07:00
Status: 🟡 In Progress (Phase 1: Planning)

## 1. Bối Cảnh & Vấn Đề Cốt Lõi (100% Manga)
Dựa trên phân tích 7 ảnh chụp màn hình manga thực tế (*Boku to Roboco* và *Ruridragon*) trên thiết bị Huawei Nova (`2FK0224429001286`) cùng dữ liệu cache JSON:
1. **Bỏ sót & Lệch bóng thoại (Missed & Desynced Bubbles)**:
   - Bong bóng của trang trước (Trang 13) bị vẽ đè lên trang sau (Trang 14), trong khi Trang 14 bị rỗng hoặc mất chữ tiếng Việt, lộ nguyên văn tiếng Anh gốc (như `"BECAUSE YOUR DAD'S A DRAGON"` và `"YOU'RE HALF HUMAN, HALF DRAGON"`).
2. **Bug `fitLines` văng chữ ra ngoài màn hình (Single-line Overflow)**:
   - Dòng chữ `"Hắn không bao giờ nghĩ chúng sẽ mọc nhanh như vậy chỉ sau một đêm."` (65 ký tự) và `"Chúng lập tức trở thành hiện tượng toàn cầu."` bị vẽ thành 1 dòng duy nhất dài hàng nghìn pixel, văng ra tận mép trái panel và cắt cụt chữ.
3. **Va chạm & chồng chéo bóng thoại (Bubble Collision)**:
   - Hai bóng thoại nằm sát nhau bị hai câu dịch vẽ đè trực tiếp lên nhau gây lem luốc, nhòe nét chữ (như trong Ruridragon trang 10).
4. **Font chữ không co giãn linh hoạt (Rigid Typography)**:
   - Khi text dài không tự hạ size xuống mức an toàn mà bị vỡ khung, rớt chữ ra khỏi mask bóng thoại.

---

## 2. Nguyên Nhân Kỹ Thuật Đã Xác Minh (Root Causes)

| Vấn đề | Vị trí Code | Nguyên nhân cốt lõi |
|---|---|---|
| **Lệch Overlay & Mất bóng thoại** | `MangaAdapter.kt`<br>`MangaTranslationOverlayController.kt` | Khi RecyclerView tái sử dụng `PageViewHolder`, `onViewRecycled` KHÔNG reset `overlay.clearPage()`. `overlay` cũ vẫn giữ dữ liệu của trang trước. Khi coroutine dịch trang cũ xong, nó vẽ nhầm lên ViewHolder của trang mới. Ngoài ra `onImageReady` không hiển thị ngay cache từ `pages[imageUrl]`. |
| **Chữ văng ra ngoài khung tranh** | `MangaTranslationOverlay.kt:fitLines` | Biến `best` được khởi tạo bằng `listOf(text)`. Khi câu dài không thể thỏa mãn `lines.size * textPaint.fontSpacing <= height` ở cả 8 bước binary search, `best` KHÔNG được cập nhật và trả về nguyên 1 dòng chứa toàn bộ câu 65 ký tự, vẽ với `textAlign = CENTER` xé toạc màn hình. |
| **Bounding Box tràn viền trang** | `MangaTranslationOverlay.kt:drawTranslation` | Các phép tính `bLeft -= expandX` và `bLeft - padX` không có giới hạn `clampToBounds` vào `[0, page.width]`, khiến `bLeft` bị âm. |
| **Chồng chéo 2 bóng thoại liền kề** | `MangaTranslationOverlay.kt:onDraw` | Các bóng thoại được vẽ độc lập, không có bước AABB Collision Detection & Separation để điều chỉnh tâm vẽ hoặc giới hạn vùng phủ mask của nhau. |

---

## 3. Lộ Trình Triển Khai (4 Phase Chuyên Sâu Truyện Tranh)

```mermaid
flowchart TD
    P1["Phase 01: Chuẩn Hóa Vòng Đời ViewHolder & Gắn Tag Overlay 1-1"] --> P2["Phase 02: Đại Tu fitLines & Multi-tier Adaptive Typography"]
    P2 --> P3["Phase 03: Boundary Clamping & AABB Bubble Collision Separation"]
    P3 --> P4["Phase 04: Kiểm Thử Chuyên Sâu Truyện Tranh & Đóng Gói Xác Minh Huawei"]
```

| Phase | Tên Phase | Trạng thái | Tiến độ |
|---|---|---|---|
| 01 | [Chuẩn Hóa Vòng Đời ViewHolder & Gắn Tag Overlay 1-1](phase-01-viewholder-lifecycle-and-overlay-binding.md) | ⬜ Pending | 0% |
| 02 | [Đại Tu fitLines & Multi-tier Adaptive Typography](phase-02-adaptive-typography-and-fitlines-repair.md) | ⬜ Pending | 0% |
| 03 | [Boundary Clamping & AABB Bubble Collision Separation](phase-03-bounding-box-clamping-and-collision-separation.md) | ⬜ Pending | 0% |
| 04 | [Kiểm Thử Chuyên Sâu Truyện Tranh & Đóng Gói Xác Minh Huawei](phase-04-manga-reader-testing-and-huawei-verification.md) | ⬜ Pending | 0% |

---

## 4. Chi Tiết Từng Phase

### [Phase 01: Chuẩn Hóa Vòng Đời ViewHolder & Gắn Tag Overlay 1-1](phase-01-viewholder-lifecycle-and-overlay-binding.md)
- Bổ sung `onViewRecycled` trong `MangaAdapter.kt`: Gọi `overlay.clearPage()` và hủy job đang gắn với ViewHolder.
- Gắn `overlay.tag = imageUrl` và `imageView.tag = imageUrl`. Bất kỳ callback cập nhật nào cũng phải kiểm tra `if (overlay.tag == imageUrl && imageView.tag == imageUrl)`.
- Tối ưu hóa Cache-First tức thì trong `onImageReady`: Nếu `pages[imageUrl]` đã có sẵn trong memory/disk cache, lập tức gọi `overlay.showPage(cachedPage)` ngay trên main thread trong 0ms khi cuộn qua lại.

### [Phase 02: Đại Tu fitLines & Multi-tier Adaptive Typography](phase-02-adaptive-typography-and-fitlines-repair.md)
- Viết lại hàm `fitLines`:
  - Khởi tạo `best = wrapElliptical(text, width)` ở cỡ chữ nhỏ nhất an toàn (`minSize`), tuyệt đối KHÔNG khởi tạo bằng `listOf(text)`.
  - Multi-tier Downscale: Nếu text vẫn tràn chiều cao ở `minSize`, tự động hạ font theo tỷ lệ diện tích xuống mức đọc được tối thiểu (tối thiểu 8sp–10sp tương đương trong image pixel space).
  - Đảm bảo 100% mọi câu dù dài bao nhiêu cũng được ngắt dòng nhiều hàng (multiline) khớp bên trong bóng thoại.

### [Phase 03: Boundary Clamping & AABB Bubble Collision Separation](phase-03-bounding-box-clamping-and-collision-separation.md)
- Bổ sung giới hạn `RectF.clamp(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat())` cho mọi `bubbleRect`.
- Thêm bước tiền xử lý va chạm trước khi vẽ:
  - Quét danh sách `translations` theo tọa độ 2D.
  - Nếu 2 bóng thoại $A$ và $B$ có AABB chồng lấn (Intersection), thực hiện tách biên (Push separation / Margin shrink) theo trục khoảng cách ngắn nhất để vùng chữ không bị đè lên nhau.
  - Sử dụng `canvas.clipRect(bubbleRect)` khi vẽ chữ trong từng bóng thoại để loại trừ hoàn toàn việc chữ văng ra ngoài khung tranh.

### [Phase 04: Kiểm Thử Chuyên Sâu Truyện Tranh & Đóng Gói Xác Minh Huawei](phase-04-manga-reader-testing-and-huawei-verification.md)
- Viết unit tests kiểm chứng:
  - Test case cho câu dài 65+ ký tự không bị single-line overflow.
  - Test case cho 2 bubble gần nhau không bị overlap chữ.
  - Test case cho bubble sát mép không bị âm tọa độ.
- Biên dịch APK Debug: `.\gradlew.bat assembleAppDebug`.
- Cài đặt lên thiết bị Huawei Nova (`2FK0224429001286`) và kiểm chứng trực tiếp trên các trang truyện *Ruridragon* (Trang 3, 10, 11, 14) và *Boku to Roboco* (Trang 3, 6, 9).

---

## 5. Quick Commands
- Bắt đầu Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu context dài hạn: `/save-brain`
