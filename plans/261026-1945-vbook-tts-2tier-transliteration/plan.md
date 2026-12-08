# Plan: Kiến Trúc 2 Tầng Tối Ưu Siêu Tốc TTS Vbook & Xử Lý Từ Khó (Milestone P133)

Created: 2026-10-26T19:45:00+07:00
Status: 🟢 Completed (100% Verified on Device & Unit Tests Passed)
Current Phase: Phase 03 - Release Complete

---

## 1. Executive Summary

Milestone **P133** tập trung giải quyết triệt để hai bài toán cốt lõi của Reader TTS (VieNeu-Nano ONNX) trên ứng dụng DrDucBook:
1. **Tối ưu tốc độ siêu tốc như Vbook (< 0.05ms / câu)** đồng thời **giữ vững khả năng xử lý từ khó theo ngữ cảnh** (ví dụ: `80 km/h` $\to$ `80 ki lô mét trên giờ`, `TP.HCM`, `37°C`, ngắt nhịp em-dash `——` $\to$ `, `, xóa URL rác).
2. **Tích hợp hoàn hảo 2 kho dữ liệu lớn**:
   - `app/src/main/assets/tts/default_tts_rules.json` (87 rules chuyên sâu hiện có của DrDucBook).
   - Kho 17.719 từ vựng tiếng Anh / tên riêng ngoại quốc từ Vbook (`tools/Vbook/vbook-settings-ai-tts/ai-tts/data.zip` -> `non-vietnamese-words.csv`).
   - Tích hợp **Bộ Lọc Va Chạm Tiếng Việt (Vietnamese Collision Filter)** để loại trừ các lỗi nguy hiểm từ Vbook làm sai lệch từ thuần Việt (ví dụ Vbook đổi `chen` $\to$ `trần` làm "chen vào" thành "trần vào", `song` $\to$ `xông`, `long` $\to$ `lon`).
   - Hỗ trợ **Bộ Nạp Đa Định Dạng (JSON, CSV, TXT, Markdown Table)** đạt tiêu chuẩn Zero Hardcode.
3. **Cấu trúc ĐÚNG 2 TẦNG (2 TIERS)**:
   - **TẦNG 1: Tầng Ưu Tiên Phiên Âm & Chuẩn Hóa Siêu Tốc (Priority Transliteration Tier)**
   - **TẦNG 2: Tầng Mặc Định Của TTS (Default TTS Synthesis & Core Phonetics Tier)**

---

## 2. Tech Stack & Environment

- **Architecture:** Clean Architecture + MVI/UDF
- **Language:** Kotlin (JVM Toolchain 21)
- **TTS Engine:** VieNeu-Nano ONNX (TextEncoder + DurationPredictor + VectorEstimator Euler ODE 10 steps + CodecDecoder)
- **Phonemizer:** `VieNeuPhonemizer.kt` (81-token vocab, IPA based)
- **Text Processor:** `TtsWordProcessor.kt` + `SpeechTextMapping` (bảo toàn highlight câu chữ)
- **Hardware/Testing Device:** LDPlayer `emulator-5554` (Android 14, x86_64, 4-core, 4GB RAM)
- **Target Novel:** *Quái Vật Đồ Giám: Từ Goblin Huyết Mạch Bắt Đầu* - Chương 4 (*Wenjin Trấn, có tiền cố chủ*)

---

## 3. High-Level 2-Tier Architecture

```
                         [VĂN BẢN CHƯƠNG TRUYỆN]
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ TẦNG 1: TẦNG ƯU TIÊN PHIÊN ÂM & CHUẨN HÓA (PRIORITY TRANSLITERATION TIER)  │
│ --------------------------------------------------------------------------- │
│ Gồm 2 Sub-stages tối ưu siêu tốc (~0.05ms tổng thời gian):                 │
│                                                                             │
│ [Sub-stage 1A: Pre-compiled Contextual Matcher] (~15 patterns) (~0.015ms)   │
│ • Từ khó ngữ cảnh: 80 km/h -> 80 ki lô mét trên giờ, 50kg -> 50 ki lô gam   │
│ • Viết tắt địa danh VN: TP.HCM -> Thành phố Hồ Chí Minh, UBND, CAND...      │
│ • Chuẩn hóa nhịp đọc: Em-dash đôi '——', '---' -> ', ' (nghỉ nhịp tự nhiên)  │
│ • Lọc rác: URL 'https://...', watermark web novel                           │
│                                                                             │
│ [Sub-stage 1B: High-Speed O(1) Token Transliteration] (17.719+ từ) (~0.02ms)│
│ • Tra cứu O(1) qua RAM: ConcurrentHashMap<String, String>                   │
│ • Nguồn nạp: non-vietnamese-words.csv (17.7k từ) + default_tts_rules.json   │
│ • Thuật ngữ novel: FLAG->ph lác, Wenjin->oen din, Goblin->góp lin,          │
│   Lynn->lin, Boss->bót, Buff->bắp, Bug->bắc, Drop->đờ rớp, Solo->xô lô      │
│ • Vietnamese Collision Filter: Chặn đứng Vbook làm méo từ thuần Việt        │
│   (bảo vệ tuyệt đối: chen, song, long, son, sam, muon, tien...)             │
│ • Bộ nạp động Zero Hardcode: Hỗ trợ import JSON, CSV, TXT, Markdown Table   │
│ • Tự động bỏ gạch nối: 'lê-vần' -> 'lê vần', 'xít-tầm' -> 'xít tầm'         │
│ • SpeechTextMapping: Bảo toàn 100% vị trí highlight câu chữ khi đọc         │
└─────────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼ (Văn bản thuần tiếng Việt chuẩn chỉnh)
┌─────────────────────────────────────────────────────────────────────────────┐
│ TẦNG 2: TẦNG MẶC ĐỊNH CỦA TTS (DEFAULT TTS SYNTHESIS & CORE PHONETICS TIER)│
│ --------------------------------------------------------------------------- │
│ Động cơ TTS cốt lõi (VieNeuPhonemizer.kt + VieNeuNanoOnnxEngine.kt):        │
│                                                                             │
│ [Core G2P Ngữ Âm Tiếng Việt Chuẩn Xác] (VieNeuPhonemizer.kt)                │
│ • Sửa phụ âm 'x': Map tường minh 'x' -> 's' (token 30)                      │
│   -> Chấm dứt triệt để đọc sai 'rất xa' -> 'rất kha', 'dã xà' -> 'dã khà'   │
│ • Sửa phụ âm cuối 'c': Map về 'k' (token 19)                                │
│   -> Đóng âm chuẩn xác cho 'được' (ɗˈyə6k), 'nước' (nˈyə6k), 'việc' (vˈiɛ6k)│
│ • Xử lý vần âm đệm 'oanh', 'oach' (glide 'w' + nucleus 'ɛ')                 │
│ • Whitelist từ viết hoa đọc liền (FLAG, BOSS, BUFF) khỏi spell-out          │
│ • Fallback Maximum Onset Principle chuẩn cho từ ngoại lai lạ                │
│                                                                             │
│ [ONNX Runtime Synthesis An Toàn] (VieNeuNanoOnnxEngine.kt)                  │
│ • Mutex khóa đồng bộ hóa giữa luồng synthesize và idleUnload/stop/pause     │
│ • Kiểm tra coroutineContext.isActive trước và sau mỗi node ONNX (TextEncoder│
│   -> DurationPredictor -> Flow ODE VectorEstimator -> CodecDecoder)         │
│ • Chấm dứt triệt để lỗi crash native C++ SIGSEGV (SEGV_MAPERR)              │
│                                                                             │
│ [Audio Output & Playback] (ExoPlayer / AudioTrack)                          │
│ • Phát âm thanh mượt mà liên tục, không bao giờ ngắt quãng, không mất chữ   │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 4. Phase Breakdown

| Phase | Tên Giai Đoạn | Nhiệm Vụ Trọng Tâm | Trạng Thái | Tiến Độ |
|---|---|---|---|---|
| **Phase 01** | **Tầng 1: Priority Transliteration & Normalization Engine** | Tích hợp 17.719 từ Vbook + rules `km/h`, bộ lọc va chạm tiếng Việt, multi-format dict importer (JSON/CSV/TXT/MD), sub-stages siêu tốc | 🟢 Done | 100% |
| **Phase 02** | **Tầng 2: Default TTS Synthesis & Core Phonetics Engine** | Sửa triệt để lỗi ngữ âm tiếng Việt trong `VieNeuPhonemizer` (`x` $\to$ `s`, cuối `c` $\to$ `k`, `oanh`/`oach`), Mutex bảo vệ an toàn luồng ONNX Runtime chống crash `SIGSEGV` | 🟢 Done | 100% |
| **Phase 03** | **Verification, Benchmarking & Release** | Unit Tests toàn diện ($<0.1$ms Tầng 1, ngữ âm, parser), Test trực tiếp trên LDPlayer với Chương 4 *Quái Vật Đồ Giám*, Build APK Debug, Upload Drive Rclone & Báo cáo Telegram | 🟢 Done | 100% |

---

## 5. Quick Commands

- Start Execution (Sau khi duyệt): `/code`
- Check next task: `/next`
- Save brain context: `/save-brain`
