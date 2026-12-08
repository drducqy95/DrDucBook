# Phase 05: Đồng Bộ Catalog, Direct Mirror & Giao Diện Tải Model

## 1. Mục Tiêu
- Cập nhật `ExternalAssetCatalog.kt` với kích thước byte thật và mã băm SHA-256 thật của tất cả các gói model thật.
- Bổ sung cơ chế **Direct Mirror Fallback**: Khi tải file qua `AssetDeliveryRepository`, nếu không có Supabase access token hoặc backend edge function trả về lỗi, app tự động chuyển sang tải trực tiếp từ kho mirror công khai (Hugging Face Resolve URL) với hỗ trợ resume tải dở (HTTP Range 206) và kiểm tra toàn vẹn SHA-256.
- Hiển thị đầy đủ các model trong giao diện Quản lý Model (`AssetDeliveryScreen` và `TtsModelManagerScreen`).

---

## 2. Thiết Kế Chi Tiết

### 2.1. Cập nhật `ExternalAssetCatalog.kt`
- Cập nhật `ExternalTtsVoiceAsset` cho các voice Piper TTS:
  - `tts-piper-vivos`: file name, sizeBytes thật, sha256 thật.
  - `tts-piper-25hours`: file name, sizeBytes thật, sha256 thật.
- Cập nhật `ExternalPackageAsset`:
  - `nlp-uie-micro-zh-onnx`: sizeBytes thật, sha256 thật.
  - `llm-qwen25-05b-onnx`: sizeBytes thật, sha256 thật.
  - `llm-rwkv6-04b-onnx`: sizeBytes thật, sha256 thật.
- Khai báo Direct Mirror URL cho từng artifact:
  - Cho phép fallback tải trực tiếp từ Hugging Face mà không bắt buộc phải có tài khoản Supabase.

### 2.2. Direct Mirror Download Trong `AssetDeliveryRepository.kt`
- Nếu `configProvider().isConfigured == false` hoặc `accessToken.isBlank()` hoặc edge function `asset-ticket` trả về 404/500:
  - Phân giải URL trực tiếp từ `ExternalAssetCatalog.getDirectDownloadUrl(artifact.id)`.
  - Thực hiện tải trực tiếp qua `OkHttpClient` với streaming progress callback và partial resume.
  - Xác thực kích thước file và SHA-256 trước khi giải nén.

### 2.3. Tự Động Nhập & Kích Hoạt Trong Runtime
- Khi file `.zip` tải xong:
  - Với model TTS: Tự động giải nén vào thư mục `tts/piper/{model_id}/`, gọi `LocalTtsModelRegistry.rescan()` để giọng đọc xuất hiện ngay trong danh sách chọn giọng của `TtsModelManagerScreen` và `ReadAloudSheet`.
  - Với model NLP / LLM: Tự động giải nén vào `files/nlp_models/{model_id}/`, gọi `NlpModelRegistry.rescan()` để kích hoạt ngay trong `EntityAnalyzerScreen` và `TranslationStoryMemoryUseCase`.

---

## 3. Deliverables
- Cập nhật `ExternalAssetCatalog.kt`
- Cập nhật `AssetDeliveryRepository.kt`
- Cập nhật `AssetDeliveryImportRepository.kt`
