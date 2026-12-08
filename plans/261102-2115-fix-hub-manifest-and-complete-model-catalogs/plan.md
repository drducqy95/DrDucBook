# Plan: Khắc Phục Lỗi Hiển Thị Hub Dữ Liệu Ngoại Tuyến & Nạp Toàn Diện Danh Mục Model (Milestone P162)

Created: 2026-11-02T21:15:00+07:00
Status: 🟡 In Progress

## 1. Overview & Root Cause Analysis
- **Vấn đề người dùng phản ánh**:
  * Giao diện UI "Gói dữ liệu ngoại tuyến" hoàn toàn không có:
    1. Dịch máy NMT Hachimi (`nmt_hachimi_onnx`, `nmt_hachimi_qt_onnx`).
    2. Các gói TTS Piper (21 giọng chuẩn).
    3. Mô hình Valtec VITS (`tts_valtec_vi`).
    4. ZeroTTS Base & Voices pack (`tts_zerotts_base`, `tts_zerotts_voices_pack`).
    5. Local AI Qwen 2.5 0.5B (`local_ai_qwen2_5_0_5b_instruct`).
- **Nguyên nhân cốt lõi (Root Cause)**:
  1. **Cache Stale Lock**: Thiết bị đã lưu trữ tệp cache `cache/hf_manifest/manifest_Drduc_Legadofork.json` từ phiên bản cũ chỉ chứa 9 gói.
  2. **Nuốt Fallback khi có Cache**: `HuggingFaceAssetDownloader.fetchManifest()` khi gặp lỗi mạng/401 Unauthorized từ kho cá nhân đã ưu tiên đọc tệp cache cũ thay vì kiểm tra phiên bản với `getFallbackManifest()`.
  3. **Thiếu cơ chế Merge Manifest**: Không có thuật toán hợp nhất (Manifest Union / Merge by ID). Nếu remote hoặc cache chỉ có một phần danh mục, nó ghi đè hoàn toàn làm biến mất các gói cơ bản của ứng dụng.
  4. **Danh mục Fallback còn thiếu sót**:
     - `getFallbackManifest()` trước đó mới chỉ đưa vào 5 giọng Piper mẫu thay vì trọn bộ 21 giọng đọc Piper Việt Nam từ `ExternalAssetCatalog`.
     - Chưa bổ sung model nhẹ `local_ai_qwen2_5_0_5b_instruct` (GGUF ~390 MB) cho các thiết bị RAM < 6GB.

---

## 2. Phases & Tasks

| Phase | Tên Giai Đoạn | Mục Tiêu & File Tác Động | Trạng Thái |
|---|---|---|---|
| **Phase 1** | Mở rộng trọn vẹn Fallback Manifest v2 | Bổ sung đầy đủ Qwen 2.5 0.5B, NMT Hachimi, 21 Piper voices, ZeroTTS, Valtec vào `HuggingFaceAssetRepository.kt` | ⬜ Pending |
| **Phase 2** | Nâng cấp Cơ chế Smart Sync & Cache Merge | Tích hợp thuật toán Union/Merge manifest by ID trong `HuggingFaceAssetRepository.kt` và `HuggingFaceAssetDownloader.kt` | ⬜ Pending |
| **Phase 3** | Xóa Stale Cache & Kích hoạt Tự động Load | Cập nhật `HuggingFaceAssetViewModel.kt` và invalidate cache cũ trên thiết bị | ⬜ Pending |
| **Phase 4** | Kiểm thử, Build APK & Nghiệm thu | Biên dịch `:app:compileAppDebugKotlin`, build `assembleAppDebug`, cài lên emulator, xác minh hiển thị đầy đủ 6 tabs | ⬜ Pending |

---

## 3. Chi Tiết Danh Mục Gói Sẽ Xuất Hiện Trên UI

### Tab 1: Giọng đọc (TTS)
1. `tts_vieneu_turbo` (VieNeu TTS v3 Turbo GGUF - 174 MB)
2. `tts_vieneu_cloner_mnn` (VieNeu Voice Cloner MNN - 22.3 MB)
3. `tts_vieneu_nano` (VieNeu Nano 25 Giọng ONNX - 318 MB)
4. `tts_zerotts_base` (ZeroTTS Base + Giọng Mai Chi - 443 MB)
5. `tts_zerotts_voices_pack` (ZeroTTS 7 Giọng Đọc Bổ Sung - 216 KB)
6. `tts_valtec_vi` (Valtec VITS Tiếng Việt - 159 MB)
7. `tts_piper_25hours` (Piper 25hours Nữ Tự Nhiên - 58 MB)
8. `tts_piper_vivos` (Piper Vivos Nữ Siêu Nhẹ - 58 MB)
9. Trọn bộ **21 Giọng Đọc Piper Tiếng Việt** chuẩn:
   - `tts_piper_ngocngan` (Ngọc Ngạn - Nam Bắc Bộ)
   - `tts_piper_ngochuyen` (Ngọc Huyền - Nữ Nam Bộ)
   - `tts_piper_adam` (Adam - Nam Trẻ Trung)
   - `tts_piper_banmai` (Ban Mai - Nữ Dịu Dàng)
   - `tts_piper_calmwoman` (Nữ Điềm Đạm)
   - `tts_piper_chieuthanh` (Chiêu Thành - Nam Đĩnh Đạc)
   - `tts_piper_deepman` (Nam Trầm Ấm)
   - `tts_piper_duyoryx` (Duy Oryx - Nam MC)
   - `tts_piper_lacphi` (Lạc Phi - Nữ Trầm)
   - `tts_piper_maiphuong` (Mai Phương - Nữ Tự Nhiên)
   - `tts_piper_manhdung` (Mạnh Dũng - Nam Hào Sảng)
   - `tts_piper_minhkhang` (Minh Khang - Nam Chuẩn)
   - `tts_piper_minhquang` (Minh Quang - Nam Phóng Khoáng)
   - `tts_piper_minhthu` (Minh Thư - Nữ Thanh Thoát)
   - `tts_piper_myan` (Mỹ An - Nữ Truyền Cảm)
   - `tts_piper_namtrungbo` (Nam Trung Bộ)
   - `tts_piper_ngocthach` (Ngọc Thạch - Nam Dày)
   - `tts_piper_quynhanh` (Quỳnh Anh - Nữ Trẻ)
   - `tts_piper_thanhtuyen` (Thanh Tuyền - Nữ Nam Bộ)
   - `tts_piper_thuyduong` (Thùy Dương - Nữ Nhẹ Nhàng)
   - `tts_piper_tuancuong` (Tuấn Cường - Nam Kiên Định)
   - `tts_piper_tuyetmai` (Tuyết Mai - Nữ Kể Chuyện)

### Tab 2: Dịch & Từ điển (TRANSLATION)
1. `dict_qt2025` (Bộ từ điển QuickTranslator 2025 Toàn Diện - 17.9 MB)
2. `nmt_hachimi_onnx` (Dịch Máy Offline Trung - Việt MarianMT Hachimi - 138 MB)
3. `nmt_hachimi_qt_onnx` (Dịch Máy Hachimi MarianMT QT-Vocab - 168 MB)
4. `nmt_envit5_int8` (Dịch Máy Offline Anh - Việt EnViT5 ONNX INT8 - 302 MB)
5. `nlp_uie_micro_onnx` (Mô Hình Trích Xuất Thực Thể UIE-Micro ONNX - 45 MB)

### Tab 3: Local AI (LOCAL_AI)
1. `local_ai_qwen2_5_0_5b_instruct` (Qwen 2.5 0.5B Instruct GGUF Q8_0 - 398 MB - Khuyên dùng máy <6GB RAM)
2. `local_ai_qwen2_5_1_5b_instruct` (Qwen 2.5 1.5B Instruct GGUF Q4_K_M - 980 MB)
3. `local_ai_hy_mt2_1_8b_gguf` (Hy-MT2 1.8B Dịch Thuật GGUF 1.25-bit - 1.25 GB)

### Tab 4: Google ML Kit (ML_KIT)
- Trực tiếp nhúng danh mục quản lý gói ngôn ngữ ngoại tuyến của Google ML Kit (Tiếng Việt, Tiếng Anh, Tiếng Trung, Tiếng Nhật, v.v.).

### Tab 5: OCR & ASR (OCR)
1. `ocr_ppocr_default` (PaddleOCR v5 Nhận diện chữ truyện tranh Anh/Trung/Nhật - 6.6 MB)
2. `ocr_ppocr_korean` (PaddleOCR Manhwa Tiếng Hàn - 3.8 MB)
3. `asr_sensevoice_q8` (SenseVoice Small Q8 Nhận dạng giọng nói siêu tốc - 244 MB)
