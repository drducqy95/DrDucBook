# Plan: Khắc Phục Triệt Để Lỗi Dịch Truyện Tranh, Tối Ưu Hóa Gói Model OCR MNN & Lỗi Giao Diện Manga Reader

Created: 2026-11-01T23:38:00+07:00
Updated: 2026-11-02T00:09:00+07:00
Milestone: P153
Status: 🟢 Done

---

## 1. Bối Cảnh & Vấn Đề Thực Tế (Từ Ảnh Chụp Thiết Bị Huawei & Yêu Cầu OCR)

Người dùng đã gửi ảnh chụp màn hình thực tế khi đọc truyện tranh (*Boku to Roboco / Meoroboco*) và yêu cầu:
*"Các model ocr của truyện tranh vẫn sử dụng ml kit, hãy kiểm tra các gói model ocr và tối ưu sử dụng"*.

1. **Hiểu lầm & Hạn chế về Gói Model OCR (Manga OCR Models)**:
   - UI trong `MangaTranslationOptionsSheet.kt` ghi nhãn `(ML Kit)` cho tiếng Nhật, tiếng Anh và tiếng Hàn, cùng chú thích *"chỉ ưu tiên cho tiếng Trung"*, làm người dùng lầm tưởng các ngôn ngữ khác không chạy được mô hình MNN ngoại tuyến.
   - Kho lưu trữ đã có sẵn `ppocr-default.zip` (6.62 MB MNN) hỗ trợ đa ngôn ngữ (18,707 ký tự gồm Kana Nhật, Kanji Trung, và đầy đủ Latin/Anh), và `ppocr-korean.zip` (3.85 MB MNN) cho tiếng Hàn nhưng chưa được nạp vào assets.
   - Ngược lại, file `ppocrv5-default.zip` (8.88 MB) là định dạng NCNN cũ (vBook 1.0.9) không tương thích với `libpaddleocr.so` (vBook 1.1.5 MNN), gây lãng phí dung lượng APK.
2. **Vỡ mảnh bóng thoại (Bubble Fragmentation)**:
   - OCR tách từng dòng. Thuật toán `belongsToSameBubble` kiểm tra ngặt nghèo `maxWidth / minWidth > 3.2f` và chỉ gom cụm tuần tự 1-pass theo reading order.
   - Kết quả: Một bóng thoại 4-5 dòng bị xé thành 3-4 hộp độc lập. Từng mảnh nhỏ bị gửi đi dịch riêng lẻ làm mất ngữ cảnh hoàn toàn (ví dụ: *"Một phần là do bọn họ"*, *"Vô cùng to lớn Tính linh hoạt Ordermaids"*).
3. **Hộp thoại chữ nhật đặc che khuất tranh & Viền đen thô kệch**:
   - `MangaTranslationOverlay` vẽ các hình chữ nhật bo góc màu trắng đặc kèm viền đen dày `Color.argb(160, 40, 40, 40)`.
   - Các hộp đè lên nhau, đè lên đầu và mặt nhân vật, che kín tranh vẽ và làm lộ chữ gốc tiếng Anh ở rìa.
4. **Chữ xếp dọc kỳ dị & Ngắt chữ xấu**:
   - Chữ bị ép vào các cột hẹp 1 từ/hàng: `Cái / Năm / Là / 20XX.` hoặc `CH / ÀO! / !`.
5. **UI rác đè lên tranh**:
   - Hộp trạng thái `"translating 12/22"` màu đen nằm chết cứng giữa trang truyện.
   - Thanh footer trang truyện và header trang trước đè lên khung tranh.
6. **Lỗi Crash Concurrency trong Native OCR MNN**:
   - `nativeDestroy` bị gọi đồng thời khi hủy coroutine mà không có lock đồng bộ, gây crash `libMNN.so (std::__ndk1::mutex::~mutex()+12)`.

---

## 2. Các Phase Thực Thi

| Phase | Tên Giai Đoạn | Mục Tiêu | Trạng Thái |
|---|---|---|---|
| **01** | [Offline MNN OCR Models Optimization & Multi-Script Activation](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-2335-manga-translation-and-ui-repair/phase-01-ocr-model-optimization.md) | Xóa 8.88MB NCNN rác, nạp MNN Hàn, kích hoạt 100% MNN ngoại tuyến cho Trung/Nhật/Anh/Hàn, sửa nhãn UI | ✅ Done |
| **02** | [Spatial 2D Bubble Clustering](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-2335-manga-translation-and-ui-repair/phase-01-spatial-bubble-clustering.md) | Gom cụm 2D theo khoảng cách và vùng bóng thoại, xóa bỏ phân mảnh | ✅ Done |
| **03** | [Smart Bubble Masking & Inpainting](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-2335-manga-translation-and-ui-repair/phase-02-smart-bubble-masking.md) | Xóa bỏ viền đen giả tạo, lấy mẫu màu nền tự nhiên, hỗ trợ text viền ngoài | ✅ Done |
| **04** | [Elliptical Layout & Manga Typography](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-2335-manga-translation-and-ui-repair/phase-03-elliptical-typography.md) | Tự động mở rộng tỷ lệ ngang, ngắt dòng hình elip, auto-fit font size | ✅ Done |
| **05** | [Reader UI Refinement & Cleanup](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-2335-manga-translation-and-ui-repair/phase-04-reader-ui-refinement.md) | Chuyển thanh tiến trình lên Top Bar, sửa footer padding, chống tràn trang | ✅ Done |
| **06** | [Native OCR Concurrency Hardening & Deploy](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-2335-manga-translation-and-ui-repair/phase-05-ocr-hardening-and-deploy.md) | Bảo vệ vòng đời Native Handle MNN bằng Mutex, đóng gói APK & test Huawei | ✅ Done |

---

## 3. Lệnh Nhanh
- Bắt đầu triển khai: `/code`
- Báo cáo và đồng bộ trạng thái: `/save-brain`
