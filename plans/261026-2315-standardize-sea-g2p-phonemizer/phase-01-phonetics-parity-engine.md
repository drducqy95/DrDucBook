# Phase 01: Sea-G2P Kotlin Parity Engine (Chuẩn Hóa Ngữ Âm 100%)

Status: 🟡 In Progress
Dependencies: None

---

## 1. Objective
Tái cấu trúc và chuẩn hóa toàn bộ bộ quy tắc ngữ âm trong `VieNeuPhonemizer.kt` để khớp chính xác 100% với chuẩn output của `sea-g2p`, loại bỏ hoàn toàn sự suy sụp thời lượng (duration collapse) gây mất các từ có dấu sắc và phụ âm tắc (`mắt`, `tất`, `nước`, `bác`).

---

## 2. Requirements

### 2.1 Functional Requirements
- **Chuẩn hóa Bảng Thanh Điệu (Tone Mapping):**
  - **Dấu SẮC (`á, ắ, ấ, é, ế, í, ó, ố, ớ, ú, ứ, ý`)**: Tone 3 -> Ký hiệu **`ɜ`** (Ví dụ: `mắt` -> `mˈaɜt̪`, `tất` -> `t̪ˈəɜt̪`, `bá` -> `bˈaːɜ`, `giá` -> `zˈaːɜ`).
  - **Dấu HỎI (`ả, ẳ, ẩn, ẻ, ể, ỉ, ỏ, ổ, ở, ủ, ử, ỷ`)**: Tone 4 -> Ký hiệu **`4`** (Ví dụ: `cả` -> `kˈaː4`, `trưởng` -> `tʃˈyə4ŋ`, `bả` -> `bˈaː4`, `điểm` -> `ɗˈiɛ4m`).
  - **Dấu NGÃ (`ã, ẵ, ẫ, ẽ, ễ, ĩ, õ, ỗ, ỡ, ũ, ữ, ỹ`)**: Tone 5 -> Ký hiệu **`5`** (Ví dụ: `chỗ` -> `tʃˈo5`, `bã` -> `bˈaː5`, `đã` -> `ɗˈa5`).
  - **Dấu HUYỀN (`à, ằ, ầ, è, ề, ì, ò, ồ, ờ, ù, ừ, ỳ`)**: Tone 2 -> Ký hiệu **`2`** (Ví dụ: `bà` -> `bˈaː2`, `hài` -> `hˈaː2j`, `lòng` -> `lˈɔ2ŋ`, `nhìn` -> `ɲˈi2n`).
  - **Dấu NẶNG (`ạ, ặ, ậ, ẹ, ệ, ị, ọ, ộ, ợ, ụ, ự, y`)**: Tone 6 -> Ký hiệu **`6`** (Ví dụ: `mọi` -> `mˈɔ6j`, `bạ` -> `bˈaː6`, `một` -> `mˈo6t̪`).
  - **Dấu NGANG (không dấu)**: Tone 1 -> Ký hiệu rỗng **`""`** (Ví dụ: `ba` -> `bˈaː`, `thôn` -> `tˈon`, `người` -> `ŋˈyə2j`).

- **Chuẩn hóa Vần và Phụ Âm Phức Hợp theo Sea-G2P:**
  - `ấy, cây, đây`: vần `ây` xuất ra `əɪ` (kèm thanh điệu, vd: `thấy` -> `tˈəɪɜ`).
  - `ơi, trời`: vần `ơi` xuất ra `əːj`.
  - `oa, oe, uê, uy`: medial glide `w` đặt đúng trước hạt nhân nguyên âm.
  - Phụ âm đầu `qu-`: `kw`, `gi-`: `z`, `đ-`: `ɗ`, `tr-, ch-`: `tʃ`, `ng-, ngh-`: `ŋ`, `nh-`: `ɲ`, `ph-`: `f`, `kh-`: `x`, `gh-, g-`: `ɣ`.
  - Phụ âm cuối: `-c`: `k`, `-t`: `t̪`, `-p`: `p`, `-m`: `m`, `-n`: `n`, `-ng`: `ŋ`, `-nh`: `ɲ`, `-ch`: `c`.

### 2.2 Non-Functional Requirements
- **Latency:** Thời gian xử lý phonemize mỗi đoạn văn < 0.2ms.
- **Memory:** Zero allocation thêm, sử dụng `StringBuilder` có dung lượng cấp phát sẵn.

---

## 3. Implementation Steps
1. [ ] Sửa `TONE_MAP` trong `VieNeuPhonemizer.kt`: gán đúng tone index: Sắc=3, Hỏi=4, Ngã=5, Huyền=2, Nặng=6, Ngang=1.
2. [ ] Sửa `formatSyllable()`: bảo đảm `toneStr` phản ánh chuẩn xác: 3 -> `"ɜ"`, 4 -> `"4"`, 5 -> `"5"`, 2 -> `"2"`, 6 -> `"6"`, 1 -> `""`.
3. [ ] Rà soát vần `ây` (`ay` vs `ây`) trong nucleus parsing để khớp `əɪ`.
4. [ ] Kiểm tra và loại bỏ các debug log rườm rà trước khi compile.

---

## 4. Files to Create/Modify
- `app/src/main/java/io/legado/app/model/tts/VieNeuPhonemizer.kt` - Cập nhật toàn bộ thanh điệu và quy tắc ngữ âm.

---

## 5. Test Criteria
- Từ "mắt" sinh ra chính xác: `mˈaɜt̪` (không còn `mˈa5t̪`).
- Từ "tất" sinh ra chính xác: `t̪ˈəɜt̪` (không còn `t̪ˈə5t̪`).
- Từ "cả" sinh ra chính xác: `kˈaː4` (không còn `kˈaːɜ`).
- Từ "chỗ" sinh ra chính xác: `tʃˈo5` (không còn `tʃˈo4`).
