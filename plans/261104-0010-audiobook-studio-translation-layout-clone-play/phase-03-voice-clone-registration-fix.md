# Phase 03: Sửa Lỗi Đăng Ký & Kích Hoạt Giọng Clone VieNeu Voice Cloning

**Files to modify:**
- `app/src/main/java/io/legado/app/model/tts/VieNeuVoiceCloner.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioViewModel.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioContract.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`

---

## 1. Mục tiêu
1. Đảm bảo file giọng clone (`speaker.emb.txt`, `ref_codes.txt`, `name.txt`, `reference.wav`) được ghi vào đúng thư mục mô hình thực tế đang hoạt động (`model.directoryPath`), không ghi vào thư mục giả định.
2. Đảm bảo sau khi clone xong, `AudiobookStudioViewModel` nạp lại toàn bộ models, giải phóng các đối tượng tham chiếu cũ, và tự động chọn ngay giọng clone mới vừa tạo trên giao diện.
3. Đảm bảo việc tổng hợp TTS (cả qua ONNX Nano và C++ Turbo) chạy thành công với giọng clone vừa tạo.

---

## 2. Chi tiết thực hiện

### 2.1 Sửa `VieNeuVoiceCloner.cloneVoice`
- Thay vì `File(registry.modelRoot(), NANO_MODEL_ID)`, sử dụng:
  ```kotlin
  val allModels = registry.list()
  val nanoModel = allModels.firstOrNull { it.engine == LocalTtsModelRegistry.ENGINE_VIENEU_NANO_ONNX }
      ?: allModels.firstOrNull { it.id == NANO_MODEL_ID }
  val targetNanoDir = nanoModel?.let { File(it.directoryPath) } ?: File(registry.modelRoot(), NANO_MODEL_ID)
  ```
- Tương tự cho Turbo:
  ```kotlin
  val turboModel = allModels.firstOrNull { it.engine == LocalTtsModelRegistry.ENGINE_VIENEU_AUDIO_CPP }
      ?: allModels.firstOrNull { it.id == TURBO_MODEL_ID }
  val targetTurboDir = turboModel?.let { File(it.directoryPath) } ?: File(registry.modelRoot(), TURBO_MODEL_ID)
  ```
- Lưu thông tin giọng vào cả 2 thư mục `targetNanoDir` và `targetTurboDir` (nếu tồn tại).
- Cập nhật cả `tts-model.json` và `voices_v3_nano.json`.

### 2.2 Bổ sung Intent & State Handling trong `AudiobookStudioViewModel`
- Thêm Intent:
  ```kotlin
  data class VoiceCloned(val voiceId: Int) : AudiobookStudioIntent
  ```
- Xử lý intent:
  ```kotlin
  is AudiobookStudioIntent.VoiceCloned -> {
      loadData(selectVoiceId = intent.voiceId)
  }
  ```
- Cập nhật `loadData(selectVoiceId: Int? = null)`:
  - Nạp lại danh sách `models = modelRegistry.list().toImmutableList()`.
  - Tìm lại `wizardSelectedModel` mới từ danh sách `models` vừa nạp (không dùng tham chiếu cũ).
  - Nếu `selectVoiceId != null`: Tìm voice có id tương ứng trong `updatedModel.voices` và set làm `wizardSelectedVoice`.

### 2.3 Cập nhật `AudiobookStudioScreen`
- Tại callback `VoiceCloningDialog`:
  ```kotlin
  onVoiceCloned = { voiceId, voiceName ->
      onIntent(AudiobookStudioIntent.VoiceCloned(voiceId))
      Toast.makeText(context, "Đã thêm giọng $voiceName vào studio!", Toast.LENGTH_SHORT).show()
  }
  ```
