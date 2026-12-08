# Plan: Khắc Phục Lỗi Nạp Bộ Từ Điển QT & Tối Ưu Triệt Để Ngữ Pháp "Của" Theo Chuẩn Vbook (Milestone P160)

Created: 2026-11-02T18:16:00+07:00
Status: 🟡 In Progress / Planning

---

## 1. Bối Cảnh & Nguyên Nhân Gốc Rễ

### 1.1. Lỗi Nạp & Kích Hoạt Bộ Từ Điển 41MB
1. Tệp `qt2025-terms.qtdict` (840,878 từ vựng) đã được tải và giải nén thành công vào `files/external_assets/qt_dicts/qt2025/`.
2. `QuickTranslationRepository` là Koin Singleton:
   - `detectedPackVersion` bị freeze bởi `by lazy` ngay lúc app khởi động khi chưa có tệp, gán chết `QT2020_PACK_VERSION`.
   - `currentToken` lấy từ `externalPackStore?.versionToken()` (chỉ đọc thư mục cũ `quick_dictionary_packs`) luôn bằng `"none"`, khiến `cachedPack` không bao giờ invalidate để nạp gói mới từ `external_assets`.
3. Bị dính cache đĩa cũ:
   - Dịch UI đọc từ `files/translations/dynamic_ui/`.
   - Dịch chương đọc từ cache SDCard `.vi.quick_translator.nb`.
   - Do token pack version không đổi, app luôn hit cache đĩa cũ chứa text tiếng Hán rời rạc từ trước khi tải từ điển.

### 1.2. Lỗi Ngữ Pháp "Của" (Attributive De / Zhi)
1. Quy tắc template gốc `{0}的{1}` được gán cố định là `"{1} của {0}"`.
2. Khi `renderAttributiveDe` không phân tích được POS (hoặc khi từ điển chưa nạp), nó fallback về chuỗi gán cứng này, tạo ra các câu văn ngô nghê chứa đầy chữ "của":
   - Cụm thời gian: `吹动丧幡的同时` -> `của đồng thời`
   - Cụm vị trí: `府内的气氛` -> `bầu không khí của trong phủ`
   - Mệnh đề định ngữ: `装有衣冠的十三具棺椁` -> `quan quách của trang hữu y quan`
   - Tính từ định ngữ: `冷冽的目光` -> `lạnh lẽo của ánh mắt`
3. Trong khi đó, chuẩn Vbook và QuickTranslator cổ điển phân tách rạch ròi:
   - `[Adj] + 的 + [Noun] -> [Noun] [Adj]` (Tuyệt đối không có "của").
   - `[Verb] + 的 + [Noun] -> [Noun] [Verb]` (Tuyệt đối không có "của").
   - `[Clause] + 的 + 同时 / 时候 / 之际 -> Khi / Trong lúc / Đồng thời khi [Clause]`.
   - Chỉ duy nhất `[Person/Name/Pronoun] + 的 + [Noun]` mới cho phép sinh chữ "của".

---

## 2. Các Phân Kỳ Triển Khai (Phases)

| Phase | Tên Giai Đoạn | Mục Tiêu & Công Việc Trọng Tâm | Trạng Thái |
| :--- | :--- | :--- | :---: |
| **P160-01** | **Dynamic Reload & Invalidation Cho QuickTranslation** | - Sửa `QuickTranslationRepository`: Dynamic version token dựa trên `lastModified` của `qt2025-terms.qtdict`.<br/>- Bổ sung hàm `reloadPack()` xóa `cachedPack` và nạp lại ngay lập tức.<br/>- Khi tải xong trong `HuggingFaceAssetRepository`, gọi reload và xóa cache UI. | ⬜ PENDING |
| **P160-02** | **Cải Tiến Thuật Toán Đảo Ngữ "Của" Chuẩn Vbook** | - Thêm luật ưu tiên cao cho `{0}的同时`, `{0}的时候`, `{0}之际`, `{0}之中`, `{0}之间`, `{0}之一`.<br/>- Sửa `renderAttributiveDe`: Bỏ fallback `{1} của {0}`, thay bằng `{1} {0}` khi vế trái là Tính từ/Động từ/Vị trí.<br/>- Chỉ giữ "của" cho quan hệ sở hữu thực sự. | ⬜ PENDING |
| **P160-03** | **Cơ Chế Dọn Dẹp Cache Cũ & Đồng Bộ Dịch** | - Tự động xóa cache dịch cũ khi phát hiện gói QT2025 được kích hoạt.<br/>- Thêm nút/hàm xóa cache chương và dịch lại trong reader. | ⬜ PENDING |
| **P160-04** | **Unit Test Đảm Bảo Chất Lượng Ngữ Pháp** | - Viết unit test kiểm tra toàn bộ các mẫu câu: `冷冽的目光`, `体内的真气`, `吹动丧幡的同时`, `装有衣冠的十三具棺椁`, `府内的气氛`, `皇帝的口谕`. | ⬜ PENDING |
| **P160-05** | **Build APK Debug & Nghiệm Thu Trên Emulator** | - Build APK Debug mới.<br/>- Cài lên `emulator-5554`, mở lại sách `斩佞，镇北，王天下！` để xác nhận chương 0, 1 được dịch trơn tru và ngữ pháp tự nhiên. | ⬜ PENDING |
