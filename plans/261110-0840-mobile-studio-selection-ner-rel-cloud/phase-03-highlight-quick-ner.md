# Phase 03: Tạo Thực Thể Nhanh Từ Bôi Đen Cụm (Highlight Quick-NER & Smart Suggestion)

Status: ✅ DONE
Dependencies: Phase 02

## 1. Mục Tiêu (Objective)
Thực thi trọn vẹn yêu cầu:
**"Hoàn thiện tính năng tạo thực thể từ bôi đen cụm, có gợi ý dịch, hán việt, mapping raw"**

Cho phép người dùng khi đọc văn bản tiếng Trung [ZH] hoặc tiếng Việt [VI] trên cả mobile và desktop: chỉ cần dùng tay/chuột bôi đen một cụm từ, hệ thống sẽ tự động bật công cụ tạo thực thể với gợi ý thông minh đầy đủ.

## 2. Quy Trình Trải Nghiệm Người Dùng (UX Flow)

```mermaid
flowchart TD
    A["Bôi đen cụm từ trong văn bản (ZH hoặc VI)"] --> B["Nút nổi '🏷️ +NER' xuất hiện ngay tại vùng chọn"]
    B --> C["Chạm vào nút '🏷️ +NER' mở Quick NER Popover"]
    C --> D["Hệ thống tự động tra cứu & hiển thị gợi ý"]
    D --> E["1. Raw Hán tự (ZH)"]
    D --> F["2. Gợi ý âm Hán Việt (hanviet_dict)"]
    D --> G["3. Gợi ý bản dịch (QT Engine & International Dict)"]
    D --> H["4. Preview định dạng khóa cứng raw=dịch"]
    E & F & G & H --> I["Chạm chọn Loại Thực Thể (PER, ORG, LOC, ITEM, SKILL, REALM)"]
    I --> J["1-Click Lưu Thực Thể: Cập nhật Markdown chương & novel_knowledge_base.json"]
```

## 3. Các Thành Phần Kỹ Thuật

### 3.1. Bộ Bắt Vùng Chọn (Selection Listener)
- Lắng nghe cả `selectionchange`, `mouseup`, và `touchend`.
- Tính toán tọa độ `getBoundingClientRect()` của vùng chọn để đặt nút `🏷️ +NER` nổi ngay phía trên hoặc phía dưới ngón tay người dùng mà không che văn bản.

### 3.2. Endpoint API Gợi Ý Thực Thể (`GET /api/suggest_entity`)
- Tham số: `text` (cụm từ bôi đen), `novel` (mã bộ truyện hiện tại).
- Phản hồi JSON:
  ```json
  {
    "raw_zh": "黑崎一护",
    "hanviet": "Hắc Kỳ Nhất Hộ",
    "suggested_vi": "Kurosaki Ichigo",
    "source": "international_dict",
    "syntax_preview": "黑崎一护=Kurosaki Ichigo",
    "detected_type": "PER"
  }
  ```

### 3.3. Giao Diện Quick NER Popover
- Input `Nguyên tác (ZH)`: Tự động điền.
- Input `Bản dịch chuẩn (VI)`: Tự động điền gợi ý tốt nhất, có nút gợi ý Hán Việt nhanh (`[Hán Việt]`, `[Dịch QT]`).
- Tag chọn nhanh phân loại (`PER`, `ORG`, `LOC`, `ITEM`, `SKILL`, `REALM`).
- Hiển thị xem trước: `raw=dịch` (đảm bảo 100% tuân thủ quy chuẩn không chú thích, không gom `//`).

## 4. Tiêu Chí Kiểm Thử
- [ ] Bôi đen chữ Hán trên mobile hiển thị popover nhanh trong vòng < 100ms.
- [ ] Tự động gợi ý chuẩn xác cả Hán Việt và tên quốc tế đã được chuẩn hóa.
- [ ] Thực thể mới lưu xuất hiện ngay trên Bảng NER mà không cần tải lại trang.
