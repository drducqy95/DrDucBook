# Phase 03: Tải Về & Đóng Gói Model Thật Piper TTS Tiếng Việt

## 1. Mục Tiêu
- Thay thế các mock test package bằng **file mô hình thật 100%** của Rhasspy Piper TTS Tiếng Việt.
- Tải về và đóng gói 2 model chất lượng cao:
  1. `vi_VN-vivos-x_low.onnx` (27.8 MB) - Giọng nhanh, nhẹ, phù hợp đọc sách tốc độ cao.
  2. `vi_VN-25hours_single-low.onnx` (63.1 MB) - Giọng giàu cảm xúc, huấn luyện trên tập dữ liệu 25 giờ.
- Đóng gói chuẩn thư mục theo định dạng runtime của `LocalTtsModelRegistry` và `PiperDirectOnnxEngine`.

---

## 2. Thiết Kế Chi Tiết

### 2.1. Nguồn Tải Trực Tiếp (Hugging Face Official Repository)
- **Vivos voice**:
  - Model ONNX: `https://huggingface.co/rhasspy/piper-voices/resolve/main/vi/vi_VN/vivos/x_low/vi_VN-vivos-x_low.onnx`
  - Config JSON: `https://huggingface.co/rhasspy/piper-voices/resolve/main/vi/vi_VN/vivos/x_low/vi_VN-vivos-x_low.onnx.json`
- **25hours single voice**:
  - Model ONNX: `https://huggingface.co/rhasspy/piper-voices/resolve/main/vi/vi_VN/25hours_single/low/vi_VN-25hours_single-low.onnx`
  - Config JSON: `https://huggingface.co/rhasspy/piper-voices/resolve/main/vi/vi_VN/25hours_single/low/vi_VN-25hours_single-low.onnx.json`

### 2.2. Cấu Trúc Gói Tải `.zip`
Mỗi file `.zip` sau khi đóng gói chứa:
```
legado-tts-piper-vivos.zip
├── model.onnx                  # Trọng số ONNX thật
├── model.onnx.json             # Cấu hình phoneme_id_map, sample_rate, noise_scale
└── manifest.json               # Metadata định danh cho Legado LocalTtsModelRegistry
```

`manifest.json`:
```json
{
  "id": "tts-piper-vivos",
  "name": "Piper Vivos Vietnamese (Nữ)",
  "version": "1.0.0",
  "engine": "Piper ONNX",
  "sample_rate": 22050,
  "num_speakers": 1,
  "language": "vi"
}
```

### 2.3. Tự Động Hóa Download & Đóng Gói
- Viết script Python `tools/nlp/download_real_piper_models.py`:
  - Tải file từ Hugging Face có hiển thị tiến trình (progress bar).
  - Tính toán chính xác mã băm SHA-256 và kích thước byte.
  - Tự động nén thành `.zip` đặt tại `build/tts_packages/`.

---

## 3. Deliverables
- `tools/nlp/download_real_piper_models.py`
- Các file zip hoàn chỉnh trong `build/tts_packages/`
- Checksum SHA-256 và sizeBytes thực tế cho `ExternalAssetCatalog.kt`
