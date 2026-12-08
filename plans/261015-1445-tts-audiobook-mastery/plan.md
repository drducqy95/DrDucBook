# Plan: TTS & Audiobook Mastery — Nâng cấp Toàn diện Trải nghiệm Nghe Sách & Parity vBook

Created: 2026-10-15T14:45:00+07:00
Status: 🟡 In Progress
Priority: High
Reference: vBook 1.0.9 decompiled sources (`tools/Vbook/vBook_1.0.9-arm64-v8a`) & DrDucBook TTS Engine

## Overview
Kế hoạch giải quyết triệt để các tồn đọng về thuật toán đồng bộ, điều khiển vi sai, tính ổn định khi chuyển đoạn/chương, và nâng cấp DrDucBook lên chuẩn Sách nói cao cấp với giao diện Audiobook chuyên dụng, từ điển phát âm riêng và bộ trộn nhạc nền thư giãn (Ambient BGM Mixer).

## Key Objectives
1. **Điều khiển vi sai Tốc độ & Độ cao (Bỏ Slider)**: Sử dụng nút `[-]` / `[+]` và nhập số trực tiếp có kiểm tra phạm vi an toàn, bỏ hoàn toàn thanh trượt thô để tránh chạm nhầm.
2. **Khắc phục lỗi lệch đoạn đọc & bôi đen (Highlight Sync)**: Xây dựng bảng ánh xạ 2 chiều `CharOffsetMap` bảo toàn vị trí chính xác giữa văn bản rút gọn/khử rác với văn bản hiển thị.
3. **Triệt tiêu lỗi kẹt chuyển đoạn & kẹt chuyển chương**: Trang bị Watchdog Timer, khử đoạn rỗng trước khi nạp vào hàng đợi, và cơ chế `ChapterLoadObserver` chờ chương kế tiếp tải xong tự động tiếp tục đọc.
4. **Giao diện Chuyển đổi Sách nói (Audiobook Mode Interface)**: Chuyển đổi 1 chạm giữa chế độ Đọc chữ và Trình phát Sách nói toàn màn hình (bìa quay nghệ thuật, cuộn văn bản dạng karaoke, phím điều khiển cỡ lớn).
5. **Từ điển Phát âm & Khử rác TTS (`TtsWordReplace`)**: Room DB riêng biệt xử lý từ viết tắt, số năm, tên riêng và lọc watermark/link trước khi tổng hợp giọng đọc.
6. **Bộ trộn Nhạc nền Thư giãn (Ambient BGM Mixer)**: Phát song song các âm thanh ambient (mưa, lofi, piano) với tính năng tự động hạ âm lượng (audio ducking) khi phát âm.

## Phases Breakdown

| Phase | Name | Description | Status | Progress |
|-------|------|-------------|:------:|:--------:|
| 01 | Precision Speed & Pitch Controls | Xây dựng mới hoàn toàn Độ cao giọng (Pitch) & Bộ điều khiển số vi sai (Bỏ slider, chỉ dùng nút `[-]`/`[+]` + Ô nhập tay) | ⬜ Pending | 0% |
| 02 | Highlight Offset Sync Algorithm | Bảng ánh xạ 2 chiều sửa triệt để lệch đoạn bôi đen và âm thanh đọc | ⬜ Pending | 0% |
| 03 | Transition & Chapter Continuity Engine | Khắc phục kẹt chuyển đoạn (Watchdog Timer) và kẹt chuyển chương (ChapterLoadObserver & IPC) | ⬜ Pending | 0% |
| 04 | TTS Audiobook Immersive UI | Giao diện Sách nói toàn màn hình (Audiobook Mode) đồng bộ thời gian thực với Reader | ⬜ Pending | 0% |
| 05 | TTS Word Replace & Pronunciation Dict | Bảng Room DB `TtsWordReplace` và bộ lọc khử rác tự động trước khi đọc | ⬜ Pending | 0% |
| 06 | Ambient BGM Mixer & Audio Ducking | Trình phát nhạc nền thư giãn độc lập kèm điều chỉnh âm lượng và tự động ducking | ⬜ Pending | 0% |
| 07 | Verification & LDPlayer Live Testing | Unit test, Build APK debug và kiểm thử tương tác thực tế trên LDPlayer emulator-5554 | ⬜ Pending | 0% |

## Quick Commands
- Bắt đầu triển khai: `/code phase-01`
- Xem tiến độ: `/next`
- Lưu trạng thái: `/save-brain`
