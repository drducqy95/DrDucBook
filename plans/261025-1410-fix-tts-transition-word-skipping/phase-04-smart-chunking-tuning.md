# Phase 04: Smart Chunking & Punctuation Boundary Tuning
Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Tối ưu hóa thuật toán chia chunk văn bản, nâng giới hạn ký tự an toàn và tinh chỉnh biểu thức phân tách câu để không làm vỡ lời thoại và dấu ngoặc kép.

## Implementation Steps
1. [ ] Trong `VieNeuNanoOnnxEngine.kt`:
   - Nâng `MAX_CHUNK_CHARS` từ `140` lên `220` ký tự (model VieNeu Nano hỗ trợ sequence length lên tới 256 tokens mà không bị tràn bộ nhớ).
   - Giảm số lượng chunk phải chia đôi trong các đoạn văn thông thường xuống > 70%, từ đó giảm thiểu 70% các điểm chuyển tiếp chunk.
2. [ ] Trong `TtsTextSplitter.kt`:
   - Tinh chỉnh `clauseRegex` để KHÔNG ngắt sau dấu ngoặc kép mở `"` hoặc `“` ở đầu câu thoại.
   - Giữ nguyên lời thoại nằm trọn vẹn trong một chunk nếu độ dài cho phép.
   - Tăng độ trễ ngắt giữa các chunk nối tiếp từ 80ms lên 120ms tự nhiên.

## Test Criteria
- Các đoạn văn có độ dài từ 100 đến 210 ký tự được tổng hợp trong một lần (single chunk), không bị xé vụn.
- Lời thoại mở đầu bằng dấu ngoặc kép được giữ nguyên cấu trúc, không bị ngắt cụt.
