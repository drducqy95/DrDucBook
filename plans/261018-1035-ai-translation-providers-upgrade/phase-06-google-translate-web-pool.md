# Phase 06: Google Translate Web Key Pool + Singleflight Coalescing
(Phân định rõ rệt với NMT Offline ONNX)

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Dựa trên phân tích từ `lza6/googletranslate-2api`, xây dựng Provider **Google Translate Web Key Pool** chính quy chạy trên nền tảng Cloud Translation API (`translate.googleapis.com/v1/translate` với `x-goog-api-key`), tách biệt hoàn toàn với **NMT Offline** (mô hình ONNX trên thiết bị), mang lại khả năng dịch với độ trễ siêu thấp (<300ms) và chịu tải cao mà không làm nóng máy hay tốn pin.

## Current State vs Upgraded State

| Đặc tính | NMT Offline (`NmtTranslationRepository`) | Google Translate Hiện tại | Google Translate Web Key Pool (Nâng cấp) |
|---|---|---|---|
| **Bản chất** | Mô hình ONNX cục bộ trên máy qua IPC | Endpoint công cộng cũ `translate_a/single` | Cloud Web Translation API qua `x-goog-api-key` |
| **Yêu cầu mạng** | Không cần mạng (100% offline) | Cần mạng | Cần mạng |
| **Tài nguyên máy** | Tốn CPU/RAM, sinh nhiệt khi dịch dài | Rất nhẹ | Rất nhẹ, phản hồi < 300ms |
| **Cơ chế chịu lỗi** | Không lo bị chặn mạng | Dễ bị 429 Too Many Requests, IP block | Tự động xoay vòng danh sách key, chống 429 |
| **Khử trùng lặp** | Không | Không | Singleflight request coalescing |

## Requirements

### Functional
- [ ] Xây dựng `GoogleTranslateWebClient`:
  - Thực thi gọi `https://translate.googleapis.com/v1/translate` sử dụng header `x-goog-api-key`.
  - Hỗ trợ nạp pool danh sách key `x-goog-api-key` (tích hợp từ `AiAccountPool`).
  - Tự động xoay sang key tiếp theo khi gặp HTTP 403 hoặc 429.
- [ ] Singleflight Coalescing (`AiSingleflightCoalescer`):
  - Khi người dùng cuộn nhanh hoặc nhiều luồng yêu cầu dịch cùng một đoạn văn bản (như tiêu đề lặp lại, tên chương, câu thoại ngắn), các request cùng hash văn bản sẽ gộp làm một, chia sẻ kết quả trả về.
- [ ] 🎯 **Áp dụng Cơ chế Dịch Xưng hô Trung tính giống QT (`translateWithGooglePreservingLayout`):**
  - **Bảo vệ Thực thể & Tên riêng:** Chạy `AiTranslationProtectionProtocol` trước khi gửi lên Google Translate để bảo vệ tên nhân vật, địa danh, tông môn không bị dịch bậy.
  - **Đồng bộ Pronoun Mode với QT (`QuickTranslationPronounMode`):**
    * Khi đọc truyện cổ trang / tiên hiệp / kiếm hiệp (`ANCIENT` / `AUTO`):
      - `anh ấy / anh ta` $\to$ **`hắn`**
      - `cô ấy / cô ta` $\to$ **`nàng`**
      - `các anh ấy / các cô ấy / những người họ` $\to$ **`bọn họ`**
      - `ông ấy / bà ấy` $\to$ **`ông ta / bà ta`**
    * Khi đọc truyện đô thị / hiện đại (`MODERN`):
      - Chuyển thành `anh / cô / bọn họ`.
  - **Lọc văn trần thuật ngoại thoại (Narrative Leak Neutralization):**
    - Sửa các lỗi trần thuật ngôi thứ 2 và thứ 1 của Google:
      - *"Bạn có thể thấy"* $\to$ *"Có thể thấy"*
      - *"Trước mắt bạn"* $\to$ *"Trước mắt hắn"*
      - *"Tôi cảm thấy / Tôi nghĩ"* $\to$ *"Hắn cảm thấy / Hắn nghĩ"*
  - **Bảo vệ Tuyệt đối Câu Thoại Trực tiếp:**
    - Sử dụng `MlKitPronounNeutralizer.QUOTE_REGEX` tách riêng các câu thoại trong ngoặc kép `“...”`, `"..."`, `「...」` và gạch đầu dòng thoại `—`. Không làm biến dạng xưng hô bên trong lời thoại của nhân vật.
  - **Ép từ điển & Chỉnh ngữ pháp:**
    - Chạy qua `MlKitGrammarPostProcessor` và `VietnameseTranslationPostProcessor` để chữa câu đảo ngữ Hán-Việt và viết hoa đầu câu chuẩn xác.
- [ ] Tích hợp vào `TranslateChapterUseCase`:
  - Thay thế hàm gọi `translateWithGoogle` cũ bằng quy trình layout-preserving + pronoun neutralization.
  - Cơ chế Seamless Fallback: Khi mất mạng hoặc toàn bộ key Google Web bị cạn kiệt, tự động chuyển sang **NMT Offline (ONNX)** hoặc LLM AI.
- [ ] Bổ sung cấu hình trong `TranslationConfig`:
  - Cho phép người dùng tùy chọn danh sách key cá nhân hoặc dùng key pool mặc định.
  - Tùy chọn bật/tắt hoặc chọn chế độ xưng hô trung tính (Tự động / Tiên hiệp cổ trang / Đô thị hiện đại / Tắt).

## Files to Create/Modify
- `app/src/main/java/io/legado/app/data/repository/translation/GoogleTranslateWebClient.kt` - Client chuyên dụng cho Google Web Key Pool
- `app/src/main/java/io/legado/app/domain/usecase/TranslateChapterUseCase.kt` - Triển khai `translateWithGooglePreservingLayout` tích hợp `MlKitPronounNeutralizer` & `GoogleTranslateWebClient`
- `app/src/main/java/io/legado/app/ui/config/translation/TranslationConfig.kt` - Lưu trữ danh sách key Google Web & tùy chọn xưng hô

## Test Criteria
- [ ] Unit Test `GoogleTranslateWebClientTest`: Test xoay key tự động khi key đầu tiên trả về HTTP 429.
- [ ] Unit Test `GoogleTranslatePronounTest`:
  - Văn bản thô: `"他看着她，心想你不可能知道。"`
  - Google dịch thô: `"Anh ấy nhìn cô ấy, thầm nghĩ bạn không thể biết."`
  - Kết quả sau khi trung hòa chuẩn QT: `"Hắn nhìn nàng, thầm nghĩ hắn không thể biết."` (chuẩn phong cách truyện kiếm hiệp).
- [ ] Test kịch bản ngắt mạng: Tự động fallback sang NMT Offline ONNX mượt mà.


