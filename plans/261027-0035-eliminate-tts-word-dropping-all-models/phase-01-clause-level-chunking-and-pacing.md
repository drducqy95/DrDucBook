# Phase 01: Clause-Level Chunking & Syllable Pacing Engine

## Mục tiêu:
Cải tổ cơ chế phân đoạn văn bản của `TtsTextSplitter.kt` và thời lượng trong `VieNeuNanoOnnxEngine.kt` để giải quyết dứt điểm hiện tượng Attention Shortcut và Latent Smearing gây mất chữ.

---

## Chi tiết kỹ thuật:

### 1. `TtsTextSplitter.kt` - Bổ sung chế độ Clause-Level Chunking
- **Hiện trạng:**
  - `splitIntoChunks(text, maxChars = 260)` gom các câu nhỏ lại với nhau miễn là tổng chiều dài $\le 260$ ký tự (Phase 5 Packing).
  - Một câu dài 18 - 25 từ có nhiều dấu phẩy bị ép thành 1 khối duy nhất.
- **Giải pháp:**
  - Bổ sung hàm `splitIntoClauses(text: String, maxWordsPerChunk: Int = 12)`:
    1. Tách theo dấu kết thúc câu: `.`, `!`, `?`, `…`, `\n`.
    2. Nếu một câu có chứa dấu ngắt vế (`,`, `;`, `:`, `—`, `–`): Tách độc lập thành các vế câu riêng biệt.
    3. Giữ lại dấu câu ở cuối mỗi vế để mô hình nhận diện ngữ điệu cuối câu (ví dụ vế 1 kết thúc bằng `,`, vế 2 kết thúc bằng `.`).
    4. Không tự tiện gộp (pack) các vế câu lại với nhau nếu vế câu đã mang đủ ý nghĩa ngữ pháp ($\ge 4$ từ).

### 2. `VieNeuNanoOnnxEngine.kt` - Áp dụng Clause-Level Chunking & Nối Âm Mượt Mà
- Với mỗi vế câu:
  - Độ dài chuỗi âm vị chỉ khoảng $20 - 35$ ký tự $\rightarrow$ $T = 25 - 38$ frames ($1.6\text{s} - 2.4\text{s}$).
  - Euler ODE 8 bước giải quyết không gian $144 \times 30 = 4,320$ chiều cực kỳ chính xác, không bao giờ bị nhảy cóc (attention shortcut).
  - Từ ngắn như `mắt` (`mˈaɜt̪`) được bao bọc bởi context ngắn, phát âm chuẩn 100%.
- Giữa các vế câu:
  - Nếu kết thúc bằng `,` hoặc `;`: Chèn silence đệm $100\text{ms}$ ($2,400$ samples ở 24kHz).
  - Nếu kết thúc bằng `.`, `!`, `?`: Chèn silence đệm $180\text{ms}$ ($4,320$ samples ở 24kHz).
  - Không còn hiện tượng các câu dính chùm vào nhau hoặc đọc quá gấp gáp.

### 3. File sửa đổi:
- `app/src/main/java/io/legado/app/model/tts/TtsTextSplitter.kt`
- `app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt`
- `app/src/test/java/io/legado/app/model/tts/TtsTextSplitterTest.kt`
