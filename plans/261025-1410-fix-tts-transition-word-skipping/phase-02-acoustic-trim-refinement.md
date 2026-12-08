# Phase 02: Acoustic Silence Trimming Refinement
Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Hạ ngưỡng Silence Trimming từ `0.01f` xuống `0.003f` (-50 dB) và tối ưu dải padding bảo vệ, đảm bảo 100% phụ âm vô thanh mở đầu câu (`th`, `s`, `x`, `kh`, `ph`, `ch`, `h`, `t`, `k`) và âm khép đuôi không bị cắt cụt.

## Implementation Steps
1. [ ] Trong `VieNeuNanoOnnxEngine.kt`:
   - Điều chỉnh `thresh = 0.003f` (tương đương -50 dBFS, chuẩn studio speech).
   - Tăng khoảng đệm an toàn phía trước: `val leadKeep = (0.045f * sampleRate).toInt()` (45ms).
   - Tăng khoảng đệm an toàn phía sau: `val tailKeep = (0.045f * sampleRate).toInt()` (45ms).
   - Chỉ áp dụng cosine fade in/out nếu đoạn cắt bỏ thực sự chạm vào ngưỡng sóng âm, với dải fade nhẹ 3ms để tránh giật click nhưng không triệt tiêu năng lượng của phụ âm mở đầu.
2. [ ] Bảo vệ các chunk ngắn hoặc các câu kết thúc bằng từ có âm nhẹ không bị nuốt chữ cuối.

## Test Criteria
- Các đoạn mở đầu bằng chữ `Thân...`, `Sớm...`, `Khi...`, `Chỉ...`, `Không...` có đầy đủ phụ âm đầu nguyên bản, không bị mất âm gió.
- Đoạn âm thanh đầu ra giữ trọn vẹn toàn bộ các âm tiết từ đầu đến cuối.
