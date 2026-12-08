# Phase 02: VieNeu TTS v3 Nano & Turbo + Piper TTS (Ngọc Ngạn, Ngọc Huyền new, Adam, Trúc Ly) Out-Of-The-Box & Voice Cloning

Status: ⬜ Pending  
Dependencies: Phase 01  

---

## 1. Mục Tiêu (Objective)
Tích hợp sẵn sàng bộ ba engine TTS offline cốt lõi vào ứng dụng: **Piper TTS**, **VieNeu TTS v3 Nano**, và **VieNeu TTS v3 Turbo**. Cả 3 engine này đều được **đóng gói sẵn và tự động trích xuất** ngay lần đầu khởi động app để người dùng sử dụng được ngay lập tức 100% offline mà không cần mạng tải về.  
Đặc biệt đối với **Piper TTS**: Tích hợp sẵn các gói giọng đơn lẻ đã có trong danh sách hỗ trợ, bổ sung tích hợp sẵn các giọng đặc sắc: **Ngọc Ngạn**, **Ngọc Huyền new**, **Adam**, **Trúc Ly**, cùng Vivos và 25hours.  
Giữ Zero TTS và Valtec TTS ở chế độ tải về theo nhu cầu (AssetDelivery). Đồng thời, xây dựng engine **Tạo giọng nói AI / Voice Cloning** cho VieNeu TTS.

---

## 2. Phân Tích & Giải Pháp Kỹ Thuật

### 2.1. Piper TTS: Tích Hợp Sẵn Đầy Đủ Giọng Presets Nổi Tiếng
- Trong `LocalTtsModelRegistry.kt` và `ensureBundledOobTtsModels()`:
  - Tự động nạp sẵn các giọng Piper:
    1. **Piper Vivos** (`tts-piper-vivos`) - Giọng Nữ miền Bắc chuẩn.
    2. **Piper 25hours Single** (`tts-piper-25hours`) - Giọng Nữ tự nhiên.
    3. **Ngọc Ngạn** (`tts-piper-ngocngan3701`) - Giọng kể chuyện truyền cảm đặc trưng.
    4. **Ngọc Huyền new** (`tts-piper-ngochuyennew`) - Giọng đọc truyện truyền cảm Nam/Bắc.
    5. **Adam** (`tts-piper-adam1`) - Giọng Nam trầm ấm, thuyết minh.
    6. **Trúc Ly** (`tts-piper-truc_ly`) - Giọng Nữ miền Nam ngọt ngào.
    7. Cùng các gói giọng đơn lẻ đã có trong danh sách hỗ trợ (`banmai`, `chieuthanh`, `minhkhang`, `minhquang`, `phuongtrang`...).
  - Tất cả các gói này được chuẩn hóa cấu trúc `model.onnx`, `model.onnx.json`, `tokens.txt` và nạp trực tiếp qua `PiperOnnxTtsEngine.kt` mà không cần tải từ Internet.
  - Các model / giọng khác trong danh sách vẫn giữ ở chế độ tải về theo nhu cầu qua `AssetDeliveryRepository`.

### 2.2. Triển Khai VieNeu TTS v3 Nano (48M Flow-Matching ONNX)
- **Kiến trúc**: Mô hình non-autoregressive Flow-Matching OT-CFM của Phạm Nguyễn Ngọc Bảo (`pnnbao-ump/VieNeu-TTS-v3-Nano`).
- **File mới**: `app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt`:
  - Kế thừa interface `LocalTtsSynthesisEngine`.
  - Khởi tạo `OrtEnvironment` và `OrtSession` cho mô hình ONNX v3 Nano.
  - Chuẩn hóa văn bản qua SEA-G2P Rust library (`libsea_g2p_rs.so`).
  - Thực thi flow-matching inference (chỉ 10-20 ODE steps), trả về audio buffer PCM 24 kHz.
  - Tốc độ: ~3x nhanh hơn Turbo trên CPU Android, RAM < 250 MB.
  - Tự động trích xuất và sẵn sàng sử dụng ngay lần đầu mở app.

### 2.3. VieNeu TTS v3 Turbo (Flagship 48 kHz GGUF)
- **Kiến trúc**: 12-layer Qwen3 backbone + MOSS-Audio-Tokenizer-Nano codec.
- Chạy qua JNI `VieNeuAudioCppNative` và thư viện C++ `liblegado_vieneu_tts.so`.
- Tự động nạp sẵn model `vieneu-v3-turbo-q8_0.gguf` + `sea_g2p.bin` + các bộ voice preset (Minh Quân, Mai Phương...).

### 2.4. Zero TTS & Valtec TTS
- Giữ nguyên trong `AssetDeliveryRepository.kt`: Người dùng có thể vào kho mô hình bấm tải về khi cần.

### 2.5. Engine Tạo Giọng AI (Voice Cloning) Cho VieNeu TTS
- **Xử lý Native trong `vieneu_tts_jni.cpp`**:
  - Thêm JNI function:
    ```cpp
    extern "C" JNIEXPORT jboolean JNICALL
    Java_io_legado_app_model_tts_VieNeuAudioCppNative_cloneVoice(
        JNIEnv * env, jobject, jstring wav_path, jstring output_voice_dir
    );
    ```
  - Gọi MOSS-Audio-Tokenizer-Nano encoder để xuất `ref_codes.txt` (16 mã VQ/frame 80ms).
  - Gọi CAM++ speaker embedding extractor để xuất `speaker.emb.txt` (192 giá trị float).
- **Lưu trữ & Đăng ký**:
  - Lưu vào `tts_models/vieneu-v3-turbo/voices/<voice_id>/`.
  - Cập nhật manifest của VieNeu: thêm `LocalTtsVoice(id = nextId, name = userCustomName)`.
  - Giọng mới xuất hiện ngay trong dropdown chọn giọng của app và có thể dùng ngay cho Studio Sách Nói!

---

## 3. Files Cần Sửa Đổi / Tạo Mới
- `app/src/main/java/io/legado/app/model/tts/LocalTtsModelRegistry.kt`
- `app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt`
- `app/src/main/java/io/legado/app/model/tts/VieNeuAudioCppTtsEngine.kt`
- `modules/vieneu-tts/src/main/cpp/vieneu_tts_jni.cpp`
- `app/src/main/java/io/legado/app/ui/config/tts/clone/VoiceCloningDialog.kt`
- `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt`

---

## 4. Test Criteria
- [ ] Cài app mới $\to$ Danh sách Local TTS có sẵn Piper TTS (kèm Ngọc Ngạn, Ngọc Huyền new, Adam, Trúc Ly, Vivos, 25h).
- [ ] Danh sách Local TTS có sẵn VieNeu v3 Nano và VieNeu v3 Turbo phát được ngay 100% offline.
- [ ] Thu âm 5 giây giọng người dùng và nhấn Tạo Giọng Clone $\to$ Tạo thành công và đọc truyện bằng chính giọng vừa clone.
- [ ] Zero TTS và Valtec TTS vẫn tải được bình thường từ kho AssetDelivery.
