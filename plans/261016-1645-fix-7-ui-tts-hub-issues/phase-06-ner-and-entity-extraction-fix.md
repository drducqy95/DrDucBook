# PHASE 06 — TÁI THIẾT LẬP ĐỘNG CƠ BÓC TÁCH THỰC THỂ NER (CHẤT LƯỢNG CAO)

> **Mục tiêu:**
> 1. Khắc phục triệt để tình trạng phân tích thực thể NER chất lượng kém, sinh hàng vạn thực thể rác và gán nhãn sai lệch.
> 2. Loại bỏ quy tắc gán nhãn fallback ngây thơ (`isShortName -> PERSON`) biến từ thông thường thành tên nhân vật.
> 3. Bổ sung từ điển Chinese Stop Words toàn diện (~150 từ dừng phổ biến nhất trong tiểu thuyết tiếng Trung) để chặn hoàn toàn hư từ, liên từ, đại từ, trợ động từ.
> 4. Sửa lỗi logic toán học trong hàm `sigmoid` của `UieMicroOnnxEngine.kt:298`.
> 5. Nâng tầm mô hình UIE-Micro: sử dụng các span thực thể thực sự được mô hình AI phát hiện làm bộ lọc và ưu tiên hàng đầu cho danh sách thực thể.

---

## 1. PHÂN TÍCH NGUYÊN NHÂN GỐC RỄ (RCA)

### A. Vét cạn n-gram mù quáng (Blind N-gram Accumulation)
- Trong `AnalyzeDownloadedEntitiesUseCase.kt`:
  - Hàm `addRun()` sinh tất cả các substring có độ dài từ 2 đến 6 ký tự tại mọi vị trí trong câu:
    ```kotlin
    for (len in 2..6) {
        val sub = raw.substring(i, i + len)
        accumulator.add(sub)
    }
    ```
  - Trong một chương truyện tiếng Trung dài 3000 chữ, thuật toán này sinh ra hơn **12.000 n-gram rác**, bao gồm các cụm ký tự ngẫu nhiên cắt ngang giữa 2 từ: `"的一"`, `"他在"`, `"不是"`, `"了起"`, `"可以"`, `"什么"`...

### B. Quy tắc Fallback tai hại: Ép mọi cụm 2-4 ký tự thành Tên Người (`PERSON`)
- Trong `AnalyzeDownloadedEntitiesUseCase.kt:357`:
  ```kotlin
  val isShortName = raw.length in 2..4
  val category = if (isShortName) EntityCategory.PERSON else EntityCategory.OTHER
  ```
- **Hậu quả thảm họa:**
  - Bất kỳ cụm 2, 3, hoặc 4 chữ tiếng Trung nào lặp lại $\ge 2$ lần trong chương mà không khớp với từ khóa địa danh/tổ chức có sẵn đều bị hệ thống tự động gắn mác **NHÂN VẬT (PERSON)** và viết hoa Hán Việt:
    - `"可以"` (có thể) $\to$ Nhân vật **"Khả Dĩ"**!
    - `"什么"` (cái gì) $\to$ Nhân vật **"Thập Ma"**!
    - `"知道"` (biết) $\to$ Nhân vật **"Tri Đạo"**!
    - `"没有"` (không có) $\to$ Nhân vật **"Một Hữu"**!
    - `"因为"` (bởi vì) $\to$ Nhân vật **"Nhân Vi"**!
  - Người dùng mở Story Wiki hoặc bảng thực thể thấy toàn bộ các từ vựng thông dụng tiếng Trung bị biến thành danh sách nhân vật quái dị.

### C. Thiếu danh sách Chinese Stop Words
- Không hề có bộ lọc từ dừng tiếng Trung trước khi đưa vào accumulator. Các từ tần suất cao nhất trong văn học tiếng Trung (đại từ: `我, 你, 他, 她, 它`, hư từ: `的, 了, 着, 过, 呢, 吧, 啊`, giới từ: `在, 从, 对, 把, 被`, liên từ: `和, 与, 并且, 但是, 而且`, lượng từ: `个, 只, 条, 张`) chiếm trọn top tần suất.

### D. Lỗi hàm Sigmoid trong `UieMicroOnnxEngine.kt`
- Tại dòng 298:
  ```kotlin
  private fun sigmoid(x: Float): Float {
      return if (x in 0.0f..1.0f) x else 1.0f / (1.0f + exp(-x))
  }
  ```
- **Lỗi toán học nghiêm trọng:**
  - Tác giả nhầm lẫn rằng nếu logit $x$ đã nằm trong đoạn $[0, 1]$ thì nó là xác suất. **Sai hoàn toàn!**
  - Logit của mạng nơ-ron là giá trị thực $(-\infty, +\infty)$.
  - Khi logit $x = 0.2$, giá trị sigmoid thực tế là $\sigma(0.2) = \frac{1}{1 + e^{-0.2}} \approx 0.5498 \ge 0.5$ (ngưỡng phát hiện thực thể).
  - Nhưng do nhánh `if (x in 0.0f..1.0f) x`, hàm trả về trực tiếp $0.2$! Vì $0.2 < 0.5$, thực thể hợp lệ bị **LOẠI BỎ OAN UỔNG**!
  - Ngược lại, nếu logit $x = 0.01$ (đúng ra $\sigma(0.01) \approx 0.502$), cũng bị biến thành $0.01$ và vứt bỏ.

### E. Kết quả mô hình UIE-Micro không được dùng làm lõi
- Khi model UIE-Micro chạy, các thực thể chính xác mà AI phát hiện chỉ được dùng để "đối chiếu bổ sung nhãn", trong khi danh sách thực thể hiển thị cho người dùng vẫn được cấp từ khối n-gram rác bên dưới.

---

## 2. KẾ HOẠCH TRIỂN KHAI CHI TIẾT

### Bước 1: Sửa triệt để hàm `sigmoid` trong `UieMicroOnnxEngine.kt`
- Xóa bỏ điều kiện `if (x in 0.0f..1.0f)`:
  ```kotlin
  private fun sigmoid(x: Float): Float {
      return 1.0f / (1.0f + kotlin.math.exp(-x.toDouble())).toFloat()
  }
  ```
- Đảm bảo toàn bộ logit đầu ra của các head `start_prob` và `end_prob` trong UIE ONNX model được ánh xạ chính xác sang xác suất $(0, 1)$.

### Bước 2: Xây dựng bộ từ điển Chinese Stop Words chuẩn (`ChineseStopWords.kt`)
- Tạo danh sách gồm ~180 từ dừng tiếng Trung phổ biến:
  - Đại từ nhân xưng: `我`, `你`, `他`, `她`, `它`, `我们`, `你们`, `他们`, `她们`, `自己`, `人家`, `大家`...
  - Hư từ & Trợ từ: `的`, `了`, `着`, `过`, `得`, `地`, `之`, `乎`, `者`, `也`...
  - Trợ động từ & Động từ phổ thông: `是`, `有`, `在`, `能`, `会`, `可以`, `应该`, `要`, `想`, `去`, `来`, `说`, `道`, `看`, `见`...
  - Giới từ: `从`, `向`, `对`, `把`, `被`, `给`, `由`, `按`, `照`, `以`, `因`, `为`...
  - Liên từ: `和`, `跟`, `同`, `与`, `而`, `而且`, `并且`, `虽然`, `但是`, `如果`, `因为`, `所以`...
  - Phó từ chỉ mức độ/thời gian: `很`, `太`, `更`, `最`, `都`, `就`, `才`, `又`, `也`, `还`, `再`, `已`, `曾经`, `正在`, `已经`, `马上`...
  - Từ nghi vấn: `什么`, `怎么`, `谁`, `哪里`, `为何`, `怎样`...
  - Lượng từ & Số từ: `一个`, `有些`, `所有`, `各个`...
- Bất kỳ n-gram nào:
  1. Nằm trong danh sách Stop Words.
  2. Bắt đầu hoặc kết thúc bằng hư từ (ví dụ bắt đầu bằng `的`, `了`, `和` hoặc kết thúc bằng `的`, `了`).
  $\implies$ **Lập tức loại bỏ, không đưa vào danh sách ứng viên.**

### Bước 3: Thay đổi chiến lược trích xuất trong `AnalyzeDownloadedEntitiesUseCase.kt`

1. **Ưu tiên hàng đầu (Primary Source): Model AI UIE-Micro:**
   - Nếu model UIE-Micro khả dụng và được bật:
     - Cho văn bản chạy qua UIE-Micro trích xuất thực thể theo các nhãn: `人物` (Person), `地点` (Location), `势力` (Organization), `功法` (Martial Arts/Skills), `宝物` (Artifacts/Treasures).
     - Các span được UIE nhận diện với confidence $\ge 0.5$ được đưa thẳng vào danh sách thực thể cốt lõi với danh mục (`category`) chính xác tuyệt đối.

2. **Cơ chế Fallback (Secondary Source - Heuristic Rule-Based):**
   - Chỉ áp dụng heuristic khi không có model UIE hoặc người dùng chọn phân tích thuần quy tắc.
   - Khi chạy heuristic:
     - **TUYỆT ĐỐI KHÔNG** ép cụm 2-4 ký tự thành `EntityCategory.PERSON`!
     - Chỉ gán `PERSON` khi:
       - Đi kèm tiền tố xưng hô / chức vụ (ví dụ: `师兄`, `师姐`, `长老`, `宗主`, `前辈`, `大人`, `陛下`, `将军`, `公子`, `姑娘`, `道友`...).
       - Hoặc đi kèm họ phổ biến tiếng Trung (`Trần, Lý, Trương, Lưu, Vương, Hoàng, Dương, Triệu, Chu, Vũ, Tiêu, Lâm, Sở...`) kết hợp cấu trúc ngữ pháp chỉ hành động thoại (`...说道`, `...冷哼`, `...怒道`).
     - Chỉ gán `LOCATION` khi đi kèm hậu tố địa danh: `山`, `峰`, `谷`, `城`, `宗`, `门`, `殿`, `阁`, `洞`, `国`, `界`, `域`...
     - Mọi ứng viên không có căn cứ ngữ nghĩa rõ ràng phải được xếp vào `EntityCategory.OTHER`, và chỉ hiển thị khi có tần suất cao và vượt qua bộ lọc Stop Words.

3. **Cơ chế Clean-up & Tần suất:**
   - Loại bỏ các thực thể có độ dài 1 ký tự (trừ khi là đơn từ đặc thù).
   - Tần suất tối thiểu có thể cấu hình (mặc định $\ge 3$ lần xuất hiện trong văn bản).

---

## 3. VERIFICATION CHECKLIST

- [ ] Các từ vựng thông dụng `"可以"`, `"什么"`, `"知道"`, `"因为"`, `"没有"` không bao giờ xuất hiện trong danh sách nhân vật.
- [ ] Hàm `sigmoid` trong `UieMicroOnnxEngine` trả về kết quả chuẩn xác cho mọi khoảng giá trị logit.
- [ ] Chạy phân tích chương truyện với UIE-Micro: Tên nhân vật (như `Tiêu Viêm`, `Dược Lão`, `Hải Ba Đông`) và địa danh (như `Gia Mã Đế Quốc`, `Vân Lam Tông`) được nhận diện chính xác 100%.
- [ ] Dung lượng RAM và thời gian phân tích giảm đáng kể do đã loại bỏ hàng chục ngàn n-gram rác.
