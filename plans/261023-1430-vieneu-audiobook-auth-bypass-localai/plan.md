# Plan: Trinity Audio & AI Overhaul (Auth Bypass, VieNeu TTS Out-Of-The-Box, Audiobook Studio, Local AI Pipeline)

Created: 2026-10-23T14:30:00+07:00  
Last Updated: 2026-10-23T14:45:00+07:00  
Status: 🟡 Finalized & Ready for Execution (`/code`)  
Architect: Trinity Master Agent  

---

## 1. Overview & Các Quyết Định Đã Chốt Theo Yêu Cầu

1. **Phân Quyền Guest (Không Đăng Nhập) = PREMIUM (Không Phải ADMIN)**:
   - Người dùng chưa đăng nhập được gán quyền tương đương **`AccountRole.PREMIUM`**.
   - Được mở khóa toàn bộ tính năng sử dụng: Tải model AI từ AssetDelivery, Cloud Backup, Web Service, Authoring Studio, Biên tập ebook, Không giới hạn model TTS/Local AI.
   - **Không cấp quyền ADMIN**: Không có quyền quản lý tài khoản người dùng khác (`MANAGE_ACCOUNTS`), không chỉnh sửa role của user khác.
2. **Bảo Lưu Khóa Xuất Ebook vBook Ngoại Lai (`VbookContentLockPolicy`)**:
   - Giữ nguyên 100% cơ chế bảo vệ tác quyền: Sách tải từ nguồn ngoại lai vBook (`vbook://plugin/...`) bắt buộc phải có mã mở khóa `"VBOOK-EDITOR-2026"` mới được xuất ebook.
3. **Studio Sách Nói Trong Không Gian Làm Việc (Audiobook Studio)**:
   - Module chuyên biệt trong tab **Không gian (Workspace)**.
   - **Lối vào tạo giọng AI**: Tích hợp nút/card "Tạo giọng nói AI (Clone giọng)" trực tiếp ngay trong giao diện Studio sách nói (bên cạnh lối vào ở Cài đặt TTS).
   - **Tự động lưu khi nghe (Auto-cache on Listen)**: Khi người dùng nghe xong 1 chương sách (chuyển đổi TTS sang sách nói), file audio của chương đó tự động được lưu vào Studio sách nói để phát lại lần sau mà không cần tổng hợp mới.
   - **Cơ chế đổi giọng (Voice Invalidation)**: Khi người dùng đổi giọng đọc khác cho truyện/chương, hệ thống tự động xóa file audio cũ và ghi đè bằng file mới của giọng mới.
   - **Bỏ qua chương đã có (Smart Skip in Batch Export)**: Khi xuất hàng loạt nhiều chương, hệ thống tự động quét và bỏ qua các chương đã có file cache hợp lệ (cùng giọng/model), chỉ tạo các chương còn thiếu.
   - **Xuất file sách nói (Audiobook Export & Share)**: Hỗ trợ xuất file âm thanh theo từng chương (MP3 và M4A/AAC), gom nhóm theo thư mục truyện kèm playlist M3U, cho phép xuất ra bộ nhớ ngoài qua SAF hoặc chia sẻ ZIP.
4. **Hệ Sinh Thái TTS Offline Out-of-the-Box & Danh Sách Giọng Tích Hợp Sẵn**:
   - **Piper TTS**: Tích hợp sẵn các gói giọng đơn lẻ đã có trong danh sách hỗ trợ, bổ sung tích hợp sẵn các giọng nổi tiếng: **Ngọc Ngạn** (`ngocngan3701`), **Ngọc Huyền new** (`ngochuyennew`), **Adam** (`adam1`), **Trúc Ly** (`truc_ly`), cùng Vivos và 25hours.
   - **VieNeu TTS v3 Nano**: Tích hợp sẵn mô hình Flow-Matching OT-CFM 48M (ONNX 24 kHz) siêu nhẹ, tốc độ 3x.
   - **VieNeu TTS v3 Turbo**: Tích hợp sẵn mô hình 48 kHz GGUF (`audio.cpp`) + SEA-G2P.
   - **Các model còn lại** (Zero TTS, Valtec TTS, các voice packs phụ): Giữ ở danh sách tải về (AssetDelivery) theo nhu cầu.
5. **Kiểm Tra & Báo Cáo Pipeline Dịch Local AI**:
   - Benchmark toàn diện 5 model Local AI (Hy-MT2 v1, v2, STQ42, RWKV-7, Qwen2.5) về RAM, tốc độ token/s, tỷ lệ CJK residue và khả năng khóa thực thể từ điển tên riêng.

---

## 2. Tech Stack & Kiến Trúc Chi Tiết

- **UI & Presentation**: Jetpack Compose M3 Expressive, Navigation 3, MaterialExpressiveTheme, MotionScheme.expressive().
- **Audio Engines**:
  - `audio.cpp` C++ engine (`liblegado_vieneu_tts.so`) + Rust SEA-G2P (`libsea_g2p_rs.so`) cho VieNeu v3 Turbo (48 kHz).
  - `ONNX Runtime Mobile` cho VieNeu v3 Nano (24 kHz) và Piper TTS.
  - `AndroidX Media3 ExoPlayer` cho playback.
  - `Android MediaCodec` + `MediaMuxer` (hoặc native LAME) cho MP3/M4A encoding.
- **Local AI Engine**:
  - Static linked `llama.cpp` (`liblegado_local_ai.so`) cho GGUF Models.
  - `ONNX Runtime` cho Qwen2.5.
- **State Management & Governance**:
  - MVI/UDF Architecture với UiState (`@Stable`), Intent (`sealed interface`), Effect (`sealed interface`).
  - Trinity Protocol State Files: `project_progress.json`, `all_global_errors.jsonl`.

---

## 3. Lộ Trình 6 Phases Chi Tiết

| Phase | Tên Phase | Mô Tả Trọng Tâm | Files Tác Động |
|---|---|---|---|
| **01** | **Auth Bypass (Premium-Level) & vBook Guard** | Gỡ khóa đăng nhập ở AssetDelivery, AccountAccess (role = PREMIUM, không phải ADMIN). Giữ nguyên 100% vBook export lock. | `AppConfig.kt`, `AccountAccessModels.kt`, `AssetDeliveryRepository.kt`, `AccountViewModel.kt` |
| **02** | **VieNeu TTS v3 Nano/Turbo & Piper OOB Presets** | Tích hợp sẵn Piper (Ngọc Ngạn, Ngọc Huyền new, Adam, Trúc Ly, Vivos, 25h) + VieNeu Nano + Turbo; JNI trích xuất voice clone. | `LocalTtsModelRegistry.kt`, `VieNeuNanoOnnxEngine.kt`, `vieneu_tts_jni.cpp`, `VoiceCloningDialog.kt` |
| **03** | **Audiobook Generation Engine & Dual Encoder** | Foreground Service xuất sách nói nền, encoder hỗ trợ cả MP3 & M4A, gom nhóm theo truyện kèm manifest/m3u. | `AudiobookExportService.kt`, `AudiobookStorage.kt`, `AudiobookEncoder.kt`, `AudiobookModels.kt` |
| **04** | **Workspace Audiobook Studio UI & Voice Clone Entrance** | Thêm module Studio Sách Nói trong Không gian; có lối vào tạo giọng AI trực tiếp; wizard xuất sách nói và quản lý file. | `WorkspaceContract.kt`, `WorkspaceScreen.kt`, `AudiobookStudioScreen.kt`, `AudiobookStudioViewModel.kt` |
| **05** | **Smart Playback, Auto-Cache on Listen & Invalidation** | Tự động lưu khi nghe xong 1 chương; đổi giọng thì xóa file cũ ghi đè file mới; skip chương đã có; xuất file sách nói ra ngoài. | `LocalTtsReadAloudService.kt`, `TtsAudiobookViewModel.kt`, `AudiobookStorage.kt`, `TocItemUi.kt` |
| **06** | **Local AI Pipeline Evaluation** | Benchmark toàn diện 5 model Local AI, đo RAM, token/s, CJK residue, dictionary adherence; xuất báo cáo đối sánh. | `LocalAiPipelineBenchmarkTest.kt`, `LocalAiTranslationRepository.kt`, report artifact |

---

## 4. Trigger & Tiếp Tục
Khi bạn duyệt kế hoạch, có thể bắt đầu code ngay bằng lệnh:
- `/code phase-01`
- Hoặc `/code` để triển khai tuần tự toàn bộ lộ trình.
