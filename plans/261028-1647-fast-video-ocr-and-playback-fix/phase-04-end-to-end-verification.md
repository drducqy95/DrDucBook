# Phase 04: End-to-End Verification on LDPlayer

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## 1. Objective
Kiểm chứng thực tế toàn diện trên máy ảo LDPlayer `emulator-5554`:
1. Xóa cache phụ đề cũ.
2. Biên dịch và đóng gói APK `assembleAppDebug`.
3. Cài đặt APK `app-app-x86_64-debug.apk` lên `emulator-5554`.
4. Mở Tập 2, bấm "Tạo STT" -> "Bóc tách phụ đề cứng (Video OCR)":
   - Đo thời gian hoàn thành (yêu cầu: < 10 giây).
   - Kiểm tra logcat và nội dung file `e1345db6_1.json` (yêu cầu: 20+ câu thoại, không có rác, mốc bắt đầu 24.0s).
5. Phát video:
   - Xác thực phụ đề tiếng Việt hiển thị mượt mà, khớp khẩu hình diễn viên.
   - Thử kéo thanh trượt đến cuối video (02:24), để video dừng hẳn, sau đó bấm nút Play $\rightarrow$ xác nhận video tự động phát lại từ đầu mà không bị đơ.
   - Thử thoát ra ngoài và quay lại $\rightarrow$ xác nhận video nạp tức thì.
6. Cập nhật `project_progress.json` và `all_global_errors.jsonl`.
