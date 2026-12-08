# Phase 2: Nâng Cấp `TtsTextSplitter` & Bảo Vệ Ranh Giới Từ

## 1. Mục Tiêu
Đảm bảo các đoạn văn dài khi được chia nhỏ thành các chunk qua `TtsTextSplitter.kt` không bao giờ bị cắt vụn câu ở các vị trí nhạy cảm (số thập phân, tên viết tắt, tỷ lệ, trích dẫn hội thoại), ngăn ngừa tình trạng mất chữ hoặc nuốt âm giữa các chunk.

## 2. Chi Tiết Các Điểm Nâng Cấp

### 2.1. Cải Tiến Regex Ngắt Câu Trong `TtsTextSplitter.kt`
- Hiện trạng: Ngắt câu có thể bị nhầm lẫn khi gặp dấu chấm trong số thập phân (`6. 33`), tỷ lệ (`1/14`), viết tắt (`Dr.`, `TP.HCM`, `v.v.`).
- Cải tiến: Bổ sung negative lookbehind và lookahead:
  ```kotlin
  // Không ngắt câu nếu dấu chấm đứng giữa hai chữ số hoặc nằm trong từ viết tắt thông dụng
  val sentenceRegex = Regex("""(?<!\b(?:TP|UBND|CAND|BS|ThS|TS|PGS|GS|Dr|Mr|Mrs|Ms))\s*(?:(?<=[.!?;\n…。！？；])|(?<=[.!?;\n…。！？；]["'”’»]))(?![.!?;\n…。！？；\d])\s+""")
  ```

### 2.2. Ghép Nối Âm Thanh Gapless Giữa Các Chunk
- Trong `VieNeuNanoOnnxEngine.kt`:
  Khi một đoạn văn được ghép từ nhiều chunk âm thanh:
  ```kotlin
  val chunks = TtsTextSplitter.splitIntoChunks(text, MAX_CHUNK_CHARS)
  val list = ArrayList<FloatArray>(chunks.size * 2)
  for ((idx, chunk) in chunks.withIndex()) {
      val part = synthesize(chunk, voiceId, speed)
      list.add(part)
      if (idx < chunks.lastIndex) {
          // Nghỉ nhịp thở ngắn tự nhiên giữa 2 câu (80ms silence = 1920 samples @ 24kHz)
          list.add(FloatArray(1920))
      }
  }
  ```
  Tránh việc pause quá dài (trước đây có thể lên tới 250-400ms) làm người nghe có cảm giác bị khựng hoặc đứt mạch từ.
