# Plan: Toàn Diện Studio Sách Nói & Điều Phối Đọc To Reader (Audiobook Studio & Reader TTS Full Orchestration)

Created: 2026-10-30T08:30:00+07:00
Status: 🟡 In Progress
Milestone: P145

## Overview
Xây dựng và hoàn thiện hệ sinh thái sách nói đồng bộ giữa **Audiobook Studio** (tạo sách nói hàng loạt) và **Reader TTS** (đọc to thời gian thực):
1. **Mục lục toàn diện:** Hiển thị toàn bộ danh sách chương, phân định rõ chương đã có file âm thanh và chưa có file, tình trạng cache và bản dịch.
2. **Tạo lại bằng giọng khác:** Cho phép chọn tạo lại 1 hoặc nhiều chương với giọng đọc mới, tự động ghi đè file cũ khi hoàn tất.
3. **Tự động tải & dịch nội dung:** Tự động tải cache văn bản nếu chưa tải, tự động dịch theo thứ tự ưu tiên (AI -> Local AI -> NMT -> QT) cho chương chưa dịch trước khi tổng hợp âm thanh.
4. **Đồng bộ với Reader TTS:** Tự động phát từ file sách nói có sẵn khi mở Reader TTS; tự động tổng hợp file mới khi đổi giọng đọc; tự động hoàn tất file cache sách nói khi nghe đọc to.
5. **Chống chồng chéo tác vụ (Anti-concurrency):** Điều phối tài nguyên ONNX Runtime giữa dịch vụ nền và đọc to trực tiếp, Reader TTS luôn được ưu tiên hàng đầu, Studio tự động pause/resume không gây xung đột RAM/CPU.
6. **Xuất file linh hoạt:** Cho phép xuất riêng lẻ từng chương qua SAF / ShareSheet hoặc xuất toàn bộ truyện ra thư mục SAF.

## Tech Stack
- Frontend: Jetpack Compose (Material 3 Expressive, Clean Architecture, MVI Contract)
- Storage: Storage Access Framework (SAF - `OpenDocumentTree`, `CreateDocument`), FileProvider
- Audio Engines: VieNeu Nano ONNX, Piper VITS, Valtec VITS, ZeroTTS
- Translation Cascade: `TranslateChapterUseCase` (App AI, Local AI, NMT, Quick Translator)
- Concurrency: Kotlin Coroutines, StateFlow, Mutex, Foreground Services

## Phases

| Phase | Name | Status | Progress |
|-------|------|--------|----------|
| 01 | Mục lục toàn bộ & Trạng thái chương trong Studio | ⬜ Pending | 0% |
| 02 | Pipeline Tự động tải cache & Tự động dịch cascade | ⬜ Pending | 0% |
| 03 | Cơ chế Smart Skip & Tạo lại với giọng khác (Overwrite) | ⬜ Pending | 0% |
| 04 | Tích hợp Reader TTS & Tự động dùng/ghi đè file sách nói | ⬜ Pending | 0% |
| 05 | Điều phối chống chồng chéo tài nguyên ONNX (Anti-concurrency) | ⬜ Pending | 0% |
| 06 | Xuất file riêng lẻ từng chương & Xuất toàn bộ thư mục SAF | ⬜ Pending | 0% |
| 07 | Kiểm thử toàn diện & Xác minh trên thiết bị thật Huawei Nova 11 | ⬜ Pending | 0% |

## Quick Commands
- Start Phase 1: `/code phase-01`
- Check progress: `/next`
- Save context: `/save-brain`
