# Phase 03: Universal Pre-Normalization & Audio Stitcher

## Mục tiêu:
Xây dựng pipeline chuẩn hóa văn bản đồng bộ cho MỌI engine trước khi đưa vào mô hình tổng hợp, bảo đảm các trường hợp đặc biệt không bị vấp hay sót âm.

---

## Chi tiết kỹ thuật:

### 1. Universal Pre-Normalization Pipeline
Mọi văn bản trước khi vào bất kỳ engine nào (VieNeu, Piper, VITS, ZeroTTS) đều đi qua pipeline 5 bước thống nhất:
1. **Thay thế từ điển người dùng (User & Built-in Dictionary Replacement):**
   - Áp dụng các quy tắc trong `TtsWordReplaceRepository` (default + user-defined).
2. **Mở rộng số tự nhiên tiếng Việt (Natural Vietnamese Number Expansion):**
   - Đọc số tự nhiên có thứ tự hàng đơn vị, hàng chục, hàng trăm, nghìn, triệu, tỷ (`naturalNumberToVi()`).
   - Xử lý số thập phân `6. 33` $\rightarrow$ `6 phẩy 33`.
   - Xử lý phân số `1/14` $\rightarrow$ `một trên mười bốn`.
   - Xử lý phần trăm `10%` $\rightarrow$ `mười phần trăm`.
3. **Phát âm từ viết tắt & ký hiệu (Acronyms & Punctuation Sanitization):**
   - Các từ game/novel viết tắt (`VIP`, `PRO`, `BOSS`, `FLAG`, `BUFF`) giữ nguyên từ đọc.
   - Các từ viết tắt thuần (`EXP`, `MVP`, `FBI`) đánh vần tự nhiên.
   - Làm sạch ký tự Middle Dot `·`, `•` $\rightarrow$ dấu phẩy `,`.
   - Tách từ ghép có gạch nối (`ki-lô-gam` $\rightarrow$ `ki lô gam`).
4. **Xử lý khoảng lặng động (Dynamic Silence Stitcher):**
   - Nối các vế câu và câu với cosine fade 3ms ở hai mép để chống tiếng nổ (pop/click) mà không làm suy giảm phụ âm đầu câu.

### 2. File sửa đổi:
- `app/src/main/java/io/legado/app/model/tts/TtsWordProcessor.kt`
- `app/src/main/java/io/legado/app/model/tts/VieNeuPhonemizer.kt`
- `app/src/main/java/io/legado/app/model/tts/LocalTtsSynthesis.kt`
