# Plan: Chuẩn Hóa Sea-G2P & Khắc Phục Triệt Để Lỗi Mất Chữ (Milestone P135)

Created: 2026-10-26T23:21:00+07:00
Status: 🟡 In Progress
Strategy: Two-Stage Fallback (Thử chuẩn hóa Kotlin trước -> Nếu còn lỗi, thay thế trực tiếp bằng Native Sea-G2P gốc)

---

## 1. Executive Summary & Chiến Lược Thực Thi

Theo chỉ đạo của User:
> *"Hãy thử, nếu vẫn lỗi. Thay thế trực tiếp bằng bộ sea-g2p gốc"*

Kế hoạch được tổ chức theo chiến lược 2 giai đoạn rõ ràng:

```mermaid
flowchart TD
    A["Phát hiện lỗi mất chữ 'mắt' do lệch thanh điệu Sắc/Hỏi/Ngã"] --> B["BƯỚC 1: Chuẩn hóa 100% VieNeuPhonemizer.kt theo Sea-G2P"]
    B --> C["Chạy Test Suite đối chiếu 1:1 với Sea-G2P Python"]
    C --> D["Purge Cache & Kiểm thử thực chiến trên LDPlayer (Đoạn 16 Ch.5)"]
    D --> E{"Kiểm tra âm thanh thực tế: Hết mất chữ?"}
    E -->|"✅ Thành công, phát âm chuẩn tròn vành rõ chữ"| F["Bàn giao & Đóng gói Release APK (0MB dung lượng phụ trội)"]
    E -->|"❌ Vẫn còn lỗi mất chữ hoặc phát âm sai"| G["BƯỚC 2: Thay thế trực tiếp 100% bằng bộ Sea-G2P C-ABI Native gốc"]
    G --> H["Biên dịch libsea_g2p.so + nạp sea_g2p.bin gốc tác giả"]
```

---

## 2. Các Phase Thực Thi Chi Tiết

| Phase | Tên Phase | Nội dung công việc | Điều kiện chuyển tiếp / Fallback |
|---|---|---|---|
| **Phase 01** | **Sea-G2P Kotlin Parity Correction** | Sửa `TONE_MAP` và `formatSyllable()`: SẮC=`ɜ`, HỎI=`4`, NGÃ=`5`, HUYỀN=`2`, NẶNG=`6`, NGANG=`""`. Chuẩn hóa vần `ấy` (`əɪɜ`), phụ âm cuối. | Bắt buộc 100% từ cơ bản sinh ra đúng ký tự Sea-G2P (`mắt` -> `mˈaɜt̪`, `tất` -> `t̪ˈəɜt̪`). |
| **Phase 02** | **Ground-Truth Comparison Unit Tests** | Viết unit test so khớp 1:1 với output của thư viện `sea-g2p` Python trên 50 từ có phụ âm tắc và câu mẫu của User. | 100% Unit Tests PASS. |
| **Phase 03** | **LDPlayer Verification & Audio Spectrogram Test** | Xóa sạch audio cache trên emulator, build debug APK, phát thực tế Đoạn 16 Chương 5, kéo file WAV về kiểm tra thời lượng (~5.8-6.2s) và spectrogram từ "mắt". | **CỘT MỐC QUYẾT ĐỊNH:**<br/>- Nếu nghe rõ từ "mắt" & 0% nuốt chữ -> Chuyển sang Phase 05.<br/>- Nếu VẪN CÒN LỖI -> Lập tức kích hoạt Phase 04. |
| **Phase 04** | **Fallback: Trực Tiếp Thay Bằng Sea-G2P Native Gốc** | *(Chỉ kích hoạt nếu Phase 03 thất bại)*: Tích hợp `libsea_g2p.so` biên dịch từ crate `sea-g2p-rs` (C-ABI) và nhúng `sea_g2p.bin` vào runtime. | Hoàn toàn thay thế engine phonemizer bằng thư viện gốc của tác giả. |
| **Phase 05** | **Release APK, Rclone & Báo Cáo Telegram** | Build Release APK, upload Google Drive qua Rclone và gửi báo cáo tiến độ tới bot Telegram `@Drduc_bot`. | Hoàn thành Milestone P135. |

---

## 3. Files to Create/Modify
- `app/src/main/java/io/legado/app/model/tts/VieNeuPhonemizer.kt`: Chuẩn hóa lại toàn bộ bảng thanh điệu và quy tắc vần.
- `app/src/test/java/io/legado/app/model/tts/VieNeuPhonemizerTest.kt`: Thêm bộ test so khớp với `sea-g2p`.
- *(Dự phòng Phase 04 nếu cần)*: `app/src/main/jni/` hoặc `sea_g2p.bin` assets.

---

## 4. Test Criteria (Tiêu Chuẩn Đạt)
1. Câu `"Nhìn thấy tất cả mọi người vào chỗ, thôn trưởng hài lòng mắt nhìn tất cả mọi người"` sinh ra đúng:
   `ɲˈi2n tˈəɪɜ t̪ˈəɜt̪ kˈaː4 mˌɔ6j ŋˈyə2j vˈaː2w tʃˈo5, tˈon tʃˈyə4ŋ hˈaː2j lˈɔ2ŋ mˈaɜt̪ ɲˈi2n t̪ˈəɜt̪ kˈaː4 mˌɔ6j ŋˈyə2j.`
2. Trên LDPlayer, audio phát ra từ "mắt nhìn" rõ ràng, không bị câm hay nuốt âm.
3. Không làm gián đoạn pipeline ExoPlayer gapless.
