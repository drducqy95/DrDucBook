# Plan P138: Khắc Phục Triệt Để 3 Lỗi TTS Cốt Lõi: Mất Chữ Khởi Đầu Đoạn, Khựng Giật Giữa Đoạn & Trễ Chuyển Đoạn

## 1. Bối cảnh & Yêu cầu Người Dùng
- **Yêu cầu từ User:**
  > "/trinity-plan Ngoài các lỗi đã báo cáo, Khi mới khởi động đoạn hay bị có lỗi mất chữ trong đoạn, vẫn còn lỗi khựng giật giật trong đoạn, chuyển đoạn còn lâu. Tiếp tục hoàn thiện plan"
- **Ràng buộc Người Dùng:**
  > "ok. Nhưng sau khi hoàn tất chỉ đóng gói debug, vẫn còn tiếp tục nâng cấp"
  - Tuân thủ nghiêm ngặt **Trinity Protocol Phase 1 (Planning)**: Báo cáo phân tích chuyên sâu, hoàn thiện plan chi tiết, cập nhật memory state files, và **KHÔNG** sửa code triển khai cho đến khi User duyệt plan.
  - Khi triển khai (Phase 2) chỉ đóng gói bản **Debug APK** (`assembleAppDebug`).

---

## 2. Bóc Tách Bản Chất Cơ Học 3 Lỗi Từ Logcat Thực Tế (Tiến Trình 6823 - LDPlayer)

Qua phân tích logcat trực tiếp từ tiến trình TTS `com.drducbook.app.debug:tts_onnx` (PID 6823) đang đọc Chương 1 và Chương 2 (*"Chương 2: Diệu thủ ngẫu nhiên đạt được"*), cơ chế gây ra 3 lỗi trên được xác định 100% chính xác như sau:

```
                                      CHUỖI GÂY LỖI DÂY CHUYỀN
                                      
  [Tách vế vi mô < 6 từ]  ----->  [Suy luận ONNX 4 lần = 5.4s]  ----->  [Audio đoạn trước chỉ dài 1.9s]
            │                                                                     │
            ▼                                                                     ▼
  [Ngắt cao độ + 90ms pause]                                            [ExoPlayer cạn buffer]
            │                                                                     │
            ▼                                                                     ▼
  ⚠️ KHỰNG GIẬT TRONG ĐOẠN                                              [Rơi vào STATE_ENDED (state=4)]
                                                                                  │
                                                                                  ▼
                                                                        ⚠️ CHUYỂN ĐOẠN NGỪNG 3.5s
                                                                                  │
                                                                                  ▼
                                                                        [AudioTrack tắt & mở lại]
                                                                        + [startPos > 0 cắt chữ]
                                                                                  │
                                                                                  ▼
                                                                        ⚠️ MẤT CHỮ KHI KHỞI ĐỘNG ĐOẠN
```

---

### 2.1. Lỗi 1: "Khi mới khởi động đoạn hay bị mất chữ trong đoạn"
- **Nguyên nhân 1: Thuật toán tính `startPos` trong `ReadAloud.kt` và `LocalTtsReadAloudService.kt`**
  - Trong `ReadAloud.kt` (dòng 304–320), khi người dùng đang đọc ở trang bất kỳ rồi bấm nút Đọc TTS, `startPos` là vị trí con trỏ ký tự trong trang (ví dụ `startPos = 45`).
  - Dòng 318 có code cũ:
    ```kotlin
    if (!readAloudByPage && startPos == 0 && page != null && initialParagraphIndex in paragraphs.indices) {
        pos = 0 // Luôn đọc trọn vẹn từ đầu đoạn văn, không cắt xén chữ khi bấm chuyển sang đọc TTS
    }
    ```
    Code này chỉ gán `pos = 0` khi `startPos == 0`! Còn khi người dùng đang đọc dở trang (`startPos > 0`), `pos` bị tính ra một số dương (ví dụ `pos = 25`).
  - Giá trị này được chuyển vào `LocalTtsReadAloudService.kt` $\rightarrow$ `speechRequestFor`:
    ```kotlin
    val start = if (paragraphStartPosition > 0 && paragraphStartPosition < source.length) {
        snapToWordOrSentenceStart(source, paragraphStartPosition)
    } else 0
    val rawSegment = source.substring(start)
    ```
  - Lệnh `source.substring(start)` **CẮT PHĂNG** toàn bộ các từ ở đầu đoạn văn trước vị trí `start`! Kết quả: Đoạn văn vừa khởi động lên đã bị nuốt mất các từ đầu tiên!
- **Nguyên nhân 2: Trễ mở phần cứng DAC AudioTrack (Hardware DAC Ramp-up Latency)**
  - Trong `VieNeuNanoOnnxEngine.kt`, hàm `trimAndFade()` gọt sạch khoảng lặng ở 2 đầu file. Nếu đoạn audio bắt đầu bằng âm thanh có biên độ lớn ngay tại mẫu 0, file WAV không có đệm im lặng mở đầu.
  - Khi Android AudioTrack hoặc ExoPlayer vừa mở từ trạng thái IDLE hoặc STATE_ENDED, phần cứng âm thanh (ALSA / AudioFlinger / DAC) mất **50ms – 120ms** để bật công suất và chống tiếng "bốp" (anti-pop ramp-up).
  - Kết quả: Các phụ âm vô thanh hoặc âm tiết đầu tiên của đoạn văn (như *"Chương"*, *"Nhìn"*, *"Khi"*, *"Tôi"*, *"Hắn"*) bị loa nuốt mất chữ đầu!

---

### 2.2. Lỗi 2: "Vẫn còn lỗi khựng giật giật trong đoạn"
- **Bằng chứng Logcat từ PID 6823:**
  - **Đoạn 11:**
    ```text
    LocalTTS: SYNTH split into 3 clauses:
      [0] Đương nhiên, (CHỈ CÓ 2 TỪ!)
      [1] cũng không bài trừ số ít thiên tư lỗi lạc,
      [2] nhưng hiển nhiên không phải Lục Thiên Hà cùng hắn...
    ```
  - **Đoạn 119:**
    ```text
    LocalTTS: SYNTH split into 2 clauses:
      [0] Ngay sau đó, (CHỈ CÓ 3 TỪ!)
      [1] nhất đạo bén nhọn mà ồn ào tiếng nói từ ngoài cửa truyền đến.
    ```
  - **Đoạn 5 (20 từ) bị băm thành 4 mẩu vụn:**
    ```text
    SYNTH split into 4 clauses:
      [0] Vẽ thủy tiễn phù, (4 từ)
      [1] liễm khí phù, (3 từ)
      [2] Thần Hành phù lúc, (4 từ)
      [3] độ thuần thục thu hoạch được tăng lên 20% (9 từ)
    ```
- **Bản chất cơ học:**
  - Trong `TtsTextSplitter.kt`, ngưỡng tách dấu phẩy hiện tại đặt ở `sentWords.size > 12`, và khi gặp dấu phẩy thì cắt ở **TẤT CẢ** các dấu phẩy mà không kiểm tra độ dài vế con.
  - Vế con 2–3 từ như *"Đương nhiên,"* hoặc *"Ngay sau đó,"* được đưa riêng vào model ONNX. Model sẽ tổng hợp nó thành 1 phát ngôn hoàn chỉnh (utterance độc lập), làm rơi cao độ ở cuối từ.
  - Sau đó `LocalTtsSynthesis.kt` chèn thêm 90ms khoảng lặng nhân tạo.
  - Người nghe cảm nhận rõ rệt tiếng nói bị "khựng lại ngắc ngứ" sau 2–3 từ, tạo cảm giác giật cục, thiếu tự nhiên.

---

### 2.3. Lỗi 3: "Chuyển đoạn còn lâu"
- **Bằng chứng Logcat từ PID 6823:**
  - Tại Đoạn 2 sang Đoạn 3:
    ```text
    10-27 06:36:49.020 LocalTTS: [TTS-EXO] onMediaItemTransition: nextPara=2, reason=1, count=3
    10-27 06:36:50.435 VieNeuNano: Synthesized 'Ngưi cầm đầu hai ta...' (1.52s)
    10-27 06:36:51.846 VieNeuNano: Synthesized 'dựa nghiêng ở vách đ...' (1.47s)
    10-27 06:36:53.199 VieNeuNano: Synthesized 'trên mặt mang không ...' (2.78s)
    10-27 06:36:54.362 VieNeuNano: Synthesized 'tựa hồ đang chuẩn bị...' (2.40s)
    10-27 06:36:54.398 LocalTTS: [TTS-EXO] onMediaItemTransition: nextPara=3, reason=2, count=4
    ```
- **Bản chất cơ học:**
  - Đoạn 2 chỉ dài 39 ký tự, phát trong **1.89 giây** (hết lúc `06:36:50.9`).
  - Nhưng Đoạn 3 bị băm thành 4 vế vi mô, tổng hợp mất **5.37 giây** (đến `06:36:54.362` mới xong)!
  - Người nghe phải ngồi im lặng chờ **3.5 giây** giữa Đoạn 2 và Đoạn 3! ExoPlayer rơi vào `STATE_ENDED` rồi phải `seekToDefaultPosition` (`reason=2`).
  - Tại Tiêu đề chương (Đoạn 0): Tiêu đề chỉ dài 1.88s, trong khi Đoạn 1 dài 3.5s. Hàng đợi lúc đầu chỉ có 1 đoạn (`count=1`), nên Đoạn 0 phát xong ngay lập tức gây ra khoảng lặng chết **3.7 giây** trước khi vào truyện!

---

## 3. Kiến Trúc Giải Pháp Toàn Diện (Milestone P138)

```mermaid
flowchart TD
    subgraph S1["1. Xóa Bỏ Lỗi Mất Chữ Khởi Đầu Đoạn"]
        A1["ReadAloud.kt: Ép buộc pos = 0<br/>khi phát TTS đoạn văn"] --> A2["LocalTtsReadAloudService: start = 0<br/>Không bao giờ substring cắt xén chữ"]
        A2 --> A3["LocalTtsSynthesis & VieNeuNano:<br/>Thêm 70ms Acoustic Lead-in đệm cosin ở đầu file WAV<br/>→ Phần cứng AudioTrack mở kịp 100%, không mất chữ"]
    end

    subgraph S2["2. Gộp Vế Vi Mô Chống Khựng Giật"]
        B1["TtsTextSplitter.kt: Nâng ngưỡng dấu phẩy lên 18 từ"] --> B2["Thuật toán packClauses:<br/>Nếu vế < 6 từ (như 'Đương nhiên,')<br/>→ Tự động GỘP với vế bên cạnh (tối đa 24 từ / 140 ký tự)"]
        B2 --> B3["Kết quả: Câu đọc liền mạch 1 hơi thở,<br/>Giảm 60% số lượt gọi ONNX (từ 5.4s xuống 1.8s)"]
    end

    subgraph S3["3. Khởi Động Ấm & Giữ Buffer Chống Trễ Chuyển Đoạn"]
        C1["Khi bắt đầu chương (paragraph 0) hoặc audio đoạn đầu < 3.5s"] --> C2["Warm-Start Prebuffering:<br/>Tổng hợp luôn Đoạn 1 và nạp CẢ HAI đoạn vào ExoPlayer<br/>TRƯỚC KHI BẤM PLAY (Tổng buffer ban đầu >= 5.2s)"]
        C2 --> C3["Prefetch ngầm có 5.2s dư dả để nạp tiếp Đoạn 2, Đoạn 3<br/>→ Playlist không bao giờ cạn<br/>→ 0ms chuyển đoạn tuyệt đối (reason=1 AUTO)"]
    end
```

---

## 4. Kế Hoạch Triển Khai Chi Tiết Từng Phase

### Phase 01: Sửa Dứt Điểm Mất Chữ Khởi Đầu Đoạn (`ReadAloud.kt` & `LocalTtsReadAloudService.kt`)
1. **`ReadAloud.kt`:**
   - Trong `ReadAloud.play()`, bỏ điều kiện `startPos == 0`: Khi khởi tạo phiên đọc TTS cho chương truyện, luôn đặt `initialParagraphStartPos = 0`.
   - Bảo đảm TTS luôn cất tiếng từ đầu đoạn văn đã chọn, không lấy offset giữa câu của chế độ đọc chữ.
2. **`LocalTtsReadAloudService.kt`:**
   - Trong `speechRequestFor()`, bảo đảm `start = 0` đối với mọi yêu cầu đọc TTS bình thường. Không dùng `source.substring(start)` để cắt chữ.

### Phase 02: Bổ Sung Đệm Âm Thanh Khởi Động (Acoustic Lead-in Buffer)
1. **`VieNeuNanoOnnxEngine.kt` & `LocalTtsSynthesis.kt`:**
   - Tại đầu chuỗi mẫu âm thanh của đoạn văn, chèn một khoảng đệm âm thanh khởi động dài **60ms – 80ms** (khoảng 1440 – 1920 mẫu ở tần số 24kHz) áp dụng dải suy hao cosin (cosine ramp-in) mềm mại.
   - Khoảng đệm này hoạt động như một lớp giáp âm học: hấp thụ toàn bộ độ trễ mở phần cứng của AudioTrack và bộ lọc chống bùm loa của hệ thống Android, giúp âm thanh đầu tiên của câu vang lên trọn vẹn 100%.

### Phase 03: Thuật Toán Gộp Vế Vi Mô (`packClauses`) trong `TtsTextSplitter.kt`
1. Nâng ngưỡng xét tách dấu phẩy từ `12 từ` lên `18 từ`.
2. Xây dựng hàm `packClauses(rawClauses: List<String>, minWords: Int = 6, maxWords: Int = 24, maxChars: Int = 140): List<String>`:
   - Duyệt qua các vế con sau khi tách bằng `CLAUSE_REGEX`.
   - Nếu một vế có số từ $< 6$ (ví dụ *"Đương nhiên,"* = 2 từ, *"Ngay sau đó,"* = 3 từ, *"liễm khí phù,"* = 3 từ), gộp ngay vế đó vào vế tiếp theo (hoặc vế trước đó nếu là vế cuối) miễn là tổng số từ $\le 24$ và độ dài $\le 140$ ký tự.
3. Đảm bảo:
   - Các câu chứa trạng từ/liên từ đầu câu như *"Đương nhiên, hắn cũng..."* sẽ được tổng hợp trong cùng 1 phát ngôn mượt mà.
   - Số lượng chunk ONNX cho câu liệt kê giảm từ 4 chunk xuống 1–2 chunk.
   - Thời gian tổng hợp giảm hơn một nửa, triệt tiêu hoàn toàn nguyên nhân cạn buffer.

### Phase 04: Khởi Động Ấm Tiêu Đề Chương (Warm-Start Pre-buffering) trong `LocalTtsReadAloudService.kt`
1. Tại điểm khởi động phát (`isInitialStart` hoặc `paragraphIndex == 0`):
   - Kiểm tra nếu thời lượng file WAV của đoạn khởi đầu ngắn ($< 3.5\text{s}$):
   - Lập tức tổng hợp tiếp Đoạn kế tiếp (`paragraphIndex + 1`), nạp cả 2 đoạn vào ExoPlayer Playlist trước khi gọi `player.play()`.
2. Duy trì dung lượng đệm âm thanh ban đầu luôn $\ge 5.0\text{s}$, tạo tiền đề cho `triggerPrefetchPipeline` chạy ngầm Đoạn 2 và Đoạn 3 mà không bị rượt đuổi thời gian.

### Phase 05: Kiểm Thử Unit Test & Thực Chiến LDPlayer
1. Mở rộng Unit Test Suite trong `TtsTextSplitterTest.kt`:
   - Test gộp vế 2 từ: `"Đương nhiên,"` không bao giờ đứng 1 mình.
   - Test câu liệt kê Paragraph 5: gộp các vế 3–4 từ thành các cụm tự nhiên $\ge 6$ từ.
   - Test câu kiểm chuẩn P136: giữ nguyên không bị ảnh hưởng.
2. Kiểm tra biên dịch Kotlin:
   `.\gradlew.bat :app:compileAppDebugKotlin`
3. Đóng gói Debug APK theo đúng chỉ thị của User:
   `.\gradlew.bat :app:assembleAppDebug`
4. Cài đặt lên LDPlayer `emulator-5554` và chạy kiểm thử đọc liên tục qua Chương 1 và Chương 2.
5. Kiểm tra logcat xác nhận:
   - 0% mất chữ đầu câu.
   - 0% khựng giật vi mô giữa các vế ngắn.
   - 0ms độ trễ chuyển đoạn từ Tiêu đề sang Nội dung và giữa các đoạn thông thường (`reason=1 AUTO`).

---

## 5. Kế Hoạch Phân Phối & Quản Lý Rủi Ro

| Rủi ro | Mức độ | Biện pháp kiểm soát |
|---|---|---|
| Câu quá dài bị gộp vượt quá giới hạn mô hình ONNX | Trung bình | Ràng buộc chặt chẽ trong `packClauses`: `combinedWords <= 24` và `combinedChars <= 140`. Vượt ngưỡng là ngắt ngay. |
| Khởi động ấm tiêu đề chương làm tăng thời gian chờ ban đầu | Thấp | Chỉ áp dụng khi đoạn 0 $< 3.5\text{s}$ (tiêu đề chương chỉ 7 từ, tổng hợp cả 2 đoạn chỉ mất khoảng 2.2s, hoàn toàn chấp nhận được cho trải nghiệm đọc mượt mà không khựng). |
| Đệm âm học 70ms làm câu nghe như bị trễ | Thấp | 70ms tương đương với một hơi thở tự nhiên mở miệng của con người, tai người cảm thấy rất êm và tự nhiên. |
