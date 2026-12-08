# Phase 01: Deep Log Analysis & Acoustic Root Cause Report

## 1. Mục tiêu
Phân tích chi tiết toàn bộ chuỗi logcat, so sánh kiến trúc giữa VieNeu (Flow-Matching), Piper/VITS (Vbook) và hệ điều hành Android, lập báo cáo toàn diện cho User.

## 2. Các bằng chứng Logcat thực tế
- Logcat thời điểm 05:34:21:
  ```text
  10-27 05:34:21.143 3555 3555 I Legado: AppLog Lỗi tổng hợp giọng đọc local
  10-27 05:34:21.143 3555 3555 I Legado: /storage/emulated/0/Android/data/com.drducbook.app.debug/cache/local_tts_audio/f0b740981277a57de68d2ef28e03c3ca2c059c719cf7e4ec7da927bdce1d4ecf.wav.tmp: open failed: EACCES (Permission denied)
  10-27 05:34:21.143 3555 3555 I Legado: java.io.FileNotFoundException: ... open failed: EACCES (Permission denied)
  10-27 05:34:21.143 3555 3555 I Legado: at io.legado.app.model.tts.LocalTtsSynthesis.writeWaveAtomically(LocalTtsSynthesis.kt:208)
  ```
- Kiểm tra filesystem:
  Thư mục `/storage/emulated/0/Android/data/com.drducbook.app.debug/cache/local_tts_audio` có UID sở hữu là `u0_a112`, trong khi tiến trình app hiện tại chạy với UID `u0_a113`.
  FUSE daemon chặn quyền ghi (EACCES) $\rightarrow$ `FileOutputStream` văng lỗi $\rightarrow$ tiến trình đọc bị gián đoạn.

## 3. So sánh Kiến trúc VieNeu vs Piper/Vbook
- **VieNeu Nano (Flow-Matching 48M):**
  - Sử dụng Euler ODE solver tích phân trường vận tốc.
  - Khi chunk quá dài (> 12 từ / > 75 ký tự), 8 bước Euler ($dt = 0.125$) làm mờ (smear) các phụ âm ngắn, và Attention bị nhảy cóc khi có từ lặp lại.
  - Sau khi áp dụng Clause-Level Chunking trong P136: chunk được giới hạn $\le 12$ từ / $\le 75$ ký tự $\rightarrow$ không còn nuốt chữ.
- **Piper/VITS (Vbook):**
  - Thuật toán MAS ép buộc căn chỉnh đơn điệu, mỗi phoneme $d_i \ge 3$ frames, không thể nuốt chữ.
  - Chunking ở cấp độ vế câu (dấu phẩy).
