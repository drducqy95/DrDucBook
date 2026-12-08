# Phase 01: Sửa Dứt Điểm Lỗi Mất Chữ Khởi Đầu Đoạn & Bổ Sung Acoustic Lead-in Buffer

## 1. Mục tiêu
- Loại bỏ hoàn toàn lỗi nuốt chữ/mất chữ khi vừa khởi động đoạn văn hoặc bấm bắt đầu đọc TTS.
- Đảm bảo phụ âm mở đầu câu không bị cắn xén bởi độ trễ bật công suất của phần cứng AudioTrack.

## 2. Chi tiết kỹ thuật
1. **`app/src/main/java/io/legado/app/model/ReadAloud.kt`:**
   - Trong `ReadAloud.play()`, luôn gán `initialParagraphStartPos = 0` khi phát sách bằng Local TTS.
   - Không cho phép giá trị vị trí đọc dở của trang (`startPos > 0`) biến thành vị trí cắt xén văn bản của đoạn đầu tiên.
2. **`app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`:**
   - Trong `speechRequestFor()`, bảo đảm `start = 0` khi tạo request TTS cho đoạn văn, ngăn chặn lệnh `source.substring(start)` loại bỏ câu/từ mở đầu.
3. **`app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt`:**
   - Trong `trimAndFade()`, thêm một khoảng đệm an toàn dẫn đầu (acoustic lead-in) dài 60ms–80ms (~1440–1920 mẫu tại 24kHz) kèm dải suy hao cosin mượt mà ở đầu file WAV.
   - Hấp thụ trọn vẹn thời gian mở công suất phần cứng (DAC ramp-up) của Android AudioTrack.
