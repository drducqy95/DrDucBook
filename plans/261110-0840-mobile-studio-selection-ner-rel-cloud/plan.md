# Plan: Studio Hugging Face Space Toàn Năng (Chủ/Khách, Đồng Bộ HF Dataset, LLM Sinh Dataset, FLUX Sinh Bìa & Nhân Vật, Đóng Gói EPUB, Mobile UX)

- **Mã kế hoạch:** `261110-0840-mobile-studio-selection-ner-rel-cloud`
- **Milestone:** P198
- **Thời gian cập nhật:** 2026-11-10T09:00:00+07:00
- **Trạng thái:** 🟢 Completed (100% DONE)
- **Kiến trúc:** Antigravity Trinity Protocol v1.0 (Governance - Infrastructure - Knowledge)

---

## 1. Bối Cảnh & Kiến Trúc Cốt Lõi (Architecture Statement)

Người dùng yêu cầu mở rộng và hoàn thiện hệ thống Studio để tận dụng tối đa hệ sinh thái Hugging Face:
1. **Triển khai Space với cơ chế Chủ/Khách:** Khách chỉ lưu phiên và tải về (Zero Pollution), Chủ xác nhận mã bí mật (`STUDIO_OWNER_CODE`) lưu vĩnh viễn và tự động đồng bộ lên Hugging Face Dataset repository (`huggingface_hub`).
2. **Tận dụng nguồn API LLM miễn phí của Hugging Face:** Sử dụng Hugging Face Serverless Inference API với các mô hình mã nguồn mở hàng đầu (`Qwen/Qwen2.5-72B-Instruct`, `deepseek-ai/DeepSeek-R1-Distill-Qwen-32B`) để tự động dịch, tinh chỉnh văn bản, quét NER chuẩn `raw=dịch`, và gán quan hệ nhân vật hai chiều.
3. **Tận dụng API tạo ảnh miễn phí của Hugging Face (FLUX.1-schnell):**
   - **Sinh Bìa Truyện (Book Cover):** Khổ dọc 2:3 tỉ lệ vàng (1024x1536), phong cách cinematic fantasy/fiction theo thể loại truyện, sạch sẽ, không dính chữ rác hay watermark.
   - **Sinh Chân Dung Nhân Vật (Character Portraits):** Khổ 1:1 (1024x1024) dựa trên hồ sơ thực thể `PER` (ngoại hình, trang phục, khí chất, môn phái, vũ khí).
4. **Quy trình đóng gói EPUB 3 hoàn chỉnh sau khi có data sạch:**
   - Tự động tích hợp ảnh bìa vừa sinh vào `cover.xhtml`.
   - Tạo trang **"Nhân Vật Chí" (Character Gallery)** minh họa chân dung các nhân vật chính ở đầu sách.
   - Đóng gói toàn bộ 30 chương dịch sạch chuẩn typography thành file `.epub` chuẩn đọc ngay trên Legado, Apple Books, Kindle.
5. **Giao diện di động tối ưu:** Bôi đen tạo NER nhanh, gán quan hệ bằng Tag Cloud, thanh Bottom Bar thao tác 1 tay.

---

## 2. Mô Hình Kỹ Thuật Chi Tiết

```mermaid
flowchart TD
    subgraph UI["Giao Diện Studio (Mobile & Desktop Web)"]
        MobileEditor["Soạn Thảo Di Động / Split Workspace"]
        QuickNER["Bôi Đen Gợi Ý Quick-NER"]
        QuickREL["Tag Cloud Gán Quan Hệ A↔B"]
        AISuite["AI Studio: LLM Sinh Data & FLUX Sinh Ảnh"]
        EPUBBtn["Đóng Gói EPUB 3 Chuẩn"]
    end

    subgraph Server["Server Python (Port 7860 HF Space)"]
        AuthMiddleware{"Xác Thực Mã Chủ"}
        AIService["Mô-đun HF AI Service (LLM & Image)"]
        EPUBBuilder["Mô-đun EPUB 3 Builder"]
        SessionManager["Quản Lý Phiên Khách (Zero Pollution)"]
        SyncModule["HF Dataset Sync (huggingface_hub)"]
    end

    subgraph HFInf["Hugging Face Serverless Inference API"]
        LLM["Qwen2.5-72B / DeepSeek-R1 (Miễn phí)"]
        FLUX["FLUX.1-schnell / SD-3.5 (Miễn phí)"]
    end

    subgraph Storage["Lưu Trữ & Xuất Bản"]
        Disk[("Ổ cứng Space (Owner Only)")]
        HFRepo[("Hugging Face Dataset Repo")]
        ClientDownload["Tải về máy (.md, .jsonl, .epub, .png)"]
    end

    QuickNER --> Server
    QuickREL --> Server
    AISuite --> AIService
    AIService -->|Chat Completion| LLM
    AIService -->|Text-to-Image| FLUX
    EPUBBtn --> EPUBBuilder

    AuthMiddleware -->|Chế độ Khách| SessionManager --> ClientDownload
    AuthMiddleware -->|Chế độ Chủ| Disk
    Disk --> SyncModule --> HFRepo
    EPUBBuilder --> ClientDownload
```

---

## 3. Lộ Trình 6 Giai Đoạn Chi Tiết

| Phase | Tên Giai Đoạn | Mục Tiêu & Sản Phẩm Đầu Ra | Trạng Thái |
|---|---|---|---|
| **Phase 01** | **Hugging Face Space & Phân Quyền Chủ/Khách** | `Dockerfile` (Port 7860 non-root), `README.md` (metadata HF Space), xác thực mã bí mật (`STUDIO_OWNER_CODE`), session sandbox cho Khách và module sync HF Dataset (`huggingface_hub`) cho Chủ. | ✅ DONE |
| **Phase 02** | **Tối Ưu Mobile Responsive & Header Phân Quyền** | CSS `@media (max-width: 768px)`, Card xếp dọc / Tab vuốt chạm, Bottom Bar cố định, Drawer mục lục trượt, Modal nhập mã Chủ. | ✅ DONE |
| **Phase 03** | **Highlight Quick-NER & Quick-REL Tag Cloud** | Bắt sự kiện chọn chữ (mobile/desktop), nút nổi `🏷️ +NER`, API gợi ý Hán Việt & Dịch, xem trước `raw=dịch`; Tag Cloud nhân vật và vai vế tự động điền xưng hô 2 chiều. | ✅ DONE |
| **Phase 04** | **Tận Dụng API LLM Miễn Phí Của Hugging Face Sinh Dataset** | Mô-đun `tools/hf_ai_service.py` gọi Serverless Inference API (`Qwen/Qwen2.5-72B-Instruct`, `DeepSeek-R1-Distill-Qwen-32B`); API quét NER tự động chuẩn `raw=dịch`, API dịch đoạn văn và gợi ý quan hệ. | ✅ DONE |
| **Phase 05** | **Tận Dụng API Sinh Ảnh (FLUX.1) & Đóng Gói EPUB 3 Chuẩn** | Sinh bìa sách tỷ lệ 2:3 với `FLUX.1-schnell`, sinh chân dung nhân vật từ hồ sơ `PER`; mô-đun `tools/epub_builder.py` đóng gói toàn bộ chương dịch sạch kèm bìa và trang Nhân Vật Chí thành file `.epub`. | ✅ DONE |
| **Phase 06** | **Kiểm Thử Toàn Diện, Test Suite & Cập Nhật Trinity State** | Bộ test tự động kiểm tra phân quyền Chủ/Khách, gọi mock AI LLM & Image, kiểm tra đóng gói EPUB, responsive mobile, và cập nhật `project_progress.json`. | ✅ DONE |

---

## 4. Đặc Tả Chi Tiết Các Tính Năng Mới

### 4.1. Tận Dụng Nguồn API LLM Miễn Phí Hugging Face
- **Mô hình chủ đạo:** `Qwen/Qwen2.5-72B-Instruct` (mô hình mạnh nhất về tiếng Trung ↔ tiếng Việt và tri thức văn phong Á Đông) và `deepseek-ai/DeepSeek-R1-Distill-Qwen-32B` (tư duy logic vượt trội để trích xuất thực thể và quan hệ).
- **Hỗ trợ Token linh hoạt:**
  - Nếu chạy trên Space có cấu hình Secret `HF_TOKEN`: Hệ thống tự dùng token này.
  - Người dùng có thể nhập trực tiếp Hugging Face Token cá nhân (miễn phí) trong phần cài đặt của Studio.
  - Thiết kế fallback chuẩn `urllib` để chạy độc lập không bắt buộc phụ thuộc thư viện nặng.
- **Tính năng AI cho Dataset:**
  - `✨ AI Dịch & Mượt Văn Phong`: Dịch từ bản gốc tiếng Trung sang tiếng Việt tự nhiên, bám sát danh từ riêng trong từ điển.
  - `✨ AI Quét Thực Thể (NER)`: Quét tự động văn bản chương, trích xuất tất cả tên nhân vật, địa danh, công pháp, khóa cứng định dạng `raw=dịch` (không ghi chú thích, không dùng `//`).
  - `✨ AI Nhận Diện Quan Hệ (REL)`: Phân tích ngữ cảnh hội thoại để phát hiện cách xưng hô thực tế giữa các nhân vật.

### 4.2. Tận Dụng API Tạo Ảnh Miễn Phí Hugging Face (FLUX.1-schnell)
- **Mô hình chủ đạo:** `black-forest-labs/FLUX.1-schnell` (miễn phí trên Serverless Inference, sinh ảnh tốc độ 1-3 giây, chất lượng ánh sáng điện ảnh cinematic vượt trội).
- **Sinh Bìa Sách Khổ Dọc 2:3:**
  - Tự động phân tích thể loại tiểu thuyết (Tiên hiệp, Huyền huyễn, Khoa huyễn, Đô thị, Linh dị Cthulhu...).
  - Xây dựng prompt tiếng Anh giàu chi tiết nghệ thuật (ví dụ: *epic oriental xianxia fantasy novel cover art, majestic floating mountain temple, golden mystical mist, cinematic lighting, 8k resolution, masterpiece, no text, no watermark, aspect ratio 2:3*).
  - Tự động crop/scale chuẩn tỉ lệ 2:3 (`1024x1536`) và lưu vào `data/covers/{novel_id}_cover.png`.
  - Khung xem trước ngay trên giao diện Studio và cập nhật trực tiếp vào kệ sách.
- **Sinh Chân Dung Nhân Vật Khổ Vuông 1:1:**
  - Lấy thông tin từ thực thể `PER` (Tên, giới tính, cấp bậc cảnh giới, trang phục, khí chất).
  - Sinh ảnh concept art nhân vật sạch sẽ, lưu vào `data/character_portraits/{novel_id}/{entity_raw}.png`.

### 4.3. Đóng Gói EPUB 3 Chuẩn Sau Khi Có Data Sạch
- **Mô-đun `tools/epub_builder.py`:**
  - Thu thập toàn bộ 30 chương tiếng Việt đã dịch sạch (`.md`).
  - Tự động tạo cấu trúc chuẩn EPUB 3: `mimetype`, `META-INF/container.xml`, `OEBPS/content.opf`, `OEBPS/nav.xhtml`, `OEBPS/toc.ncx`.
  - Nhúng ảnh bìa vừa sinh vào trang bìa `cover.xhtml`.
  - Tạo trang đặc biệt **"Nhân Vật Chí" (Dramatis Personae)** ở đầu sách: Trình bày lưới ảnh chân dung các nhân vật chính kèm tên Hán Việt và vai trò trong truyện.
  - Thiết lập CSS Typography đẹp mắt: lề trang chuẩn, tiêu đề chương nghệ thuật, ngắt trang êm dịu.
  - Khách bấm **"Xuất Bản EPUB"** ➔ Tải ngay file `.epub` về đọc trên Legado, Kobo, Apple Books.
  - Chủ bấm ➔ Lưu file `.epub` vào Space và tự động đồng bộ lên Hugging Face Dataset.

---

## 5. Quy Chuẩn Đánh Giá Hoàn Thành (Definition of Done)

1. **Space Docker Ready:** Cung cấp đầy đủ `Dockerfile`, `README.md` (metadata port 7860), server chạy hoàn hảo trên nền tảng Hugging Face Spaces.
2. **Phân Quyền Tuyệt Đối:** Khách thao tác thoải mái, chỉ lưu tạm và tải file về máy, không gây ô nhiễm kho dữ liệu gốc; Chủ nhập mã bảo mật được quyền lưu vĩnh viễn và đồng bộ lên HF Dataset.
3. **Gọi Thành Công Free AI APIs:**
   - LLM: Tự động dịch và quét trích xuất NER đúng 100% cú pháp `raw=dịch`.
   - Image: Sinh bìa sách và chân dung nhân vật thành công bằng FLUX.1 không dính chữ rác.
4. **Xuất Bản EPUB Đạt Chuẩn:** File `.epub` mở đọc trơn tru trên trình đọc Legado, hiển thị đúng ảnh bìa và gallery nhân vật.
5. **Mobile UX 1-Chạm:** Bôi đen tạo NER nhanh và chọn gán quan hệ từ Tag Cloud mượt mà trên màn hình cảm ứng di động.
