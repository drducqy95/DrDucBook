# Phase 04: Tận Dụng Nguồn API LLM Miễn Phí Của Hugging Face Để Sinh Dataset Chuẩn

Status: ✅ DONE
Dependencies: Phase 03

## 1. Mục Tiêu (Objective)
Tích hợp trực tiếp nguồn API LLM miễn phí thông qua Hugging Face Serverless Inference API để hỗ trợ tối đa quy trình biên tập và sinh dataset song ngữ Trung - Việt chất lượng cao.

---

## 2. Thiết Kế Kỹ Thuật Chi Tiết

### 2.1. Lựa Chọn Mô Hình & Cơ Chế Kết Nối
- **Mô hình chính:**
  - `Qwen/Qwen2.5-72B-Instruct`: Đứng đầu về khả năng dịch song ngữ Trung - Việt, hiểu biết sâu sắc văn phong tiểu thuyết mạng, xưng hô cổ trang và đô thị.
  - `deepseek-ai/DeepSeek-R1-Distill-Qwen-32B`: Suy luận logic cao cấp, tối ưu cho việc bóc tách thực thể và mối quan hệ phức tạp.
- **Mô-đun `tools/hf_ai_service.py`:**
  - Hỗ trợ gọi qua `huggingface_hub.InferenceClient` (nếu đã cài đặt) hoặc gọi HTTP trực tiếp qua `urllib.request` (chuẩn Python thuần, zero external pip dependency).
  - Điểm cuối: `https://api-inference.huggingface.co/models/{model_id}/v1/chat/completions` (OpenAI-compatible format) hoặc endpoint chuẩn HF Inference Router.
  - Quản lý Token: Ưu tiên `HF_TOKEN` trong biến môi trường hoặc Space Secrets; cho phép người dùng nhập token cá nhân qua giao diện Studio.

### 2.2. Các Tác Vụ Sinh Dataset (Dataset Synthesis Workflows)
1. **Dịch và Làm Mượt Văn Phong (`task: refine_translation`):**
   - Prompt chuyên sâu đưa ngữ cảnh thực thể từ `novel_knowledge_base.json` (tên nhân vật, địa danh, xưng hô đã định nghĩa).
   - Dịch đoạn văn từ Hán thô sang tiếng Việt thuần thục, không dính cấu trúc ngữ pháp ngược của tiếng Trung.
2. **Quét và Trích Xuất Thực Thể Tự Động (`task: extract_ner`):**
   - Đọc văn bản chương, tự động trích xuất toàn bộ nhân vật, địa danh, vũ khí, công pháp.
   - **Ép chuẩn 100% cú pháp `raw=dịch`**: Không ghi chú giải, không phân loại kèm sau dấu gạch chéo `//`, không để text thừa.
3. **Nhận Diện Quan Hệ Xã Hội (`task: extract_relations`):**
   - Phân tích hội thoại để phát hiện vai vế thực tế giữa các cặp nhân vật và suy ra cách xưng hô hai chiều A↔B.

### 2.3. Endpoint API Backend Trong Studio
- `POST /api/ai/llm_dataset_assist`:
  - Request: `{"novel_id": "...", "chapter_index": 1, "task": "refine_translation" | "extract_ner" | "extract_relations", "text": "...", "hf_token": "..."}`
  - Response: `{"status": "ok", "result": "...", "entities": [...], "relations": [...]}`.
