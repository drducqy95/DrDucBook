# Session History


---
## Session: 2026-08-22 00:23

### Working On
- Feature: WebService and Translation Engine Enhancement
- Phase: Phase 09 Complete

### Notes
- Completed Phases 01-09: UI translation, single-source dropdown, search translation, TTS voice/speed selection, per-provider cache isolation, memory API and dashboard, AI cache hierarchy, story memory per-book with series toggle, AI rewrite convert prompt templates and tests passed

---
## Session: 2026-08-25 01:28

### Working On
- Feature: WebService Book Export & Web UI Fixes
- Phase: Completed & Installed

### Notes
- Hoan thien chuc nang Export sach tren WebService chuan Native (EPUB3, EPUB2, PDF, TXT, HTML, CBZ, nguon dich, pham vi chuong, toi uu anh). Sua loi menu mobile, sua loi lap header Translation Dashboard, sua loi anh nen WebService. Da build Release APK va cai dat len Huawei Pura 70 Pro.

---
## Session: 2026-08-25 23:49

### Working On
- Feature: NVIDIA NIM API & OpenCode Free Provider Full Fix
- Phase: Execution / Release Verified

### Notes
- Khắc phục lỗi 404 connection test của NVIDIA NIM do chọn nhầm model non-chat/404 và thiếu RFC 7807 problem details parser; Mở rộng và khôi phục toàn bộ danh sách 8 free models của OpenCode Zen API (big-pickle, nemotron-3.5-lightning-free, hy3-free, x-preview-f-free, laguna-s-2.1-free, nemotron-3-ultra-free, deepseek-v4-flash-free, muse-spark-1.2-contributor-free); Cập nhật presets và catalog; Passed 1089/1089 unit tests; Build Release APK và cài đặt thành công lên Huawei Pura 70 Pro.

---
## Session: 2026-09-05 00:06

### Working On
- Feature: AI Web Providers & WebView Auth Resolution
- Phase: Execution / Release Verified

---
## Session: 2026-09-12 22:40

### Working On
- Feature: Google Drive Public Folder Pagination & EPUB Download Corruption Fix
- Phase: Phase 36

### Notes
- Fixed 50 items catalog limit via GDrive API v3 and pageToken loop (85 folders); eliminated 434-byte EPUB truncation by using exact byte sizes and dynamic stream expansion; synchronized WebDAV port in StateFlow.

---
## Session: 2026-10-04 08:12

### Working On
- Feature: QuickTranslation Optimization & LDPlayer Verification
- Phase: phase-07-polish-verification

---
## Session: 2026-10-04 15:13

### Working On
- Feature: QT Lexical Planning Acceleration & Uncached Content Latency Verification
- Phase: Phase 58 Complete

### Notes
- Triển khai first-char branching cho `bestStructuredMatch` loại bỏ ~28,000 regex matches thừa trên mỗi chương (struct giảm từ 280ms xuống ~70ms).
- Indexing O(1) hậu tố địa danh `PLACE_HIERARCHY_SUFFIXES_BY_FIRST_CHAR` và guard lân cận 16 ký tự cho các trợ từ ('的', '们') trong grammar matching (gram giảm từ 887ms xuống ~350ms).
- Pruning prefix `nextLiteralAfterFirstSlot` trong `SourceTemplate` và `leadingSlotTemplatesAt` loại bỏ >95% recursion templates sai (tmpl giảm từ 939ms xuống ~420ms).
- Toàn bộ 63 unit tests `QuickTranslationRepositoryTest` passed 100%.
- Kiểm tra thực tế trên LDPlayer emulator-5554 trên NỘI DUNG CHƯA CÓ CACHE (Cache-Miss): Dịch chương mới chưa cache giảm từ 3.6s xuống 1.68s - 1.95s (tổng cộng giảm 3.86x so với mốc gốc 7.5s); Dịch UI văn bản chưa cache giảm xuống 500ms - 760ms; Lật trang cache-hit duy trì 22ms - 33ms mượt mà 60 FPS, hoàn toàn hết giật khựng.

---
## Session: 2026-10-22 21:47

### Working On
- Feature: MASTER_P112_P120_CULTIVATION_AND_AVATAR
- Phase: COMPLETED

### Notes
- Hoan tat Master Plan P112-P120: Ban do Cap 4, Avatar Dong 14 Layers, Khoi dau Pham nhan 100%, 7 Dai Dao Thong den Dao To, 10/10 Tests Pass, APK debug released.


## 2026-11-03 20:25 - Milestone P169 Completed
- Fixed prefix hijacking in HachimiOnnxTranslator.kt (matchedPrefix >= 2 for forced token, matchedPrefix == 1 uses PREFIX_CONTINUATION_BIAS = 15f).
- Fixed duplicated tail noun in canonicalizeHachimiNameOutputs (eliminated duplicate 'Hệ thống' in '[Hương Hỏa Thành Thần Chứng Đạo Hệ Thống').
- Verified on live Huawei Nova 12i device screen: 'Tống Đại Sơn' preserved, 'Tống Huyền Thanh' god statue respected, 'Hương Hỏa Thành Thần Chứng Đạo Hệ Thống' clean.
- 14/14 unit tests passed in HachimiNmtMemoryPolicyTest.

---
## Session: 2026-11-03 21:55

### Working On
- Feature: Filter VBook UI & Release Signed APK
- Phase: P170-COMPLETED

### Notes
- Loc bo hien thi UI VBook ngoai nguon sach, giu nguyen About va Nguon sach, tinh chinh mo ta EnViT5 thanh Mo hinh dich Anh - Viet da the loai, vuot qua 14/14 unit test va hoan thanh build release co ky so chinh thuc DrDucBook, cai dat thanh cong len Huawei Nova 12i.

---
## Session: 2026-11-06 00:31

### Working On
- Feature: Oriental Calligraphic Cover 2D Auto-Fit & Typography Clamping
- Phase: COMPLETED

### Notes
- Hoan thanh P178 va P179: Anh bia chi khau co dien typography 2D auto-fit, doc song ngu lien dong, tu dien offline SQLite Dictd bo 3 va nut loa TTS native, build va cai dat APK len Huawei Nova 12 SE.

---
## Session: 2026-11-06 15:28

### Working On
- Feature: Universal Bilingual Reading Engine
- Phase: PHASE 3: REFLECTION

### Notes
- Hoan thanh Milestone P184: Universal Tokenizer da ngu, 5 styles ruby presentation, multi-tier fallback cascade voi Quick Translator offline, UI TranslationProgressSheet, 100% unit tests passed, verify runtime tren LDPlayer thanh cong.

---
## Session: 2026-11-07 04:20

### Working On
- Feature: DrDuc MiniRBT-h288 NER Integration & UIE Deprecation
- Phase: PHASE 3: REFLECTION

### Notes
- Hoàn thành Milestone P187: 1) Loại bỏ hoàn toàn model cồng kềnh UIE-Micro (118.7 MB), refactor tokenizer sang BertWordPieceTokenizer; 2) Tích hợp DrDucBook MiniRBT-h288 NER v2 ONNX INT8 (11.89 MB, F1=97.60%, 19 nhãn BIO 9 danh mục) làm core deep semantic extractor; 3) Tái cấu trúc AnalyzeDownloadedEntitiesUseCase với NerEntityCandidateAccumulator và StoryRelationshipExtractor Bounded Sentence Context; 4) Cập nhật UI contract FAST_MINIRBT_NER trên EntityAnalyzerScreen và TranslationConfigScreen; 5) Đóng gói zip asset legado-nlp-minirbt-h288-onnx.zip đạt 9.30 MB (tiết kiệm 92.1% dung lượng); 6) Khắc phục lỗi overlapping entity substring bounds và ký tự phân tách tiếng Trung (ERR_0121); 7) 37/37 unit tests pass 100%, biên dịch Kotlin :app:compileAppDebugKotlin thành công sạch sẽ 0 lỗi.

---
## Session: 2026-11-07 15:41

### Working On
- Feature: Qwen Story Fine-Tune v2
- Phase: phase-01

---
## Session: 2026-11-07 15:47

### Working On
- Feature: Structured Markdown Summary Ingestion
- Phase: phase-01

---
## Session: 2026-11-07 15:52

### Working On
- Feature: Phase 01 Complete: Pure 5-Language SFT v2 Dataset
- Phase: phase-01

---
## Session: 2026-11-07 16:02

### Working On
- Feature: Model Token and Vocabulary Pruning (5 Languages)
- Phase: phase-01

---
## Session: 2026-11-10 04:15

### Working On
- Feature: Nang Cap Thuat Toan Ngu Phap Convert QT2025 Cho Dataset Studio (Milestone P196)
- Phase: PHASE 3: REFLECTION

### Notes
- Hoan thanh toan dien: Sua loi tach da bi danh NER; Luat ghep danh xung tu dong; Dao cu phap A dich B -> B A; Khu sach rac dich/dia; Khu da nghia pho tu nhan manh '可是'; Khu san tu dien co; Batch re-convert 270 chuong (21.702 doan); 71/71 tests PASS.
