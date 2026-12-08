# Plan: Khắc Phục & Nâng Cấp Tính Năng Tra Từ Điển và Đọc Song Ngữ (Bilingual & Dictionary Engine)

Created: 2026-11-06T05:50:00+07:00
Status: 🟡 In Progress
Target Device: Huawei Nova 12 SE (HBN-LX9, Android 14 / HarmonyOS 4.2)
Package: `com.drducbook.app.debug` (Application ID: `io.legato.kazusa.debug`)

## Overview
Qua kiểm tra sâu toàn bộ mã nguồn của hệ thống hiển thị văn bản, xử lý dịch thuật và từ điển, phát hiện 4 nguyên nhân cốt lõi khiến tính năng Tra từ và Song ngữ không hoạt động hoặc không có kết quả:

1. **Lỗi thẻ HTML trong `BilingualContentHelper.kt:22-66`**: Hàm `buildInterlinearBilingualHtml()` mở thẻ `<usehtml>` nhưng **hoàn toàn quên đóng thẻ `</usehtml>`**. Do thiếu thẻ đóng, `AppPattern.useHtmlRegex` không nhận diện được khối HTML, khiến `ContentProcessor` xử lý như văn bản thuần bị lỗi. Tiếp đó `TextChapterLayout.kt:442` cắt ngắn nội dung tại thẻ `<` cuối cùng (`text.substring(9, text.lastIndexOf("<"))`), dẫn đến mất trắng/vỡ bố cục chương sách khi bật Song ngữ.
2. **Cơ chế kích hoạt Song ngữ bị ẩn và phụ thuộc dịch thuật**: Song ngữ chỉ hoạt động khi `resolved != originalContent` (đã có bản dịch Quick Translator/AI/Google/HanViet). Khi đọc sách đã dịch sẵn (như file EPUB tiếng Việt `Cổ Chân Nhân` hay `Hàng Xóm Của Tôi Là Yêu Quái`), `resolved == originalContent` nên Song ngữ không kích hoạt. Đồng thời nút bật/tắt Song ngữ bị ẩn sâu trong sheet con `TranslationProgressSheet`, người dùng khó tiếp cận.
3. **Tra từ điển (`DictSheet`) rỗng vì thiếu dữ liệu**:
   - `DictdManager` tìm file offline `.dict/.index` trên máy nhưng thư mục `files/dict/` và `Download/Dict` rỗng, không có dữ liệu từ điển offline.
   - `dictRules.json` chỉ có 2 quy tắc từ điển tiếng Trung/Anh cổ điển (Baidu Hanyu và Dict.cn), hoàn toàn không có quy tắc từ điển tiếng Việt (Soha, VDict, Hán Việt Thiều Chửu, Wiktionary Tiếng Việt). Khi tra từ tiếng Việt hoặc Hán Việt, Baidu trả về lỗi 404 hoặc không có kết quả.
   - Khi tra từ tiếng Việt, `HanVietCharacterHelper` bỏ qua vì không phải ký tự Unicode Hán (0x4E00..0x9FFF), và `quickTranslationGateway.translate` cũng không dịch được từ nguồn tiếng Việt.
4. **Sửa từ điển nhanh (`R.id.menu_quick_dictionary`) xóa trắng từ khi chọn tiếng Việt**: Trong `ReadBookViewModel.kt:6701`, nếu từ được bôi đen không chứa ký tự Hán (`any { it.code in 0x3400..0x9FFF }`), biến `raw` bị gán về chuỗi rỗng `""`, làm vô hiệu hóa popup thêm từ điển nhanh trong trình đọc sách.

---

## Tech Stack
- Frontend/UI: Jetpack Compose Material 3, `DictSheet.kt`, `QuickDictionarySheet.kt`, `TextActionSelectionMenu.kt`, `ReadBookMenuBar.kt`, `TranslationProgressSheet.kt`
- Engine: `BilingualContentHelper.kt`, `ContentProcessor.kt`, `TextChapterLayout.kt`, `DictdManager.kt`, `HanVietCharacterHelper.kt`
- Dữ liệu & Lưu trữ: Room DB (`dictRules`), Assets (`defaultData/dictRules.json`), QuickDictionaryGateway
- Koin ViewModels: `DictViewModel`, `ReadBookViewModel`, `QuickDictionaryEditorViewModel`

---

## Phases

| Phase | Tên Giai Đoạn | Trạng Thái | Tiến Độ |
|---|---|---|---|
| 01 | Sửa Lỗi Engine Song Ngữ Liên Dòng (`BilingualContentHelper`, `ContentProcessor`, `TextChapterLayout`) | ⬜ Pending | 0% |
| 02 | Bổ Sung Quy Tắc Từ Điển Mặc Định & Hỗ Trợ Tra Từ Tiếng Việt/Hán Việt (`dictRules.json`, `DictViewModel`) | ⬜ Pending | 0% |
| 03 | Khắc Phục Quick Dictionary Selection Khi Tra/Sửa Từ Tiếng Việt & Tiếng Trung (`ReadBookViewModel`) | ⬜ Pending | 0% |
| 04 | Tích Hợp Nút Bật/Tắt Song Ngữ & Tra Từ Nhanh Trực Quan Trên Menu Reader (`ReadBookMenuBar`) | ⬜ Pending | 0% |
| 05 | Unit Tests, Build APK Debug & Xác Thực Runtime Trên Huawei Nova 12 SE | ⬜ Pending | 0% |

---

## Quick Commands
- Bắt đầu Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ: `/save-brain`
