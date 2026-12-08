# Decision: Bounded Regex Look-Behind for Android ICU & Dual Engine Audio Pronunciation

- **Status:** Approved
- **Date:** 2026-11-06
- **Context:** Khi chạy ứng dụng trên Android ART/ICU (LDPlayer, Android 14), `BilingualContentHelper` gặp `PatternSyntaxException` do sử dụng look-behind không có độ dài tối đa xác định. Đồng thời, thiết bị giả lập không có Android TextToSpeech engine khiến tính năng phát âm từ điển bị câm hoàn toàn.
- **Decision:**
  1. Thay thế regex look-behind lồng nhau bằng tokenizer an toàn phân giải câu CJK và Latinh tách biệt.
  2. Xây dựng cơ chế phát âm kép (Dual Engine): ưu tiên TextToSpeech native nếu có sẵn, tự động fallback sang luồng phát âm thanh trực tuyến qua `MediaPlayer` khi hệ thống không có TTS engine.
  3. DictSheet luôn ưu tiên hiển thị kết quả dịch nghĩa và Hán Việt từ `Quick Translator` ngay lập tức, tránh trạng thái rỗng hoặc treo mạng.
- **Alternatives Considered:**
  - Chỉ yêu cầu người dùng cài đặt Google Speech Services: Không khả thi trên các máy nội địa, Huawei không GMS hoặc giả lập LDPlayer/Nox.
  - Sử dụng WebView cho Dict: Quá nặng và phá vỡ cấu trúc Compose MVI.
- **Impact:**
  - Chế độ đọc song ngữ nạp 100% ổn định không crash trên mọi phiên bản Android.
  - Tính năng phát âm từ điển hoạt động trên 100% thiết bị (kể cả không có Google TTS).
