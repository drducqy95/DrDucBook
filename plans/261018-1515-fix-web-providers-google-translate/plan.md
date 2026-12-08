# Plan: Khắc phục Lỗi Web Providers (ChatGPT Web, Muse.AI 403, WebLoginSheet UX) & Chuẩn hóa Google Translate Thành NMT Translation Engine

Created: 2026-10-18T15:15:00+07:00
Status: 🟡 Planning Complete (Awaiting User Approval)
Milestone: P90

## Overview
Dựa trên kết quả phân tích logcat thực tế từ thiết bị Huawei HBN-LX9 và yêu cầu của người dùng, kế hoạch này giải quyết triệt để 4 vấn đề cốt lõi:
1. **ChatGPT Web dán token nhưng ấn Lưu không lưu**: Sửa lỗi drop token âm thầm trong `AiRouterViewModel` khi `editor == null`, tự động khởi tạo provider profile, lưu vào Room `AiCredential` và đồng bộ vào `AiAccountPoolManager`.
2. **Lỗi 403 Forbidden của Muse.AI Web**: Xử lý việc gọi trực tiếp `https://muse.ai/v1/chat/completions` (bị Cloudflare WAF chặn), chuẩn hóa cấu hình Base URL trỏ về proxy `muse2api`, bổ sung hướng dẫn và xử lý lỗi người dùng thân thiện.
3. **Giao diện WebLoginSheet khó sử dụng**: Khắc phục xung đột cử chỉ vuốt cuộn giữa WebView và BottomSheet, bổ sung tùy chọn Fullscreen, thiết kế lại tab Dán Token trực quan với nút Dán 1 chạm, Token Inspector và Test Connection.
4. **Phân loại nhầm Google Translate thành AI Provider**: Gỡ bỏ Google Translate khỏi danh mục AI Router (LLM); đưa Google Translate về đúng vị trí là Translation Engine dịch thuật NMT cấp hệ thống; tích hợp giao diện Quản lý Pool 20 Key và kiểm tra độ trễ trực tiếp trong "Cài đặt Dịch" (`TranslationConfigScreen`) và Reader.

## Tech Stack & Architecture
- **UI**: Jetpack Compose Material 3, Navigation 3, MVI/UDF pattern.
- **Data & Gateway**: Room DB (`AppDatabase`), `AiAccountPoolManager`, `GoogleTranslateWebClient`, `SingleflightCoalescer`.
- **Target Device**: Huawei HBN-LX9 (Android 14, arm64-v8a).

## Phases

| Phase | Name | Description | Status | Progress |
|---|---|---|---|---|
| 01 | Sửa Lỗi Lưu Token ChatGPT Web & Pool Sync | Sửa `completeWebLogin`, hỗ trợ `editor == null`, lưu Room DB và `AiAccountPoolManager`, cập nhật UI xanh 🟢 | ⬜ Pending | 0% |
| 02 | Khắc Phục Lỗi 403 Muse.AI & Proxy Base URL | Thêm cấu hình Base URL `muse2api`, bắt lỗi 403 và hiển thị hướng dẫn vượt Cloudflare rõ ràng | ⬜ Pending | 0% |
| 03 | Thiết Kế Lại Giao Diện WebLoginSheet UX | Chống xung đột gesture cuộn WebView, mở rộng Fullscreen, Tab 1 trực quan với nút Dán 1 chạm, JWT Inspector, Test Token | ⬜ Pending | 0% |
| 04 | Tách Google Translate Thành Translation Engine | Gỡ khỏi `AiProviderCatalog`/`AiRouter`, tích hợp thẻ cấu hình & Quản lý Pool 20 Key vào `TranslationConfigScreen` | ⬜ Pending | 0% |
| 05 | Kiểm Thử, Build Debug APK & Cài Đặt Huawei | Unit Tests, biên dịch Gradle, cài đặt APK lên Huawei HBN-LX9, chụp ảnh và kiểm tra logcat xác nhận | ⬜ Pending | 0% |

## Quick Commands
- Chạy thực thi sau khi duyệt: `/code`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ: `/save-brain`
