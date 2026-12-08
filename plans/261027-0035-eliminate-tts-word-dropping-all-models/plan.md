# Plan P136: Loại Bỏ Hoàn Toàn Lỗi Nuốt Chữ Cho Mọi Model TTS (VieNeu-Nano, VieNeu-Turbo, VITS, Piper, ZeroTTS)

Created: 2026-10-27T00:35:00+07:00
Status: 🟡 IN_PROGRESS
Target Devices: LDPlayer `emulator-5554` (Android 14, x86_64) & Physical Devices (`arm64-v8a`)
Package: `com.drducbook.app.debug` / `io.legato.kazusa`

---

## 1. Overview & Problem Definition

### Triệu chứng thực tế:
- Trong câu: *"Nhìn thấy tất cả mọi người vào chỗ, thôn trưởng hài lòng mắt nhìn tất cả mọi người."*
- Khi đọc bằng VieNeu TTS, bị nuốt mất từ *"mắt"* và nuốt chữ rải rác ở các câu ghép nhiều vế.

### Phân tích nguyên nhân gốc rễ (Root Causes):
1. **Mega-Chunk Packing trong TtsTextSplitter (Nguyên nhân số 1):**
   - `TtsTextSplitter` Phase 5 gom các câu/vế nhỏ lại tới ngưỡng `220 - 260` ký tự (tương đương 40 - 50 từ).
   - Mô hình Flow Matching (VieNeu-Nano 48M) sử dụng 8 bước Euler ODE. Trong không gian latent khổng lồ của 1 đoạn 40 từ ($144 \times 200 = 28,800$ chiều), các bước nhảy thô ($dt = 0.125$) làm mờ (smearing) và lướt qua các phụ âm tắc đơn tiết ngắn (`mắt`, `một`, `các`).
   - Hiện tượng **Attention Shortcut**: Khi một từ hoặc cụm từ lặp lại trong câu dài (`nhìn ... tất cả mọi người` xuất hiện 2 lần), ma trận Cross-Attention bị nhảy cóc về vị trí đầu, bỏ qua các từ nằm giữa như `mắt`.
2. **Cơ chế thời lượng Scalar (Global Duration Predictor):**
   - Khác với VITS/Piper (tính thời lượng per-phoneme bằng MAS $d_i \ge 3$ frames), VieNeu dự đoán 1 giá trị thời lượng duy nhất $\log(\text{sec})$ cho cả đoạn. Đoạn dài bị nén xuống chỉ 180ms/từ (tốc độ > 320 WPM), khiến âm thanh bị co ép quá mức.
3. **Cơ chế Vbook Engine vượt trội ở điểm nào?**
   - Vbook chia đoạn văn thành **Clause-Level** (từng vế câu độc lập tại dấu phẩy `,`, chấm phẩy `;`, hai chấm `:`), mỗi chunk chỉ **5 - 10 từ**.
   - Vbook dùng dòng VITS/Piper (`vi_north`, `vi_south`, `banmai`) có thuật toán Monotonic Alignment Search cố định thời lượng cho từng âm vị, về mặt toán học không thể nuốt chữ.

---

## 2. Kiến Trúc Giải Pháp Cho Mọi Model (Universal TTS Architecture)

```mermaid
flowchart TD
    A["Văn bản đầu vào (Paragraph)"] --> B["Universal Pre-Normalizer\n(Số, Tên riêng, Ký tự lạ, Viết tắt, Từ điển thay thế)"]
    B --> C["Clause-Level Dynamic Chunking\n(Tách vế câu tại dấu . ! ? ... , ; : —)\n(Ngưỡng vàng: 8 - 12 từ / chunk)"]
    
    C --> D{Phân phối Engine}
    
    D -->|"VieNeu-Nano (ONNX)"| E1["Native Sea-G2P Engine\n(libsea_g2p_rs.so + sea_g2p.bin)\nFallback: Parity VieNeuPhonemizer"]
    E1 --> E2["Syllable Pacing Floor\n(>= 250ms/từ)"]
    E2 --> E3["Euler ODE 8-step Flow Matching\n(Chuỗi ngắn < 40 frames -> 100% chính xác)"]
    
    D -->|"VieNeu-Turbo (audio.cpp)"| F1["Native G2P + GGUF Engine\n(Sample rate 48kHz, 16-32 steps)"]
    
    D -->|"Piper / VITS (vi_north, vi_south)"| G1["Per-Phoneme MAS Duration\n(Không bao giờ nuốt chữ)"]
    
    E3 --> H["Audio Stitcher & Dynamic Silence\n(Dấu phẩy: +100ms silence\nDấu chấm: +180ms silence\nHết đoạn: +250ms silence)"]
    F1 --> H
    G1 --> H
    
    H --> I["Audio Player Output (ExoPlayer AudioTrack)\nHighlight đồng bộ theo từng vế câu"]
```

---

## 3. Lộ Trình Triển Khai (Phases Breakdown)

| Phase | Nội dung công việc | Mục tiêu | Trạng thái |
| :--- | :--- | :--- | :--- |
| **Phase 01** | **Clause-Level Chunking & Pacing Engine** | Tinh chỉnh `TtsTextSplitter` và `VieNeuNanoOnnxEngine` cắt theo vế câu (8 - 12 từ), triệt tiêu hoàn toàn Attention Shortcut và Latent Smearing | 🟡 IN_PROGRESS |
| **Phase 02** | **Sea-G2P Native Bridge & Piper/VITS Alignment** | Kích hoạt bộ từ điển gốc `sea_g2p.bin` (62.8MB) qua JNI native; đồng bộ hỗ trợ model Piper/VITS như Vbook | ⬜ PENDING |
| **Phase 03** | **Universal Pre-Normalization & Audio Stitcher** | Chèn khoảng lặng tự nhiên (dynamic silence) giữa các vế câu; chuẩn hóa số, tên riêng, từ viết tắt trước khi vào mọi engine | ⬜ PENDING |
| **Phase 04** | **Unit Testing & LDPlayer Live Verification** | Chạy test suite JUnit; phát trực tiếp đoạn 16 chương 5 trên LDPlayer `emulator-5554`, pull WAV về máy đo phổ âm | ⬜ PENDING |
| **Phase 05** | **Release Packaging & Telegram Bot Dispatch** | Build APK Release tối ưu; cập nhật state files; gửi thông báo tiến độ hoàn tất | ⬜ PENDING |
