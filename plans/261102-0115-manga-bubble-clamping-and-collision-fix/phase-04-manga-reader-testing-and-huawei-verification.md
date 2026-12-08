# Phase 04: Kiểm Thử Chuyên Sâu Truyện Tranh & Đóng Gói Xác Minh Huawei

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## 1. Mục Tiêu
- Kiểm chứng toàn diện các cải tiến về vòng đời ViewHolder, font fitting và collision separation.
- Đảm bảo 100% không còn hiện tượng lệch bóng thoại, văng chữ ra ngoài panel, hoặc đè chữ lên nhau.
- Biên dịch APK Debug và kiểm thử trực tiếp trên thiết bị thực tế Huawei Nova (`2FK0224429001286`).

## 2. Requirements

### Functional
- [ ] Không có bóng thoại nào bị bỏ sót hoặc hiển thị nội dung của trang khác.
- [ ] Mọi câu dịch dài (như câu 65 ký tự trong Ruridragon trang 11) được ngắt dòng nhiều hàng (multiline) nằm gọn trong bóng thoại.
- [ ] Hai bóng thoại sát nhau (như trong Ruridragon trang 10) hiển thị chữ tách biệt rõ ràng, không giao thoa đè nét.
- [ ] Không có dòng chữ nào bị vẽ ra ngoài lề trái hoặc vượt qua khung tranh.

### Non-Functional
- [ ] Rendering 60fps mượt mà khi cuộn liên tục (Webtoon scroll) trên màn hình 120Hz của Huawei Nova.
- [ ] Cache-First tức thì (0ms) khi lướt lại các trang đã dịch trước đó.

## 3. Implementation Steps
1. [ ] **Unit Tests**:
   - Viết test trong `app/src/test/java/io/legado/app/ui/book/read/manga/`:
     - Test `fitLines`: Đưa vào câu tiếng Việt 65 ký tự với box nhỏ ($179 \times 160$), khẳng định kết quả trả về `lines.size > 1` và mọi dòng có `textPaint.measureText(line) <= availableWidth`.
     - Test `AABB Collision`: Đưa vào 2 box giao cắt, khẳng định sau khi resolve thì khoảng cách tâm và vùng chữ không giao thoa.
     - Test `clampToBounds`: Đưa vào box có `left = -50`, khẳng định sau khi clamp thì `left >= 0`.
2. [ ] **Build & Deploy**:
   - Chạy lệnh biên dịch: `.\gradlew.bat assembleAppDebug`
   - Cài đặt APK: `adb -s 2FK0224429001286 install -r app/build/outputs/apk/app/debug/app-app-arm64-v8a-debug.apk`
3. [ ] **Kiểm thử Runtime trên thiết bị**:
   - Mở truyện *Ruridragon* Chapter 1, lướt qua các trang 3, 10, 11, 14.
   - Mở truyện *Boku to Roboco* Chapter 1, lướt qua các trang 3, 6, 9.
   - Đối chiếu trực tiếp 1-1 với 7 ảnh lỗi ban đầu.

## 4. Files to Create/Modify
- `app/src/test/java/io/legado/app/ui/book/read/manga/MangaOverlayFittingTest.kt` (Create)
- `all_global_errors.jsonl` (Cập nhật kết quả fix)
- `project_progress.json` (Cập nhật trạng thái)

## 5. Test Criteria
- [ ] 100% Unit tests pass.
- [ ] Build APK thành công không cảnh báo lỗi compile.
- [ ] Màn hình đọc manga hiển thị mỹ thuật chuẩn xác, không còn bất kỳ lỗi nào trong 7 ảnh đối chiếu.
