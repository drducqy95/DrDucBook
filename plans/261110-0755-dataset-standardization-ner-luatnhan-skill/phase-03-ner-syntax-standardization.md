# Phase 03: Chuẩn Hóa Cú Pháp NER Toàn Bộ Dataset (`raw=dịch`)

Status: ⬜ Pending
Dependencies: Phase 02

## 1. Mục Tiêu (Objective)
Thực thi nghiêm ngặt yêu cầu cốt lõi của người dùng:
**"Dịch NER còn không đúng yêu cầu. NER phải theo cấu trúc raw=dịch, không chú thích, không gom nhóm dạng //"**

Loại bỏ hoàn toàn các lỗi định dạng làm bẩn bộ từ vựng huấn luyện (token pollution):
- Không lồng chú thích nhân vật ("Nam, 17 tuổi, nhân vật chính...") vào ô dịch.
- Không gom nhóm nhiều bí danh bằng dấu `//` hoặc `/` (ví dụ: `出云公主 / 楚芸 = Xuất Vân Công Chúa / Sở Vân`).
- Chuẩn hóa: Mỗi thực thể là 1 cặp đơn nhất `raw=dịch`. Nếu nhân vật có nhiều tên/danh xưng, mỗi danh xưng phải là một dòng độc lập!

## 2. Quy Chuẩn Kỹ Thuật (Golden Standard for NER)

### 2.1. Cấu Trúc Khóa Cứng (Strict Schema)
```text
[Từ tiếng Trung nguyên tác]=[Bản dịch tiếng Việt chuẩn]
```
Ví dụ SAI:
- `姜离=Khương Ly (Nam, đệ tử ngoại môn, xưng ta/hắn)` ❌ (Có chú thích)
- `出云公主 / 楚芸 = Xuất Vân Công Chúa / Sở Vân // Công chúa nước Chu` ❌ (Gom nhóm //)
- `黑崎一护=Hắc Kỳ Nhất Hộ // Ichigo` ❌ (Gom nhóm //)

Ví dụ ĐÚNG:
```text
姜离=Khương Ly
周明云=Chu Minh Vân
出云公主=Xuất Vân Công Chúa
楚芸=Sở Vân
黑崎一护=Kurosaki Ichigo
朽木露琪亚=Kuchiki Rukia
斩月=Zangetsu
```

### 2.2. Xử Lý Bảng Quan Hệ (REL) Độc Lập
Mọi thông tin về vai vế, xưng hô, ngôi thứ, bối cảnh nhân vật được chuyển trọn vẹn sang **Bảng Quan Hệ Xưng Hô (REL)**, không để lẫn vào Bảng NER.

Bảng REL chuẩn:
```markdown
| Nhân Vật A | Nhân Vật B | Vai Vế / Bối Cảnh | Chiều A -> B | Chiều B -> A |
| :--- | :--- | :--- | :--- | :--- |
| **姜离 (Khương Ly)** | **周明云 (Chu Minh Vân)** | Đồng môn ngoại môn | sư huynh / các hạ | sư đệ / tiểu nhân |
```

## 3. Các Bước Triển Khai
1. Xây dựng script `tools/clean_ner_syntax.py`:
   - Phân tích cú pháp NER của tất cả các chương hiện có.
   - Tách rời mọi cặp alias phân cách bằng `/`, `//`, `|` thành các dòng riêng biệt.
   - Loại bỏ toàn bộ phần giải thích, ghi chú trong dấu ngoặc đơn `(...)` hoặc sau `//`.
   - Áp dụng bảng từ điển tên riêng quốc tế từ Phase 02.
2. Ghi đè cập nhật định dạng chuẩn vào các file `.md` và export dataset.

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Script quét toàn bộ dataset phát hiện **0 dòng** NER chứa `//` hoặc `(chú thích)`.
- [ ] 100% các dòng NER khớp với biểu thức chính quy: `^[\u4e00-\u9fff\w\s·\-]+=[A-ZÀÁẢÃẠĂẮẰẲẴẶÂẤẦẨẪẬÈÉẺẼẸÊẾỀỂỄỆÌÍỈĨỊÒÓỎÕỌÔỐỒỔỖỘƠỚỜỞỠỢÙÚỦŨỤƯỨỪỬỮỰỲÝỶỸỴĐa-zàáảãạăắằẳẵặâấầẩẫậèéẻẽẹêếềểễệìíỉĩịòóỏõọôốồổỗộơớờởỡợùúủũụưứừửữựỳýỷỹỵđ\s\-'\.]+$`.
