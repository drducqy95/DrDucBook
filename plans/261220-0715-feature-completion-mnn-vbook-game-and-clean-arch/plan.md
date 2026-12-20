# Plan: Hoàn Thiện Tính Năng Lõi, MNN-LLM JNI, VBook Translator, Lưu Trữ Game & Khép Kín Clean Architecture (Zero-Violation)

- **Mã kế hoạch:** `261220-0715-feature-completion-mnn-vbook-game-and-clean-arch`
- **Milestone:** `P206` *(Tiếp nối thành quả Release `v1.0.56` của `P205`)*
- **Thời gian tạo:** `2026-12-20T07:15:00+07:00`
- **Trạng thái:** 🟡 `PLANNING_COMPLETE_AWAITING_CODE` (Chờ lệnh `/code phase-01`)
- **Quy mô mục tiêu:** `6` Phases (`52` tasks), `0` vi phạm Clean Architecture (`domain -> ui == 0`, `data -> ui == 0`), `100%` ABI 64-bit (`arm64-v8a`, `x86_64`) đạt `PT_LOAD >= 0x4000` (16 KB), Room Schema `v115 -> v116`

---

## 1. Tổng Quan & Quyết Định Kiến Trúc Đã Chốt (Confirmed Decisions)

1. **Sửa triệt để đường nóng Native Rust `text-rules` (`ReplaceRule` & `DictZip`):**
   - Khắc phục lỗi chạy kép trong `ContentProcessor.kt:236-243` (hiện đang bỏ qua `rustBatchResult` và chạy lại toàn bộ vòng lặp Kotlin mỗi khi có ≥1 rule khớp). Chuyển sang cơ chế **Compiled Pipeline Handle Cache** (`nativeCompileReplacePipeline`) trả về đồng thời văn bản đã thay thế + danh sách chỉ số rule khớp, chia đoạn (segmented spans) để chạy chung mượt mà với các rule `@js:` hoặc backreference `\1..\9`, đồng thời mở rộng cho khối HTML EPUB và tiêu đề chương.
   - Giữ sống cache LRU `DictZipReader` theo đường dẫn tệp trong `DictdManager` (thay vì đóng/mở mỗi lần tra 1 từ làm cache 4-chunk của Rust đạt 0% hit rate), bỏ mở `RandomAccessFile` thừa trên JVM khi đã có `rustHandle`, và sửa lỗi thiếu bước nhảy qua header `FNAME`/`FCOMMENT`/`FHCRC` của GZIP trong nhánh fallback Kotlin.
2. **Khép kín chuỗi Local AI MNN-LLM (`Qwen2.5-0.5B Story MNN` & `Spark-1.7B Story MNN`):**
   - Sửa lỗi văng `LocalAiCorruptedModelException` khi nhập tệp `.zip` MNN trong `AssetDeliveryImportRepository.kt`, đăng ký đầy đủ `SPARK_17B_STORY_MNN_ID` (`tokenizer.mtok`) vào `NlpModelRegistry.kt`, và sửa `NlpModelImporter.detectModelId` phân biệt chính xác gói MNN (`llm.mnn`) với gói ONNX (`model.onnx`).
   - Tích hợp C++ JNI runtime thật sự cho MNN Transformer LLM (`libmnn_llm_jni.so`, chuẩn 64-bit 16 KB page alignment trên cả `arm64-v8a` và `x86_64`, có `@Keep` cho R8) và nối vào `LocalAiEngineRepository` / `LocalAiTranslationRepository` để chạy dịch chương & suy luận ngoại tuyến tốc độ cao.
3. **Mở khóa hoàn chỉnh hệ sinh thái VBook `TRANSLATOR` Extension:**
   - Xây dựng `VbookTranslatorEngine` thực thi `translate.js` thông qua `VbookExecutor` sandbox, mở khóa cài đặt/cập nhật/gỡ cài đặt gói `.zip` loại `TRANSLATOR` trong `VbookImportRepository`, và tích hợp thành một provider dịch chính thức trong `ReaderContentMode`, `TranslationConfigScreen` và `TranslateChapterUseCase`.
4. **Hoàn thiện các tính năng UI / Reader / Theme / Network đang bỏ dở (`TODO`):**
   - Hỗ trợ đọc/đóng gói ảnh nền `content://` SAF URI trong `ThemeImportExport.kt`; bổ sung lưới chọn ảnh nền dựng sẵn từ `assets/bg/` trong `BgTextConfigSheet.kt`; hoàn thiện sheet **Trợ giúp Quy tắc Thay thế** tại `ReplaceRuleScreen.kt`; xử lý an toàn `CronetCoroutineInterceptor.waitForDone` và thông báo khóa `429 Retry-After` trên `modules/web/`.
5. **Hoàn thiện Module Game Tu Tiên với Lưu trữ Bền vững & Công tắc Cài đặt:**
   - Xây dựng bảng Room `game_save_slots` (Room `v115 -> v116` kèm projection nhẹ `GameSaveSlotSummary` không kéo blob `payloadJson`), hỗ trợ **Auto-Save** (sau mỗi lượt/đột phá/rời màn hình) và **Đa Slot Lưu Trữ + Luân Hồi giữ Đạo Quả**.
   - Bật `ENABLE_GAME_MODULE = true` trên cả Debug & Release, đồng thời thêm công tắc **Hiển thị Thế giới Tu Tiên trong Workspace** tại Cài đặt để người dùng tùy chọn bật/ẩn gọn gàng.
6. **Khép kín Clean Architecture (`0` Vi Phạm), Room Projections & Chuẩn hóa Compose MVI / Navigation 3:**
   - Đưa `domain -> ui` (`40 -> 0`) và `data -> ui` (`7 -> 0`) về **0 tuyệt đối** (kể cả 4 FQN inline đang lọt lưới regex), chuẩn hóa `ImmutableList`/`ImmutableSet`/`ImmutableMap` cho toàn bộ 22 `@Stable *UiState` còn lại, chuyển 8 Compose ViewModels khỏi `BaseViewModel`, gộp 15 `BaseComposeActivity` lẻ vào `MainNavGraph`, bổ sung Room Projections chống tràn `CursorWindow` 2 MB cho 6 nhóm DAO lớn, và tách an toàn lớp Delegate đầu tiên của các God classes lớn nhất.

---

## 2. Lộ Trình 6 Phases (Master Roadmap)

| Phase | Tên Giai Đoạn | File Chi Tiết | Số Tasks | Rủi Ro | Trạng Thái | Tiến Độ |
|---:|---|---|---:|---|---|---:|
| **01** | Tối Ưu Đường Nóng Native Rust `text-rules`, `DictZip` LRU & Build Guard | [phase-01](phase-01-rust-text-rules-hotpath-and-dictzip-lru.md) | 8 | Trung bình | ⬜ Pending | 0% |
| **02** | Khép Kín Local AI MNN-LLM (Import/Registry + C++ JNI Runtime 16KB) | [phase-02](phase-02-local-ai-mnn-llm-import-and-jni-runtime.md) | 9 | Cao | ⬜ Pending | 0% |
| **03** | Mở Khóa Hệ Sinh Thái VBook `TRANSLATOR` Extension End-to-End | [phase-03](phase-03-vbook-translator-extension-ecosystem.md) | 8 | Trung bình | ⬜ Pending | 0% |
| **04** | Hoàn Thiện Tính Năng Reader, Theme SAF, Replace Help, Cronet & Web Pairing UX | [phase-04](phase-04-reader-theme-replace-cronet-and-web-ux.md) | 8 | Thấp | ⬜ Pending | 0% |
| **05** | Lưu Trữ Bền Vững Module Game Tu Tiên (Room v116, Auto-Save, Multi-Slot & Toggle) | [phase-05](phase-05-cultivation-game-persistence-and-workspace-toggle.md) | 9 | Trung bình | ⬜ Pending | 0% |
| **06** | Khép Kín Clean Architecture (`0` Vi Phạm), Room Projections, Compose MVI & Tách God Classes | [phase-06](phase-06-zero-violation-clean-arch-room-projections-and-compose-mvi.md) | 10 | Trung bình | ⬜ Pending | 0% |

**Tổng cộng:** `52` tasks có cổng kiểm thử tự động (Unit Test + Secret Scan + 16 KB ELF Alignment + Linux CI Release).

---

## 3. Chỉ Số Nghiệm Thu Định Lượng (Acceptance KPIs)

- **Hiệu năng Native `text-rules`:** `0` lần chạy kép Kotlin sau khi Rust `ReplaceRule` đã khớp; tỉ lệ trúng cache `DictZipReader` trên các lần tra từ liên tiếp cùng từ điển đạt **>90%** (thay vì `0%`); JVM fallback đọc chính xác `.dict.dz` có header `FNAME`/`FCOMMENT`/`FHCRC`.
- **Local AI MNN-LLM:** Nhập thành công 100% gói `.zip` của `Qwen2.5-0.5B Story MNN` và `Spark-1.7B Story MNN` (không văng `LocalAiCorruptedModelException`); chạy dịch/suy luận ngoại tuyến thành công qua C++ JNI với thư viện `.so` đạt chuẩn `PT_LOAD >= 0x4000` (16 KB).
- **VBook `TRANSLATOR`:** `VbookImportRepository` đánh dấu `compatible = true`, cài đặt & thực thi thành công `translate.js`, chọn được trong chế độ dịch của trình đọc sách và `CompatibilityCorpusTest` pass 100% không còn `assertThrows(IOException)` cho `TRANSLATOR`.
- **Game Tu Tiên:** Thoát hẳn tiến trình (kill process) rồi mở lại vẫn khôi phục nguyên vẹn 100% nhân vật, cảnh giới, hành trang, bản đồ sương mù, NPC và Đạo Quả Luân Hồi; bật/ẩn mượt mà từ Cài đặt.
- **Kiến trúc & Độ ổn định UI:** `CleanArchitectureBoundaryTest` khóa cứng `domainToUi == 0`, `dataToUi == 0` (quét toàn file `\bio\.legado\.app\.ui\.`), `0` `*UiState` dùng `List`/`Set`/`Map` thô, `0` Compose ViewModel kế thừa `BaseViewModel`, giảm `15` `BaseComposeActivity` dư thừa trong `AndroidManifest.xml`, và `100%` bộ ~1.800+ unit tests xanh trên Linux CI.

---

## 4. Lệnh Điều Phối Nhanh (Quick Commands)
- Bắt đầu Phase 01: `/code phase-01`
- Xem task tiếp theo: `/next`
- Chạy kiểm thử: `/test`
- Lưu trạng thái dài hạn: `/save-brain`
