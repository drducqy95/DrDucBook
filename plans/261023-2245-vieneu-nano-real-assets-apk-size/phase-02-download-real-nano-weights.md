# Phase 02: Tải & Đóng Gói Bộ Trọng Số Thật VieNeu TTS v3 Nano

Milestone: P127  
Thư Mục Đích: `app/src/main/assets/tts_models/vieneu_nano/`  
Mục Tiêu: Tải trọn vẹn 8 tệp mô hình ONNX từ Hugging Face và lưu trữ an toàn trong source tree để Gradle tự động nhúng vào APK.

---

## 1. Danh Sách Tệp Tải Về

Nguồn Hugging Face: `pnnbao-ump/VieNeu-TTS-v3-Nano` (hoặc mirror `hf-mirror.com`)

| Tệp | Dung Lượng | Vai Trò |
|---|---|---|
| `vector_estimator.onnx` | 155,132,418 bytes | Đồ thị Flow-Matching chính ước lượng vận tốc vector |
| `codec_decoder.onnx` | 99,319,941 bytes | Bộ giải mã âm học neural codec 24 kHz |
| `text_encoder.onnx` | 26,519,943 bytes | Bộ mã hóa văn bản và âm vị tiếng Việt |
| `speaker_encoder.onnx` | 28,303,423 bytes | Trích xuất speaker embedding x-vector cho Clone Giọng |
| `reference_encoder.onnx` | 10,778,145 bytes | Mã hóa reference audio clip 3-8s cho Clone Giọng |
| `duration_predictor.onnx` | 727,809 bytes | Dự đoán thời lượng phát âm từng âm vị |
| `constants.npz` | 53,448 bytes | Hằng số ma trận âm học |
| `config.json` | 2,927 bytes | Cấu hình mô hình chuẩn VieNeu Nano |

Tổng dung lượng: **320,838,054 bytes (~320.8 MB)**.

## 2. Kịch Bản Tải Về Tự Động (Python Script)
Tạo script `tools/fetch_vieneu_nano_assets.py` thực hiện:
- Tải đa luồng hoặc streaming với kiểm tra Content-Length và retry tự động.
- Tính checksum SHA-256 đối chiếu tính toàn vẹn của từng tệp tải về.
- Đặt các tệp hoàn chỉnh vào `app/src/main/assets/tts_models/vieneu_nano/`.

## 3. Tiêu Chí Nghiệm Thu
1. Thư mục `app/src/main/assets/tts_models/vieneu_nano/` chứa đủ 8 tệp với kích thước khớp chính xác 100% với server Hugging Face.
2. Không có tệp nào bị hỏng hay 0 bytes.
