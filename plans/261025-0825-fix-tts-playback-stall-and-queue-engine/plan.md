# Plan: Fix TTS Playback Stall, ExoPlayer STATE_ENDED Queue Seek & VieNeu Nano G2P Engine

Created: 2026-10-25T08:25:00+07:00  
Updated: 2026-10-25T10:15:00+07:00  
Status: 🟡 In Progress (Awaiting User Approval)  
Target Milestone: P130  

## 1. Overview
Khắc phục toàn diện 2 vấn đề cốt lõi của tính năng đọc sách bằng giọng nói AI (VieNeu TTS Nano) trên Legado dựa trên phân tích thuật toán gốc của mô hình:
1. **Lỗi âm thanh phát ra không đúng tiếng Việt**: Mô hình VieNeu Nano có bảng từ vựng `vocab` gồm 81 tokens (chữ cái Latin không dấu, ký tự phiên âm IPA và dấu thanh). Mã nguồn hiện tại trong `VieNeuNanoOnnxEngine.kt` đưa văn bản thô (raw text) vào thẳng mô hình khiến toàn bộ nguyên âm có dấu (`á, à, ả, â, ê, ô, ơ, ư, đ...`) bị drop hoàn toàn và không có thanh điệu. Giải pháp: Xây dựng bộ chuyển đổi ngữ âm thuần Kotlin siêu nhẹ (`VieNeuPhonemizer.kt`) chuẩn hóa ký tự sang IPA và dấu thanh `2, ɜ, 4, 5, 6` mà không làm tăng dung lượng APK.
2. **Lỗi treo/đứng hình khi phát (Playback Stall)**: Tại đoạn 3 trên LDPlayer và các đoạn kế tiếp, ExoPlayer rơi vào `STATE_ENDED` khi đoạn ngắn đọc xong trước khi đoạn dài tổng hợp xong; sau đó thêm `MediaItem` mới mà không seek khiến player lập tức kết thúc lại; giải pháp: sửa lỗi seek trong `LocalTtsReadAloudService.kt`, tích hợp Warm-up Buffering nạp trước 2 đoạn, tích hợp thuật toán lấy mẫu Sway Schedule ($sway = -1.0$) cho Euler ODE 8 bước từ thuật toán gốc của VieNeu Nano.

## 2. Tech Stack & Affected Components
- **Language**: Kotlin 2.1.x (JVM Toolchain 21)
- **Audio & Media**: AndroidX Media3 (ExoPlayer 1.8.0), `LocalTtsReadAloudService.kt`, `AudioTrack`
- **Inference Engine**: ONNX Runtime Mobile, `VieNeuNanoOnnxEngine.kt`, `LocalTtsSynthesis.kt`
- **Vietnamese Phonetics**: `VieNeuPhonemizer.kt` (0 MB footprint, pure Kotlin rule-based G2P)
- **Audio Post-processing**: `trim_and_fade` (ngưỡng -40 dB silence trim, cosine fade in/out 5ms)
- **Architecture**: Clean Architecture, MVI/UDF, Multi-process IPC (`:tts_onnx` <-> Main Process)

## 3. Kiến trúc và Thuật toán Sẵn có của VieNeu TTS Nano (Algorithm Audit)
Mô hình `VieNeu-TTS v3 Nano` (48M Flow-Matching, 24 kHz) bao gồm các thành phần đã tích hợp sẵn trong assets (`app/src/main/assets/tts_models/vieneu_nano/`):
- `text_encoder.onnx`: Mã hóa chuỗi Phoneme IDs [1, L] và Style Matrix [1, 50, 256] thành context representation [1, L, 256].
- `duration_predictor.onnx`: Dự đoán thời gian phát (log-seconds) từ context, mask và speaker embedding [1, 192].
- `vector_estimator.onnx`: Mạng ước lượng vận tốc dòng chảy (flow-matching velocity network) chạy qua $N$ bước giải phương trình vi phân Euler ODE.
- `codec_decoder.onnx`: Giải mã latent [1, 144, T] thành sóng âm waveform PCM 24 kHz.
- `speaker_encoder.onnx` & `reference_encoder.onnx`: Thành phần nhân bản giọng (voice cloning) trích xuất x-vector 192 chiều và style tokens 50x256.
- `constants.npz`: Chứa `null_spk` [1, 192], `null_style` [1, 50, 256], `latent_mean` [24], `latent_std` [24], `latent_scale`.
- `voices_v3_nano.json`: Danh mục 11 giọng đọc chuẩn (Adam, Ái Hân, Mỹ Duyên, Đức Trí, Hữu Quân, Xuân Tiên, Mai Anh, Trúc Ly, Anh Khôi, Minh Quân, Mạnh Dũng).

### Các thuật toán trọng tâm cần chuẩn hóa:
1. **Thuật toán Phiên âm (G2P & Tone Transliteration)**:
   - Dữ liệu train của VieNeu yêu cầu chuỗi ngữ âm IPA + thanh điệu (`2, ɜ, 4, 5, 6`), ví dụ `"Liên tục năm năm Super Bowl"` $\to$ `lˈiɛn t̪ˈu6c nˈam nˈam sˈuːpɚ bˈoʊl`.
   - `VieNeuPhonemizer.kt` thực thi chuyển đổi đơn định hướng 100% bằng quy tắc ngữ âm tiếng Việt, triệt tiêu việc phải mang theo file binary 60MB.
2. **Thuật toán Chia chunk ($\le 140$ chars)**:
   - VieNeu Nano được huấn luyện trên các đoạn âm thanh $\le 15$ giây. Thiết lập `MAX_CHUNK_CHARS = 140` với ngắt câu thông minh để tránh drift âm thanh.
3. **Thuật toán Sway Sampling ($sway = -1.0$) cho Euler ODE**:
   - $u \in [0, 1]$, $tg(u) = u + sway \cdot (\cos(\frac{\pi}{2} u) - 1 + u)$. Mật độ lấy mẫu tập trung vào 2 đầu biên, cho phép giảm từ 10 bước xuống 8 bước mà chất lượng âm thanh vẫn tròn vành rõ chữ, giảm 30-40% thời gian xử lý CPU.
4. **Thuật toán Cắt mép biên & Fade Cosine (`trim_and_fade`)**:
   - Quét cắt khoảng lặng model tự sinh ở đầu và cuối clip (ngưỡng -40 dB), đệm 30ms và áp dụng hàm cosine ramp 5ms (120 samples tại 24kHz) ở hai đầu để không bị tiếng "bụp" (click/pop) khi ghép các chunk.
5. **Thuật toán Điều phối ExoPlayer**:
   - Khi ở `STATE_ENDED`, tự động `seekToDefaultPosition(newIndex)` trước khi `prepare(); play()` để chuyển tiếp đoạn văn mượt mà, không bị kẹt hàng đợi.

## 4. Phases & Roadmap

| Phase | Name | Description | Status | Progress |
|---|---|---|---|---|
| **00** | Vietnamese G2P & Tone Phonemizer | Xây dựng `VieNeuPhonemizer.kt` chuẩn ngữ âm tiếng Việt (tách thanh điệu `2, ɜ, 4, 5, 6`, chuyển nguyên âm/phụ âm sang IPA `ŋ, ɲ, ɗ, ɣ, ʐ, ˈ, ː`), tích hợp vào `VieNeuNanoOnnxEngine` loại bỏ 100% tình trạng mất chữ tiếng Việt | ⬜ Pending | 0% |
| **01** | ExoPlayer Queue & STATE_ENDED Seek Fix | Sửa triệt để cơ chế nạp MediaItem khi ở `STATE_ENDED`: tự động seek sang target index, đồng bộ `nowSpeak`, kích hoạt tracking progress | ⬜ Pending | 0% |
| **02** | Cold-Start Warm-up Buffering Engine | Nạp trước tối thiểu 2 đoạn văn (hoặc >= 5 giây audio) trước khi bắt đầu phát đoạn đầu tiên của chương; hiển thị trạng thái chuẩn bị mượt mà | ⬜ Pending | 0% |
| **03** | Smart Prefetch Supervisor & Non-blocking Mutex | Không hủy prefetch nếu đang tổng hợp đoạn liền kề; tái sử dụng kết quả thay vì hủy bỏ; tách biệt hàng đợi phát và hàng đợi nạp trước | ⬜ Pending | 0% |
| **04** | VieNeu Flow Matching Step Tuning (ODE 8-steps + Sway) | Tinh chỉnh Euler ODE từ 10 bước xuống 8 bước kèm Sway Schedule ($sway = -1.0$), `trim_and_fade` cosine 5ms, giảm thời gian sinh âm thanh 25-35%, giảm tải CPU | ⬜ Pending | 0% |
| **05** | Diagnostic Logging & State Instrumentation | Thêm logcat có cấu trúc cho mọi state transition, currentMediaId, mediaItemCount, buffer latency | ⬜ Pending | 0% |
| **06** | End-to-End Verification on LDPlayer | Kiểm thử thực tế trên LDPlayer emulator-5554: đọc liên tục từ đoạn 1 đến hết chương, kiểm tra phát âm tiếng Việt chuẩn và không bị khựng | ⬜ Pending | 0% |
| **07** | Release & Distribution | Build APK Debug mới, tải lên Google Drive qua Rclone, gửi Release Card tới Telegram databasedrduc | ⬜ Pending | 0% |

## 5. Quick Commands
- Chạy implementation sau khi user duyệt: `/code phase-00`
- Kiểm tra tiến độ: `/next`
- Lưu context dài hạn: `/save-brain`
