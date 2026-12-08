# Phase 01: Micro-Clause Packing Algorithm in TtsTextSplitter

## 1. Mục tiêu
Loại bỏ triệt để hiện tượng vế câu quá ngắn (2–4 từ) đứng độc lập làm bùng nổ số lần suy luận ONNX và gây đứt gãy ngữ điệu.

## 2. Giải pháp Kỹ thuật
Trong `TtsTextSplitter.kt`:
Triển khai hàm `packClauses(clauses: List<String>, maxWords: Int = 24, maxChars: Int = 140, minClauseWords: Int = 6): List<String>`:
- Duyệt qua các vế tách từ `CLAUSE_REGEX`.
- Nếu `currentClause` hoặc `nextClause` có $< 6$ từ, hoặc tổng 2 vế $\le 16$ từ và $\le 100$ ký tự:
  Gộp 2 vế lại với nhau (ví dụ: *"Đương nhiên,"* + *"cũng không bài trừ..."* $\rightarrow$ 1 chunk 12 từ).
- Kết quả:
  - Giảm 50%–60% số lượng chunk cho các câu có nhiều dấu phẩy liệt kê.
  - Tốc độ tổng hợp tăng vọt gấp đôi.
  - Ngữ điệu tự nhiên, liền mạch.
