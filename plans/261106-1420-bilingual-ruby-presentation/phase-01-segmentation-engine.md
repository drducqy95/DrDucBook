# Phase 01: Universal Segmentation & Alignment Engine (Phân Đoạn Đa Ngôn Ngữ)

Status: 🟢 Completed (100%)
Target File: `app/src/main/java/io/legado/app/help/book/BilingualContentHelper.kt`

## 1. Mục Tiêu Kỹ Thuật
- Xây dựng bộ phân tách câu & cụm câu phổ quát (**Universal Tokenizer**) hỗ trợ mọi bảng chữ cái và ngôn ngữ:
  - Nhóm CJK (Trung Quốc, Nhật Bản, Hàn Quốc).
  - Nhóm Latin & Châu Âu (Tiếng Anh, Tiếng Pháp, Tiếng Đức, Tiếng Tây Ban Nha, Tiếng Việt,...).
  - Nhóm Cyrillic (Tiếng Nga) và các hệ chữ khác.
- Tuyệt đối không dùng regex chứa look-behind không xác định (Zero Look-Behind) để đảm bảo 100% không văng lỗi trên Android ICU/ART Runtime.

## 2. Chi Tiết Thuật Toán Phân Tách Phổ Quát

### A. Tách Cụm Câu Toàn Cầu (`splitClauses`):
Dấu ngắt cụm câu được tổng hợp từ các chuẩn ngữ pháp quốc tế:
- **Dấu ngắt câu chính:**
  - Latin/Châu Âu: `.`, `!`, `?`, `;`, `:`, `…`
  - CJK: `。`, `！`, `？`, `；`, `：`, `…`
- **Dấu ngắt cụm nhịp (Clauses/Phrases):**
  - Latin/Châu Âu: `,`, ` - `, ` — `, ` – `
  - CJK: `，`, `、`
  - Nhật Bản: `・`, `〜`
  - Ả Rập (nếu có): `،`, `؛`, `؟`
- **Quy tắc bảo vệ cụm từ đặc biệt:**
  - **Bảo vệ từ viết tắt tiếng Anh:** Không ngắt câu khi gặp các từ thông dụng: `Mr.`, `Mrs.`, `Ms.`, `Dr.`, `Prof.`, `e.g.`, `i.e.`, `etc.`, `vs.`, `U.S.`, `St.`, `No.`.
  - **Bảo vệ số thực & số tiền tệ:** Không ngắt dấu chấm/phẩy giữa các chữ số (ví dụ: `3.14159`, `1,000`, `10.000đ`, `$99.99`).
  - **Bảo toàn dấu ngoặc trích dẫn quốc tế:** Tự động nuốt dấu đóng ngoặc vào cụm trước: `”`, `"`, `’`, `'`, `』`, `」`, `»`, `›`, `)`.

### B. Đối Khớp Cụm Câu Đa Cấp Độ (Hierarchical Cross-Language Alignment):
Đối với cặp ngôn ngữ bất kỳ ($L_{src} \leftrightarrow L_{tgt}$):
```mermaid
flowchart TD
    A["Đoạn văn Gốc & Đoạn văn Dịch"] --> B{"Số cụm câu (Clauses) bằng nhau?"}
    B -- Có --> C["Đối khớp 1-1 từng cụm câu (Ruby Flow / Ruby Line)"]
    B -- Không --> D{"Số câu (Sentences) bằng nhau?"}
    D -- Có --> E["Đối khớp 1-1 từng câu hoàn chỉnh"]
    D -- Không --> F["Đối chiếu toàn khối đoạn văn (Paragraph Block)"]
```
- **Ưu tiên 1 (Clause-level):** Khi số cụm khớp nhau, tạo trải nghiệm đọc Ruby mượt mà nhất (mỗi cụm từ nguyên tác đi kèm đúng nghĩa dịch).
- **Ưu tiên 2 (Sentence-level):** Khi câu ghép một ngôn ngữ được dịch thành nhiều cụm khác nhau, gom thành đối chiếu từng câu.
- **Ưu tiên 3 (Paragraph-level):** Khi cấu trúc ngữ pháp hai ngôn ngữ quá khác biệt, đối chiếu theo từng khối đoạn để tránh sai lệch ngữ nghĩa.
