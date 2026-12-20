# Phase 03: Mở Khóa Hệ Sinh Thái VBook `TRANSLATOR` Extension End-to-End

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** Phase 01

## 1. Mục Tiêu (Objective)
Hoàn thiện loại plugin cuối cùng còn chưa được hỗ trợ trong hệ sinh thái VBook — **`VbookPluginKind.TRANSLATOR`** (`translate.js`). Cho phép người dùng cài đặt từ kho extension (registry) hoặc tệp `.zip` cục bộ, cấu hình plugin dịch đang chọn, và sử dụng trực tiếp để dịch chương truyện / đoạn văn trong Trình đọc sách thông qua hộp cát `VbookExecutor` an toàn.

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [ ] Xây dựng `VbookTranslatorEngine` (tương đồng kiến trúc với `VbookTtsEngine`):
  - Cài đặt nguyên tử (`importPlugin(context, uri)`), kiểm tra `declaredKind == VbookPluginKind.TRANSLATOR` và sự tồn tại của script `translate` trong `plugin.json` (`script.translate` hoặc `translate.js`).
  - Liệt kê tất cả plugin dịch đã cài (`listInstalledPlugins(context)`), xóa plugin (`removePlugin(context, pluginId)`), và thực thi dịch `translate(context, pluginId, text, fromLang, toLang)` qua `VbookExecutor`.
  - Xử lý linh hoạt các chữ ký hàm `execute` phổ biến của VBook Translator (`execute(text, from, to)`, `execute(text, to)`, `execute(text)`) và chuẩn phản hồi `Response.success(translatedString | { text/translation })`.
- [ ] Mở khóa `VbookPluginKind.TRANSLATOR` trong `VbookImportRepository.kt`:
  - Gỡ khỏi tập chặn `compatible = false` (dòng 152–154), tính đúng `VbookImportAction` (`INSTALL` / `UPDATE` / `SKIP_SAME` / `DOWNGRADE_WARNING`) dựa trên thư mục `vbook_plugins/<id>`, và gọi `VbookTranslatorEngine.importPlugin(...)` khi cài đặt.
  - Hỗ trợ nhập tệp `.zip` VBook `TRANSLATOR` từ màn hình nhập thủ công (`VbookImportViewModel` / `BookSourceActivity` / `OnLineImport`).
- [ ] Tích hợp vào đường ống dịch thuật của ứng dụng:
  - Thêm hằng `TranslationConstants.PROVIDER_VBOOK_TRANSLATOR` và chế độ `ReaderContentMode.VBOOK_TRANSLATOR` (hoặc chọn plugin VBook trong Cài đặt Dịch thuật & menu Chế độ dịch khi có ≥1 plugin `TRANSLATOR` được cài).
  - Ràng buộc `ReaderTranslationCacheIdentity` theo `(provider = "vbook:$pluginId", targetLanguage)` để khi đổi giữa các plugin VBook khác nhau không bị lẫn cache bản dịch cũ.
  - Nối vào `TranslateChapterUseCase` (chia chunk an toàn theo dòng/đoạn để không vượt timeout JS 60s, kèm áp dụng từ điển Story Memory / QuickDictionary hậu kỳ nếu người dùng bật).

### Non-Functional
- [ ] Bảo mật Sandbox: Kế thừa nguyên vẹn `SafeContext` (timeout 60s, chặn SSRF mạng nội bộ `PublicOnlyDns`, giới hạn `sleep <= 2000ms`) của `VbookExecutor`.
- [ ] Không làm thay đổi hành vi của các nguồn `TEXT`, `COMIC`, `AUDIOBOOK`, `VIDEO` và `TTS` hiện có.

## 3. Các Bước Triển Khai (Implementation Steps)
1. [ ] Tạo `app/src/main/java/io/legado/app/help/vbook/VbookTranslatorEngine.kt`:
   - Định nghĩa model `InstalledVbookTranslator(val pluginId: String, val name: String, val author: String, val version: Int, val source: String, val description: String, val scriptName: String)`.
   - Cài đặt `importPlugin`, `listInstalled`, `removePlugin`, `translateText` và giải mã JSON `{"code": 0, "data": ...}` từ `VbookExecutor`.
2. [ ] Cập nhật `VbookImportRepository.kt` (dòng 101–170):
   - Nhánh `item.declaredKind == VbookPluginKind.TRANSLATOR` dùng `VbookTranslatorEngine.importPlugin(...)` + lưu `VbookPluginAliasStore.record(...)`, tính `VbookImportAction` theo `pluginDirectory`, và đặt `compatible = true`.
3. [ ] Cập nhật luồng nhập tệp `.zip` cục bộ (`VbookPluginImporter` / `BookSourceActivity` / `AiToolRepository.install_vbook_plugin`):
   - Khi người dùng chọn tệp `.zip` là plugin `TTS` hoặc `TRANSLATOR`, tự động điều hướng sang `VbookTtsEngine.importPlugin` / `VbookTranslatorEngine.importPlugin` và thông báo cài đặt thành công thay vì ném lỗi `"không phải nguồn đọc sách"`.
4. [ ] Mở rộng `TranslationConstants.kt` & `ReaderContentMode.kt`:
   - Thêm `PROVIDER_VBOOK_TRANSLATOR = "vbook_translator"` và `ReaderContentMode.VBOOK_TRANSLATOR` (cập nhật đầy đủ `when` exhaustive trên `ReaderContentMode`).
5. [ ] Mở rộng cấu hình dịch (`TranslationConfig` / `TranslationConfigScreen.kt` / `TranslationConfigViewModel.kt`):
   - Hiển thị danh sách các VBook Translator plugins đã cài, cho phép chọn plugin mặc định, nhập thêm `.zip` plugin dịch, kiểm thử dịch nhanh 1 câu mẫu và xóa plugin.
6. [ ] Nối `VbookTranslatorEngine` vào `TranslateChapterUseCase.kt` và `BatchTranslationViewModel` (nếu chọn provider VBook):
   - Chia đoạn thông minh (~1.500–2.500 ký tự/lần gọi theo ranh giới dòng `\n`), bảo toàn cấu trúc dòng cho `alignedParagraphMapping`.
7. [ ] Cập nhật menu chọn chế độ dịch trong Reader (`ReadBookMenuBar` / sheet Dịch thuật): hiển thị tùy chọn VBook Translator (kèm tên plugin đang chọn) khi có plugin cài đặt.
8. [ ] Cập nhật `CompatibilityCorpusTest.kt` và thêm `VbookTranslatorEngineTest.kt` kiểm thử trọn vòng đời import → list → translate → cache key → remove.

## 4. Danh Sách Tệp Tạo Mới / Chỉnh Sửa (Files to Create/Modify)
- `app/src/main/java/io/legado/app/help/vbook/VbookTranslatorEngine.kt` — Động cơ quản lý & thực thi VBook Translator plugin
- `app/src/main/java/io/legado/app/data/repository/vbook/VbookImportRepository.kt` — Mở khóa cài đặt/cập nhật `VbookPluginKind.TRANSLATOR`
- `app/src/main/java/io/legado/app/domain/model/TranslationConstants.kt` & `ReaderContentMode.kt` — Khai báo provider & chế độ đọc
- `app/src/main/java/io/legado/app/domain/usecase/TranslateChapterUseCase.kt` — Nhánh dịch chương bằng VBook Translator
- `app/src/main/java/io/legado/app/ui/config/translation/TranslationConfigScreen.kt` (& ViewModel/Contract) — UI chọn/nhập/xóa/test plugin VBook Translator
- `app/src/main/java/io/legado/app/ui/book/read/` — Hiển thị chế độ dịch VBook Translator trong trình đọc
- `app/src/test/java/io/legado/app/compat/CompatibilityCorpusTest.kt` & `app/src/test/java/io/legado/app/help/vbook/VbookTranslatorEngineTest.kt` — Unit & corpus compatibility tests

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Fixture `compat/vbook/plugins/translator` nhập thành công qua `VbookTranslatorEngine.importPlugin`, `listInstalled` trả về đúng metadata, và `translateText` trả về `"Compatibility translation"`.
- [ ] `VbookImportRepository` preview cho registry item loại `TRANSLATOR` trả về `compatible = true` và `action = VbookImportAction.INSTALL`.
- [ ] `ReaderContentModeTest` và `CompatibilityCorpusTest` pass 100%.

---
Next Phase: [phase-04-reader-theme-replace-cronet-and-web-ux.md](phase-04-reader-theme-replace-cronet-and-web-ux.md)
