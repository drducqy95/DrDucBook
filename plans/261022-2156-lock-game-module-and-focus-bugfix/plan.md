# Kế Hoạch: Khóa Module Game Khỏi Bản Release & Chuyển Trọng Tâm Sửa Lỗi

- **Created**: 2026-10-22T21:56:00+07:00
- **Status**: 🟡 In Progress (Awaiting User Confirmation)
- **Milestone**: P121

---

## 1. Tổng Quan (Overview)
Tạm thời cô lập và khóa toàn bộ module Game (Bát Hoang Đa Vũ Trụ) để:
1. Không hiển thị lối vào trong màn hình Làm Việc (Workspace).
2. Chặn hoàn toàn việc đóng gói code và tài nguyên (`assets/game/**`) vào bản **Release APK**, giúp giảm dung lượng và tối ưu triệt để.
3. Chuyển toàn bộ trọng tâm kỹ thuật sang việc rà soát, tái hiện và giải quyết dứt điểm các lỗi người dùng/tester gặp phải trong các tính năng đọc truyện, dịch thuật, AI Router, TTS và nguồn sách.

---

## 2. Các Giai Đoạn Triển Khai (Phases)

| Phase | Tên Giai Đoạn | Trọng Tâm Kỹ Thuật | Trạng Thái |
|-------|---------------|-------------------|------------|
| **01** | **Build & Asset Isolation** | Thêm cờ `ENABLE_GAME_MODULE` trong `buildConfigField` (mặc định `false` cho release), loại bỏ thư mục `assets/game/**` khỏi cấu hình packaging/sourceSets của Release build. | ⬜ Pending |
| **02** | **UI & Navigation Guard** | Ẩn tile Game trong `WorkspaceViewModel`, đặt guard bảo vệ trong `MainNavGraph.kt` chặn điều hướng `MainRouteGameHub` khi cờ bị tắt. | ⬜ Pending |
| **03** | **Verification & Tree Shaking Check** | Chạy compile Kotlin, kiểm thử Unit Test đảm bảo không gãy tham chiếu; kiểm tra bản build release không bị lỗi R8 và đã strip sạch code/assets Game. | ⬜ Pending |
| **04** | **Bug Ingestion & Diagnostic** | Thu thập và phân loại danh sách các lỗi người dùng đang gặp phải (AI, TTS, Reader, VBook, QuickTranslation) để lập danh mục fix lỗi. | ⬜ Pending |
| **05** | **Bug Fixing & Patch Verification** | Sửa dứt điểm từng lỗi theo quy trình Test-Driven (viết test tái hiện trước -> áp dụng fix -> cập nhật `all_global_errors.jsonl`). | ⬜ Pending |

---

## 3. Danh Sách Tệp Tác Động (Files to Modify)
- `app/build.gradle.kts`: Cấu hình `buildConfigField("boolean", "ENABLE_GAME_MODULE", ...)` & `sourceSets.getByName("release").assets.exclude("game/**")`.
- `app/src/main/java/io/legado/app/ui/workspace/WorkspaceViewModel.kt`: Ẩn `WorkspaceModule.GAME` khi `!BuildConfig.ENABLE_GAME_MODULE`.
- `app/src/main/java/io/legado/app/ui/main/MainNavGraph.kt`: Navigation guard an toàn cho `MainRouteGameHub`.
- `all_global_errors.jsonl`: Ghi nhận và theo dõi trạng thái các bug cần xử lý.

---

## 4. Câu Hỏi Xác Định Lỗi Cần Fix (Bug Intake)
Sau khi khóa Game module trong Phase 01–03, anh muốn ưu tiên fix các lỗi nào trước?
1. Lỗi dịch thuật AI / DeepSeek / Gemini Web / QuickTranslation?
2. Lỗi đọc sách / Reader / Giao diện / Insets / Edge-to-edge?
3. Lỗi TTS phát âm tiếng Việt (ViEnEU / ONNX / Piper)?
4. Quét toàn bộ test suite và logs để tìm lỗi tiềm ẩn?
