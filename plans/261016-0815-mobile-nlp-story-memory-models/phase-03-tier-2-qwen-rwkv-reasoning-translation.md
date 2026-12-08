# Phase 03: Tier 2 Reasoning & Dual-Use Translation (Qwen2.5 & RWKV-6)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

## Objective
Triển khai hai bộ mô hình tạo sinh ngôn ngữ lớn (Tier 2 LLM Engines) nén ONNX INT4:
1. `onnx-community/Qwen2.5-0.5B-Instruct` (~320MB ONNX)
2. `RWKV/rwkv-6-world-0.4B` (~240MB ONNX)

Hỗ trợ đồng thời 2 nhiệm vụ cốt lõi:
- **Tác vụ 1: Suy luận phân tích cốt truyện nâng cao (Story Memory Reasoning):** Xây dựng dòng thời gian (Timeline), tổng hợp thế giới quan (World Building) và suy luận các mối quan hệ ẩn/phức tạp từ kết quả của Tier 1.
- **Tác vụ 2: Dịch thuật truyện chất lượng cao Offline (Local Translation):** Dịch toàn bộ chương truyện từ tiếng Trung sang tiếng Việt mượt mà, ghim thực thể Hán Việt (Prompt Anchoring) để đảm bảo không bị sai tên nhân vật.

## Technical Architecture

### 1. Model Selection & Dual-Engine Strategy
- **Qwen2.5-0.5B ONNX (Attention-based Transformer):**
  - Ưu điểm: Khả năng suy luận ngữ cảnh và hiểu chỉ thị (Instruction Following) cực kỳ vượt trội; từ điển 151k vocab tối ưu tiếng Việt (chỉ 1.68 tokens/từ).
  - Khuyết điểm: Sử dụng KV-cache, tiêu tốn thêm 40 - 80MB RAM khi sinh đoạn dài.
  - Khuyến nghị: Thiết bị có RAM $\ge 6\text{GB}$.
- **RWKV-6-World-0.4B ONNX (Linear RNN):**
  - Ưu điểm: Cơ chế RNN tuyến tính, độ phức tạp $O(1)$ về bộ nhớ; RAM duy trì cố định ~200 - 240MB bất kể dịch 1 câu hay 10 chương liên tục; không bị hiện tượng phình KV-cache.
  - Khuyến nghị: Thiết bị có RAM 3GB - 4GB hoặc tác vụ dịch ngầm hàng loạt chương (Batch Pre-cache).

### 2. Task 1: Timeline & World Building Synthesis
Đầu vào là danh sách thực thể bóc tách thô từ Tier 1 (`AiTranslationStoryEntity`), LLM sẽ tổng hợp thành cấu trúc tri thức có thứ tự:
- **Timeline (`AiTranslationStoryTimeline`):**
  - Gom cụm sự kiện theo chương: `chapterIndex`, `eventSummary`, `involvedCharacters`, `impactLevel`.
  - Sắp xếp diễn tiến logic: Nhận bí kíp $\to$ Đột phá cảnh giới $\to$ Tông môn thi đấu $\to$ Chạy trốn báo thù.
- **World Building (`AiTranslationWorldEntry`):**
  - Cấu trúc thứ bậc cảnh giới (Realm Hierarchy): Đấu Khí $\to$ Đấu Giả $\to$ Đấu Sư $\to$ Đại Đấu Sư...
  - Bản đồ & Địa danh: Gia Mã Đế Quốc $\to$ Ô Thán Thành $\to$ Ma Thú Sơn Mạch.
  - Thế lực & Tông môn: Quan hệ đồng minh / thù địch giữa Vân Lam Tông, Mễ Đặc Nhĩ Gia Tộc, Hồn Điện.
- **Latent Relationships:** Suy luận quan hệ mâu thuẫn gia tộc, thù hận truyền kiếp mà bóc tách cú pháp ở Tier 1 chưa gán nhãn được.

### 3. Task 2: Offline Translation with Prompt Anchoring
Tích hợp trực tiếp vào `LocalAiTranslationGateway.kt`:
- **Prompt Anchoring (Ghim từ điển thực thể):**
  - Trích xuất top 20 thực thể thường gặp trong chương từ bảng `AiTranslationStoryEntity`.
  - Ghim vào System Prompt:
    ```
    Dịch đoạn văn tiếng Trung sau sang tiếng Việt theo văn phong tiên hiệp mượt mà, nhất quán đại từ nhân xưng.
    Bắt buộc dịch các danh từ riêng theo từ điển sau:
    - 萧炎 -> Tiêu Viêm
    - 药老 -> Dược Lão
    - 焚决 -> Phần Quyết
    - 乌坦城 -> Ô Thán Thành
    ```
- **Chunking & Streaming:**
  - Cắt nhỏ chương thành từng đoạn 400 - 600 từ gốc tiếng Trung để kiểm soát độ dài và tránh trôi ngữ cảnh.
  - Dịch theo pipeline song song với cơ chế Background Pre-cache (dịch ngầm trước 3-5 chương tiếp theo khi người dùng đang đọc ở chương hiện tại).

## Requirements

### Functional
- [ ] Xây dựng `Qwen25OnnxEngine.kt`:
  - Nạp mô hình ONNX INT4 từ bộ nhớ máy.
  - Xử lý BPE Tokenizer với `tokenizer.json` của Qwen2.5.
  - Triển khai vòng lặp sinh token Auto-regressive với KV-cache state tensor.
- [ ] Xây dựng `Rwkv6OnnxEngine.kt`:
  - Nạp mô hình ONNX INT4 của RWKV-6.
  - Xử lý trie/tokenizer của RWKV World.
  - Quản lý state vector cố định qua từng bước token.
- [ ] Nâng cấp `TranslationStoryMemoryUseCase.kt`:
  - Bổ sung hàm `synthesizeTimelineAndWorld()` gọi Tier 2 LLM.
  - Chuyển đổi JSON sinh ra từ LLM thành các Room Entity `AiTranslationStoryTimeline` và `AiTranslationWorldEntry`.
- [ ] Tích hợp `LocalAiTranslationGateway.kt`:
  - Thêm nhà cung cấp dịch thuật `ProviderType.LOCAL_ONNX_LLM`.
  - Hỗ trợ lựa chọn giữa Qwen2.5-0.5B và RWKV-6-World.
  - Hỗ trợ ghim thực thể tự động từ bộ nhớ truyện vào ngữ cảnh dịch.

### Non-Functional
- [ ] **Mức chiếm RAM:**
  - Qwen2.5 INT4: Tối đa $\le 550\text{MB}$ (bao gồm cả ONNX session + KV-cache).
  - RWKV-6 INT4: Cố định $\le 300\text{MB}$.
- [ ] **Tốc độ sinh (Tokens/sec):** Đạt tối thiểu 8 - 15 tokens/giây trên CPU tầm trung.
- [ ] **Khả năng tự động dọn dẹp:** Giải phóng bộ nhớ đệm KV-cache hoặc hủy model khi người đọc thoát khỏi màn hình đọc sách hoặc dừng tác vụ phân tích.

## Implementation Steps
1. [ ] Cài đặt `io.legado.app.model.nlp.Qwen25OnnxEngine` và tokenizer BPE tương ứng.
2. [ ] Cài đặt `io.legado.app.model.nlp.Rwkv6OnnxEngine` với cơ chế cập nhật trạng thái RNN.
3. [ ] Cài đặt logic Prompt Builder cho Story Memory Reasoning (Timeline, World Building).
4. [ ] Nối engine vào `LocalAiTranslationGateway` và kiểm tra dịch thử 1 đoạn văn tiên hiệp mẫu.
5. [ ] Viết Unit Test `Tier2ReasoningAndTranslationTest`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/nlp/Qwen25OnnxEngine.kt`
- `app/src/main/java/io/legado/app/model/nlp/Rwkv6OnnxEngine.kt`
- `app/src/main/java/io/legado/app/domain/usecase/TranslationStoryMemoryUseCase.kt`
- `app/src/main/java/io/legado/app/data/repository/LocalAiTranslationGateway.kt`
- `app/src/test/java/io/legado/app/model/nlp/Tier2EnginesTest.kt`
