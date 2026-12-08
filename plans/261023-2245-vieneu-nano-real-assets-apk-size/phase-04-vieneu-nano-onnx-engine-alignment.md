# Phase 04: Cập Nhật VieNeuNanoOnnxEngine & Voice Cloning Engine

Milestone: P127  
File Tác Động: `app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt`  
Mục Tiêu: Cập nhật động cơ ONNX Runtime trỏ đúng các đồ thị của VieNeu Nano (`vector_estimator.onnx`, `codec_decoder.onnx`, `text_encoder.onnx`, `speaker_encoder.onnx`).

---

## 1. Chi Tiết Thay Đổi

1. **Định Tuyến Tệp Đồ Thị ONNX**:
   - Thay thế việc tìm kiếm các tệp không tồn tại (`model.onnx`, `flow.onnx`) bằng việc nạp trực tiếp:
     + `vector_estimator.onnx`
     + `codec_decoder.onnx`
     + `text_encoder.onnx`
     + `duration_predictor.onnx`
2. **Khởi Tạo Phiên ONNX Runtime Đa Đồ Thị**:
   - Quản lý `OrtSession` cho pipeline Flow-Matching OT-CFM của VieNeu Nano.
   - Nạp hằng số từ `constants.npz` (các ma trận chuẩn hóa và rotary position embeddings).
3. **Tích Hợp Voice Cloning Engine**:
   - Khi người dùng tạo giọng clone (đưa vào file audio 3-8s), nạp `speaker_encoder.onnx` để trích xuất x-vector 192-d và `reference_encoder.onnx` để trích xuất style tokens.
   - Lưu trữ trực tiếp vào thư mục `voices/<voiceId>/` mà không cần gọi API mạng hay tải thêm tệp từ xa.

## 2. Tiêu Chí Nghiệm Thu
1. `VieNeuNanoOnnxEngine` nạp thành công các đồ thị ONNX từ thư mục mô hình.
2. Quá trình tổng hợp âm thanh thực tế không gặp ngoại lệ `FileNotFoundException` hay lỗi shape tensor.
