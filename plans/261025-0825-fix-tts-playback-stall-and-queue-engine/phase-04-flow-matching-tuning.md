# Phase 04: VieNeu Flow Matching Step Tuning (Euler ODE with Sway Sampling & Cosine Edge Fade)

Status: ⬜ Pending  
Dependencies: Phase 00 (Phonemizer)  
Milestone: P130  
Task: TASK_P130_04  

## 1. Objective
Tích hợp trọn vẹn thuật toán Flow Matching chuẩn của VieNeu Nano từ `v3nano.py`:
1. **Lấy mẫu Sway Sampling ($sway = -1.0$)**: Dồn mật độ lấy mẫu về các vùng quan trọng, giúp 8 bước giải Euler ODE đạt độ tròn vành rõ chữ tương đương 16 bước thông thường.
2. **Tối ưu bước thời gian $\Delta t$**: Tính toán $tg(u) = u + sway \cdot (\cos(\frac{\pi}{2} u) - 1 + u)$ thay cho bước đều $\Delta t = \frac{1}{N}$.
3. **Cắt mép biên & Fade Cosine (`trim_and_fade`)**: Loại bỏ khoảng lặng thừa ở hai đầu audio và áp dụng cosine fade 5ms để loại bỏ hoàn toàn tiếng click/pop khi nối các chunk âm thanh.
4. **Giới hạn độ dài đoạn $\le 140$ ký tự**: Khớp với dữ liệu huấn luyện của VieNeu Nano ($\le 15$ giây clip), triệt tiêu hiện tượng âm thanh bị trôi hoặc chậm lũy tiến.

## 2. Requirements & Implementation Details

### 2.1. Sway Schedule trong Euler ODE
Trong `VieNeuNanoOnnxEngine.kt`:
```kotlin
val numSteps = 8
val sway = -1.0f // Chuẩn fast mode của VieNeu v3 Nano
val u = FloatArray(numSteps + 1) { it.toFloat() / numSteps }
val tg = FloatArray(numSteps + 1) { i ->
    val ui = u[i]
    ui + sway * (kotlin.math.cos(Math.PI.toFloat() / 2f * ui) - 1f + ui)
}

for (step in 0 until numSteps) {
    val tVal = floatArrayOf(tg[step])
    val stepDt = tg[step + 1] - tg[step]
    // Chạy vector_estimator.onnx với t = tg[step]
    // xArray[i] += vBuf.get(i) * stepDt
}
```

### 2.2. Thuật toán Cắt khoảng lặng mép biên & Cosine Fade (`trim_and_fade`)
- Mô hình codec decoder thường tự sinh ra ~50-100ms khoảng lặng/nhiễu nền ở đầu và cuối clip.
- Quét tìm ngưỡng âm thanh ($-40\text{ dB} \approx 0.01\text{ peak}$):
  - Cắt bỏ phần lặng trước ngưỡng đầu (giữ lại 30ms đệm).
  - Cắt bỏ phần lặng sau ngưỡng cuối (giữ lại 30ms đệm).
  - Áp dụng hàm suy hao Cosine Ramp:
    $$ramp[i] = 0.5 - 0.5 \cdot \cos\left(\frac{\pi \cdot i}{N_{fade}}\right)$$
    cho $N_{fade} = 120$ mẫu (5ms tại 24kHz) ở hai đầu mút của mảng âm thanh.

### 2.3. Chunking tối ưu cho VieNeu Nano
- Thiết lập `MAX_CHUNK_CHARS = 140` (khớp với chuẩn `max_chars = 140` trong `v3nano.py`).
- Chia theo dấu chấm câu (`.`, `!`, `?`, `;`, `,`) với kích thước lý tưởng $80 - 120$ ký tự.

## 3. Files to Modify
- `app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt`

## 4. Test Criteria
1. Tốc độ tổng hợp mỗi đoạn văn giảm $30 - 40\%$ so với 10 bước cũ.
2. Âm thanh không có tiếng "bụp" (click/pop) khi nghe chuyển giữa các câu.
3. Độ rõ nét của phụ âm và thanh điệu được giữ nguyên.
