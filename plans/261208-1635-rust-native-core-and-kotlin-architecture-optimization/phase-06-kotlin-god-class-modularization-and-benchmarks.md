# Phase 06: Tái Cấu Trúc God Classes Kotlin & Benchmark Toàn Diện

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** [Phase 02](phase-02-crypto-media-pow-native.md), [Phase 03](phase-03-audio-dsp-tts-tokenizers.md), [Phase 04](phase-04-quick-translator-rust-engine.md), [Phase 05](phase-05-dictzip-and-replace-rules-dfa.md)
- **Mức độ rủi ro:** Thấp (Pure Kotlin Refactor theo chuẩn `/trinity-refactor` — Zero Behavior Change, không chạm logic nghiệp vụ đã ổn định)

## 1. Mục Tiêu (Objective)
1. **Giải phẫu các God Classes Kotlin khổng lồ** (những thành phần thuộc tầng UI/Android/Orchestration được xác định **giữ lại Kotlin, không chuyển Rust**) thành các thành phần đơn nhiệm (Single Responsibility) tuân thủ nghiêm ngặt Clean Architecture & MVI/UDF trong `AGENTS.md`, giúp giảm thời gian biên dịch incremental KSP/Kotlin và dễ bảo trì lâu dài.
2. **Thực hiện cổng kiểm định Release & Đo đạc hiệu năng định lượng đầu-cuối (End-to-End Verification & Benchmark Gate):** Xác thực APK Release sau khi bật R8/ProGuard, kiểm tra chuẩn 16 KB page size trên toàn bộ `.so`, kiểm kê ngân sách dung lượng APK và lập báo cáo so sánh Before/After.

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### A. Tái Cấu Trúc God Classes Kotlin (Zero Behavior Change)
- [ ] **1. Phân tách `QuickTranslationRepository.kt` (hiện 5.372 dòng / 230,7 KB) → gói `data/repository/quicktranslation/`:**
  - `QuickTranslationRepository.kt` (< 450 dòng): Facade triển khai `QuickTranslationGateway`, điều phối giữa `DrDucNativeBridge` (`qt-engine`) và nhánh fallback Kotlin.
  - `QuickPackModels.kt`: `QuickPack`, `CatalogPack`, `Term`, `TermMatch`, `TermSourceQuality`, `CandidateKind`, `TermPos`.
  - `MappedQtDictLookup.kt`: `MappedTermLookup` (`QTDCT001`), `FastTermMapLookup`, `CompositeTermLookup` (dùng cho nhánh fallback & reference test).
  - `LuatNhanTemplateEngine.kt`: `SourceTemplate`, `TemplatePart`, `LeadingSlotTemplateIndex`, `RuntimeMatchIndex`.
  - `QuickTranslationPostProcessors.kt`: `QuickTranslationGrammarPolish`, `QuickTranslationTextPostProcessor`, `StatefulSentenceCapitalizer`, `ProtectedText`.
- [ ] **2. Tách các Coordinator chuyên trách khỏi `ReadBookViewModel.kt` (hiện 386,3 KB):**
  - Giữ nguyên 100% public contract (`ReadBookContract.kt`, `@Stable` `UiState`, `Intent`, `Effect`, Koin DI `appModule.kt`).
  - Tách các cụm xử lý độc lập thành helper/coordinator nội bộ trong `ui/book/read/coordinator/`:
    - `ReadBookTranslationCoordinator.kt` (điều phối dịch chương, song ngữ, prefetch dịch ngầm).
    - `ReadBookMediaTtsCoordinator.kt` (điều phối đọc to TTS, auto-cache sách nói).
    - `ReadBookEntityWikiCoordinator.kt` (điều phối phân tích NER/Wiki thực thể trong lúc đọc).
- [ ] **3. Tách module theo nhóm công cụ cho `AiToolRepository.kt` (hiện 202,0 KB) & `TranslateChapterUseCase.kt` (hiện 177,1 KB):**
  - Tách các handler công cụ AI (`AiToolRepository`) theo miền chức năng (Bookshelf/Search tools, Translation/Glossary tools, Source/Rule tools) mà không đổi tên hàm hay JSON schema của AI Router.
  - Tách logic gom chunk, khôi phục định dạng song ngữ và quản lý cache chương trong `TranslateChapterUseCase` thành các collaborator nhỏ gọn, dễ test độc lập.
- [ ] **4. Tách helper dàn trang cho `TextChapterLayout.kt` (hiện 1.963 dòng / 79,3 KB — giữ 100% trên Kotlin/Android):**
  - Giữ toàn bộ lời gọi `StaticLayout`, `TextPaint`, `Canvas` trên Kotlin; tách riêng phần tiền xử lý đoạn văn/ảnh EPUB và tính toán hình học phân trang thành helper nội bộ rõ ràng, bảo toàn bản vá không chèn `\u3000\u3000` vào `<usehtml>` (Milestone `P173`).

### B. Cổng Kiểm Định Chất Lượng & Benchmark Toàn Diện
- [ ] **Kiểm định R8 / ProGuard (`ERR_0006`):** Chạy `.\gradlew.bat assembleAppRelease`, kiểm tra `mapping.txt` và bảng symbol JNI đảm bảo `io.legado.app.nativecore.DrDucNativeBridge` không bị đổi tên hay cắt bỏ phương thức.
- [ ] **Kiểm định ELF 16 KB Page Size (`targetSdk = 37`):** Quét tất cả file `.so` đóng gói trong APK Release (`arm64-v8a`, `x86_64`) bằng `llvm-readelf -l`, xác nhận `libdrduc_native.so` đạt `Align 0x4000` và ghi nhận trạng thái của các `.so` bên thứ ba hiện có.
- [ ] **Kiểm định Dung lượng APK:** So sánh kích thước 4 APK (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `universal`) trước và sau tối ưu (kỳ vọng trên `arm64-v8a` dung lượng APK thực tế **giảm ròng ~2+ MB** nhờ thu hồi 3,64 MB `libaudiocpp.so` trùng lặp trong khi `libdrduc_native.so` chỉ tốn < 1,5 MB).
- [ ] **Báo cáo Benchmark Định Lượng:** Xuất báo cáo chi tiết vào `plans/261208-1635-rust-native-core-and-kotlin-architecture-optimization/reports/benchmark-summary.md` đo thời gian thực thi (p50/p95 ms) và lượng cấp phát JVM Heap (KB/op) cho cả 5 nhóm: QuickTranslator, ReplaceRules, DictZip, Audio Mel/Tokenizers, CENC MP4 + DeepSeek PoW.

## 3. Các Bước Triển Khai (Implementation Steps)
1. [ ] Tách `QuickTranslationRepository.kt` thành 5 file gọn sạch trong `data/repository/quicktranslation/`, chạy lại toàn bộ unit test dịch nhanh sau mỗi bước tách.
2. [ ] Tách các coordinator nội bộ cho `ReadBookViewModel.kt`, `AiToolRepository.kt`, `TranslateChapterUseCase.kt` và `TextChapterLayout.kt`; chạy `.\gradlew.bat :app:compileAppDebugKotlin` kiểm chứng sau từng nhóm file.
3. [ ] Chạy toàn bộ suite kiểm thử Rust (`cargo test --workspace`) + JVM Differential Parity Tests (`./gradlew test --tests "*ParityTest*"`).
4. [ ] Build bản phát hành hoàn chỉnh `.\gradlew.bat assembleAppRelease`, kiểm định chữ ký APK, R8 keep rules, 16 KB ELF alignment và xuất báo cáo benchmark vào thư mục `reports/`.
5. [ ] Cập nhật `project_progress.json` (`P204` → `DONE`) và lưu tri thức vào Trinity Memory (`/save-brain`).

## 4. Danh Sách File Tạo Mới / Chỉnh Sửa
- `app/src/main/java/io/legado/app/data/repository/quicktranslation/{QuickTranslationRepository.kt, QuickPackModels.kt, MappedQtDictLookup.kt, LuatNhanTemplateEngine.kt, QuickTranslationPostProcessors.kt}`
- `app/src/main/java/io/legado/app/ui/book/read/coordinator/{ReadBookTranslationCoordinator.kt, ReadBookMediaTtsCoordinator.kt, ReadBookEntityWikiCoordinator.kt}`
- `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt`
- `app/src/main/java/io/legado/app/data/repository/ai/AiToolRepository.kt`
- `app/src/main/java/io/legado/app/domain/usecase/TranslateChapterUseCase.kt`
- `app/src/main/java/io/legado/app/ui/book/read/page/provider/TextChapterLayout.kt`
- `plans/261208-1635-rust-native-core-and-kotlin-architecture-optimization/reports/benchmark-summary.md` (tạo mới khi thực thi)

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `cargo test --workspace` pass 100%.
- [ ] Toàn bộ bộ test đối chiếu mới (`*ParityTest`) và các test hiện hữu liên quan (`DeepSeekPowSolverTest`, `BertWordPieceTokenizerTest`, `DrDucNerEngineTest`, `VieNeuVoiceClonerTest`, `ContentProcessorEpubTest`, `OrientalCoverAndDictTest`) pass 100%.
- [ ] `assembleAppRelease` sinh đủ 4 APK (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `universal`) sạch lỗi R8, `libdrduc_native.so` căn lề `0x4000` (16 KB) chuẩn xác.
