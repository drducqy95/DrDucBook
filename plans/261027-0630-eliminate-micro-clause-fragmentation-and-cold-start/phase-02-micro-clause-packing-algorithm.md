# Phase 02: Thuật Toán Gộp Vế Vi Mô (Micro-Clause Packing) Chống Khựng Giật Trong Đoạn

## 1. Mục tiêu
- Loại bỏ hoàn toàn tình trạng khựng giật gián đoạn giữa câu do bị băm nhỏ thành các vế 2–4 từ (như *"Đương nhiên,"*, *"Ngay sau đó,"*, *"liễm khí phù,"*).
- Giảm số lượt chạy mô hình ONNX từ 3–5 lượt xuống còn 1–2 lượt cho mỗi đoạn, giảm 60% thời gian tổng hợp.

## 2. Chi tiết kỹ thuật
1. **`app/src/main/java/io/legado/app/model/tts/TtsTextSplitter.kt`:**
   - Nâng ngưỡng xét duyệt tách theo dấu phẩy từ 12 từ lên 18 từ.
   - Thêm phương thức `packClauses(rawClauses: List<String>, minWords: Int = 6, maxWords: Int = 24, maxChars: Int = 140): List<String>`:
     - Duyệt danh sách các vế được tách bằng `CLAUSE_REGEX`.
     - Nếu một vế có số từ $< 6$, gộp nó với vế kế cận.
     - Kiểm tra điều kiện trần: số từ $\le 24$ và độ dài $\le 140$ ký tự. Nếu cộng vào bị vượt trần, giữ nguyên vế hiện tại.
2. **`app/src/main/java/io/legado/app/model/tts/LocalTtsSynthesis.kt`:**
   - Điều chỉnh khoảng lặng giữa các vế khi ghép nối:
     - Dấu phẩy / chấm phẩy: 70ms – 80ms.
     - Khoảng trắng (không có dấu câu): 0ms.
