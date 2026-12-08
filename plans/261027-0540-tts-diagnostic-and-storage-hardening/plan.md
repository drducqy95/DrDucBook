# Plan P137: Khắc Phục Triệt Để Hiện Tượng Khựng Giật Trong Đoạn & Ngừng Lâu Khi Chuyển Đoạn TTS

## 1. Bối cảnh & Yêu cầu
- **Yêu cầu từ User:**
  > "/trinity-plan Vẫn còn tình trạng ngừng lâu khi chuyển đoạn, tình trạng khựng ngắn vô lý trong đoạn gây cảm giác giật giật. Phân tích kỹ log và engine. Hoàn thiện kế hoạch"
- **Mục tiêu:**
  1. Phân tích logcat thời gian thực và cấu trúc engine để xác định chính xác nguyên nhân của 2 hiện tượng:
     - Hiện tượng A: Ngừng lâu khi chuyển đoạn (dead silence 3s - 13s giữa các đoạn).
     - Hiện tượng B: Khựng ngắn vô lý trong đoạn gây cảm giác giật giật (micro-stutters và vỡ ngữ điệu tự nhiên).
  2. Tái cấu trúc pipeline chia câu, đồng bộ bộ đệm âm thanh và luồng tổng hợp để đạt được trải nghiệm đọc sách mượt mà, liền mạch, không gián đoạn (0ms delay khi chuyển đoạn, không khựng giật giữa câu).

---

## 2. Phân Tích Kỹ Logcat & Nguyên Nhân Gốc Rễ

### 2.1. Hiện tượng B: "Khựng ngắn vô lý trong đoạn gây cảm giác giật giật"

#### Bằng chứng Logcat & Mã nguồn:
Trong logcat thực tế lúc `05:36:20`:
```text
SYNTH input='Lời này mới ra, đám người chung quanh nhao nhao dùng ánh mắt kỳ quái nhìn lại.'
SYNTH split into 3 clauses:
  [0] Lời này mới ra,
  [1] đám người chung quanh nhao nhao dùng ánh,
  [2] mắt kỳ quái nhìn lại.
```
Ngay sau đó:
```text
VieNeuNano: Synthesized 'đám người chung quan...' -> 69529 samples (2.89s)
VieNeuNano: Synthesized 'mắt kỳ quái nhìn lại....' -> 10906 samples (0.45s)
```

#### Cơ chế phát sinh lỗi:
1. **Chém đôi cụm từ tiếng Việt do ngưỡng từ quá thấp (`maxWords = 12`):**
   - Trong `TtsTextSplitter.kt`, ngưỡng `DEFAULT_MAX_CLAUSE_WORDS = 12` ép buộc chia nhỏ câu tại ranh giới khoảng trắng (whitespace) ngay cả khi **KHÔNG CÓ DẤU PHẨY**.
   - Cụm từ danh từ cố định *"ánh mắt"* bị chặt đôi: *"dùng ánh"* nằm ở vế trước, *"mắt kỳ quái"* bị đẩy sang vế sau!
2. **Chèn khoảng lặng giả tạo 120ms tại vị trí bị chặt đôi:**
   - Trong `LocalTtsSynthesis.kt` dòng 124: khi vế cắt không kết thúc bằng dấu phẩy hay dấu chấm, nhánh `else -> 0.12f` tự động chèn **120ms khoảng lặng chết** ngay giữa *"dùng ánh"* và *"mắt"*!
3. **Vỡ ngữ điệu âm học (Terminal Pitch Drop vs Onset Rise):**
   - Mô hình mạng nơ-ron (VieNeu) khi tổng hợp *"dùng ánh"* độc lập sẽ coi đây là cuối phát ngôn, hạ cao độ giọng (pitch drop).
   - Khi sang *"mắt kỳ quái nhìn lại"*, mô hình lại nâng cao độ để bắt đầu câu mới.
   - Người nghe trải nghiệm hiện tượng: giọng đọc bị rớt xuống, khựng lại 120ms một cách vô lý, rồi giật ngược lên — tạo cảm giác giật cục, cà lăm như robot ngắc ngứ.
4. **Lỗi Double-Chunking & Double-Stitching:**
   - Cả `LocalTtsSynthesis.kt` VÀ `VieNeuNanoOnnxEngine.kt` đều gọi `TtsTextSplitter.splitIntoClauses()` và cả hai đều chèn đệm im lặng `pauseSec`, gây nhân đôi các điểm khựng trong một đoạn!

---

### 2.2. Hiện tượng A: "Ngừng lâu khi chuyển đoạn" (Khoảng lặng chết từ 3.8s đến 13.4s)

#### Bằng chứng Logcat:
Trích xuất từ chuỗi phát đoạn 43 $\rightarrow$ 44:
```text
10-27 05:37:09.336 LocalTTS: [TTS-EXO] onPlaybackStateChanged: state=4, currentIdx=1, count=2, mediaId=43 (ĐOẠN 43 KẾT THÚC)
10-27 05:37:09.421 LocalTTS: playNextRequest: paragraph=44, len=282 (BẮT ĐẦU TỔNG HỢP ĐOẠN 44)
10-27 05:37:09.698 VieNeuNano: Synthesized clause 1/6 (2.65s)
10-27 05:37:12.188 VieNeuNano: Synthesized clause 2/6 (2.49s)
10-27 05:37:15.118 VieNeuNano: Synthesized clause 3/6 (2.93s)
10-27 05:37:17.523 VieNeuNano: Synthesized clause 4/6 (2.41s)
10-27 05:37:20.045 VieNeuNano: Synthesized clause 5/6 (2.52s)
10-27 05:37:22.436 VieNeuNano: Synthesized clause 6/6 (2.39s)
10-27 05:37:22.527 LocalTTS: [TTS-EXO] onMediaItemTransition: nextPara=44 (ĐOẠN 44 BẮT ĐẦU PHÁT)
```
Khoảng cách thời gian: từ `05:37:09.336` đến `05:37:22.527` = **13.191 GIÂY HOÀN TOÀN IM LẶNG!**

#### Cơ chế phát sinh lỗi:
1. **Bùng nổ tính toán mô hình (6x-8x ONNX Overhead per Paragraph):**
   - Do bị chia thành 6 vế vi mô, mỗi vế phải chạy độc lập: 1 lần Text Encoder + 1 lần Duration Predictor + 8 bước Euler ODE (8 lần Vector Estimator) + 1 lần Codec Decoder = **11 lần chạy ONNX / vế**.
   - Với 6 vế vi mô, CPU phải gánh **66 lần suy luận ONNX** cho duy nhất 1 đoạn văn!
   - Thời gian suy luận bị đội lên tới **13.1 giây**!
2. **Buffer Starvation (Cạn kiệt bộ đệm phát):**
   - Đoạn 43 chỉ phát trong 7.1 giây.
   - Nhưng đoạn 44 cần tới 13.1 giây để tổng hợp.
   - Bộ đệm âm thanh của ExoPlayer bị "cháy hàng" (Starvation). ExoPlayer rơi vào `STATE_ENDED` (state=4), tắt phần cứng âm thanh và đứng chờ trong im lặng suốt 13.2 giây cho đến khi đoạn 44 xong!
3. **Chuyển đoạn mượt mà khi đã có sẵn cache (Minh chứng đối lập):**
   - Ngược lại, tại đoạn 44 $\rightarrow$ 45 $\rightarrow$ 46 $\rightarrow$ 47 (khi tiến trình prefetch đã tích lũy kịp thời và nạp sẵn vào ExoPlayer playlist):
     `05:37:38.297` $\rightarrow$ nextPara=45 với `reason=1` (Auto transition) $\rightarrow$ **Độ trễ = 0.000 giây (Gapless hoàn hảo)**!
   - Điều này chứng minh: Chỉ cần giải phóng tải tính toán và duy trì bộ đệm prefetch trước 2 đoạn, việc chuyển đoạn sẽ mượt 100% không còn độ trễ.

---

## 3. Kiến Trúc Khắc Phục Toàn Diện

```mermaid
flowchart TD
    subgraph InputText["Văn bản Đoạn Truyện"]
        P["Đoạn văn (Paragraph)"]
    end

    subgraph SplitStrategy["Chiến Lược Chia Câu Tự Nhiên (Natural Sentence Chunking)"]
        S1["Tách theo Dấu Kết Câu (. ! ? … \n)<br/>Mỗi câu là một đơn vị ngữ điệu hoàn chỉnh"]
        S2{"Câu có chứa dấu phẩy/chấm phẩy<br/>& độ dài > 25 từ?"}
        S3["Tách tại Dấu Phẩy (, ; : — –)<br/>Chỉ tách khi có dấu ngắt ngữ pháp thực sự"]
        S4["KHÔNG CHẶT KHOẢNG TRẮNG<br/>Giữ nguyên câu tự nhiên (tối đa 30-35 từ / 160 ký tự)<br/>→ Triệt tiêu 100% tiếng khựng vô lý"]
    end

    subgraph Stitcher["Dynamic Audio Stitcher Đơn Nhất"]
        ST1["Chỉ xử lý tại LocalTtsSynthesis<br/>Loại bỏ triệt để double-chunking trong VieNeu"]
        ST2["Dấu phẩy: +90ms<br/>Dấu chấm: +180ms<br/>Nối từ (nếu có): 0ms (Cross-fade)"]
    end

    subgraph PlaybackBuffer["ExoPlayer Pipeline & Pre-buffering"]
        B1["Giảm tải ONNX: từ 66 runs xuống 12-18 runs<br/>Tốc độ tổng hợp: 13s giảm xuống 2.5s-3s"]
        B2["Prefetch Lookahead: Tổng hợp trước 3-4 đoạn<br/>Nạp sẵn vào ExoPlayer Playlist"]
        B3["Chuyển đoạn Gapless: 0ms trễ giữa các đoạn"]
    end

    P --> S1
    S1 --> S2
    S2 -- "Có" --> S3
    S2 -- "Không" --> S4
    S3 --> ST1
    S4 --> ST1
    ST1 --> ST2
    ST2 --> B1
    B1 --> B2
    B2 --> B3
```

---

## 4. Các Phase Triển Khai Chi Tiết (Milestone P137)

### Phase 01: Chuẩn Hóa Chiến Lược Tách Câu & Triệt Tiêu Khựng Giật Nội Bộ
- Cập nhật [`TtsTextSplitter.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/model/tts/TtsTextSplitter.kt):
  - **Nguyên tắc Tôn trọng Dấu câu (Punctuation-First):** Ưu tiên dấu kết câu (`. ! ? … \n`).
  - Trong một câu, chỉ ngắt tại **dấu câu ngữ pháp thực sự** (`, ; : — –`), nâng ngưỡng an toàn lên 25–30 từ / 160 ký tự (thay vì 12 từ / 75 ký tự).
  - Tuyệt đối không bẻ đôi cụm từ tiếng Việt (như *"ánh mắt"*). Nếu câu dài không dấu phẩy, chỉ ngắt ở các liên từ/ranh giới từ và chèn độ trễ **0ms**, không chèn 120ms khoảng lặng giả.
- Loại bỏ Double-Chunking: Trong [`VieNeuNanoOnnxEngine.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt), xóa bỏ việc gọi lại `splitIntoClauses()`, chỉ tổng hợp chuỗi văn bản thuần túy được bàn giao.

### Phase 02: Tối Ưu Tốc Độ Tổng Hợp & Hạ Tải Tính Toán
- Giảm số lượng vế vi mô cho mỗi đoạn từ 6–7 vế xuống còn 1–2 vế tự nhiên.
- Số lần chạy ONNX trên CPU giảm từ 66 lần xuống còn 15–20 lần/đoạn $\rightarrow$ Thời gian tổng hợp giảm từ **13.1s xuống 2.5s - 3.5s** (nhanh gấp 4 lần).
- Tốc độ tổng hợp đạt mức $3\times - 4\times$ thời gian đọc thực tế, bảo đảm prefetch luôn chạy trước playback.

### Phase 03: Bộ Đệm Khởi Động & Duy Trì Hàng Đợi Gapless (ExoPlayer Queue)
- Cập nhật [`LocalTtsReadAloudService.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt):
  - **Khởi động an toàn (Warm Start):** Khi bắt đầu đọc hoặc chuyển chương, nạp nhanh đoạn hiện tại và lập tức kích hoạt prefetch đoạn $N+1$.
  - Khi đoạn $N+1$ sẵn sàng, lập tức gọi `player.addMediaItem()` vào playlist của ExoPlayer.
  - Khi đoạn $N$ phát xong, ExoPlayer tự động chuyển sang $N+1$ với **độ trễ 0ms (Gapless)**.
  - Tối ưu hóa bộ nhớ cache: chuyển sang `context.cacheDir` nội bộ để triệt tiêu lỗi `EACCES` permission.

### Phase 04: Kiểm Thử Toàn Diện & Đo Đạc Bằng Số Liệu Thực Tế
- Chạy Unit Test kiểm tra các mẫu câu văn học phức tạp trong [`TtsTextSplitterTest.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/test/java/io/legado/app/model/tts/TtsTextSplitterTest.kt):
  - Xác nhận các cụm từ *"dùng ánh mắt kỳ quái"*, *"thôn trưởng hài lòng mắt nhìn"* không bao giờ bị cắt vụn.
- Kiểm thử thực chiến trên LDPlayer `emulator-5554`:
  - Đọc liên tục từ đoạn 38 đến đoạn 50 của truyện *"Ta Tại Võng Du Bên Trong Làm Npc"*.
  - Kiểm tra logcat: đo đạc độ trễ chuyển đoạn (đạt $< 100\text{ms}$ hoặc 0ms), kiểm tra không còn hiện tượng `STATE_ENDED` rồi chờ tổng hợp.

### Phase 05: Đóng Gói Release & Cập Nhật Hồ Sơ Dự Án
- Biên dịch Release APK (`compileAppReleaseKotlin` / `assembleAppRelease`).
- Cập nhật Second Brain, `project_progress.json` và `all_global_errors.jsonl`.

---

## 5. Tiêu Chí Nghiệm Thu (Acceptance Criteria)
1. **Trong đoạn:** Giọng đọc mượt mà, ngữ điệu tự nhiên, không có tiếng khựng 120ms vô lý giữa các từ trong cùng một vế câu.
2. **Khi chuyển đoạn:** Độ trễ chuyển giữa các đoạn văn bản đạt mức liền mạch ($< 0.1\text{s}$), không bao giờ xuất hiện khoảng lặng chết 3s–13s.
3. **Chính xác từ ngữ:** Giữ vững thành quả 100% không nuốt chữ ("mắt nhìn" phát âm đầy đủ).
4. **Logcat:** Không còn lỗi I/O `EACCES (Permission denied)`, không còn tình trạng ExoPlayer bị rỗng hàng đợi khi phát.
