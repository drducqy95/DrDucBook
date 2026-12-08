# Kế hoạch Hoàn thiện DrDucBook: Đồng bộ Runtime vBook 1.0.9, Khôi Phục QT Gốc Thuần Túy, Hệ Thống NER 9 Danh Mục (Tây/Nhật/Hàn) & Chuẩn Hóa UI Model Hub

- **Mã kế hoạch:** `261014-2305-drducbook-vbook-parity`
- **Ngày cập nhật:** 2026-10-14 23:55
- **Trạng thái:** 🟡 In Progress (Planning Phase - Parity, Pure QT & Gatekeeper APK Build Aligned)
- **Quy chuẩn Gatekeeper Bắt Buộc Toàn Cục (Universal Gatekeeper Rule):**
  > ⛔ **SAU MỖI PHASE (từ Phase 01 đến 07):** Bắt buộc chạy compile check và đóng gói APK Debug (`assembleAppDebug`). Bàn giao file APK tại `app/build/outputs/apk/app/debug/app-app-debug.apk` để **USER TỰ CÀI ĐẶT VÀ TEST TRÊN MÁY THẬT**. Dừng lại chờ User phản hồi nghiệm thu tính năng OK rồi mới được chuyển sang Phase tiếp theo!

---

## 1. KIẾN TRÚC CỐT LÕI (CORE ARCHITECTURE)

1. **Dual Independent Engine (Thiết kế độc lập song hành):** Legado Rule-based BookSource và vBook JS-based Extension chạy độc lập song hành tuyệt đối.
2. **Pure QuickTranslator Engine (Khôi phục Thuật toán QT Gốc):** 
   - ❌ **Không dùng Jieba**, ❌ **Không dùng Viterbi Beam Search**, ❌ **Xóa chế độ xưng hô (Pronoun Mode)**, ❌ **Xóa CSV chỉ dùng file TXT gốc** (`VietPhrase.txt`, `Names.txt`, `Phu.txt`, `ChinesePhonetic.txt`, `HanViet.txt`).
   - Thuật toán khớp từ: **Greedy Longest Match First (Từ dài nhất khớp trước)** từ trái sang phải chuẩn C# QuickTranslator kinh điển.
   - Tối ưu tốc độ xuất output bằng Coroutines Chunking song song trên đa nhân CPU và chuẩn hóa tiêu đề chương Hán tự (số cổ/phồn thể).
3. **Multi-Category NER (9 Danh Mục Toàn Diện), Multi-Origin Name Reconstruction & Dual Batch Import:**
   - Cho phép chọn phạm vi số chương quét linh hoạt (**mặc định 50 chương kế tiếp**).
   - **Phân loại toàn diện 9 nhóm thực thể:**
     1. **Nhân vật (`PERSON`)**
     2. **Thế lực / Tông môn (`FACTION`)**
     3. **Địa danh / Vị diện (`LOCATION`)**
     4. **Cảnh giới / Cấp bậc tu vi (`REALM`)**
     5. **Công pháp / Chiêu thức / Thần thông (`SKILL`)**
     6. **Pháp bảo / Binh khí (`WEAPON_ARTIFACT`)**
     7. **Vật phẩm / Đan dược / Khoáng thạch (`ITEM_RESOURCE`)**
     8. **Tên ngoại quốc / Phương Tây - Nhật Bản - Hàn Quốc (`FOREIGN_NAME`)**
     9. **Thuật ngữ chung / Khái niệm thế giới quan / Chủng tộc (`GENERAL_TERM`)**
   - **Hệ thống tái tạo tên ngoại quốc đa nguồn (Tây - Nhật - Hàn) khi chưa có trong bộ nhớ:**
     - **Tên Phương Tây & Hư cấu:** Âm vị học Tân Hoa Xã nghịch đảo (Reverse Xinhua Phoneme Engine) + khử nguyên âm đệm (`Valstra`, `Klein`, `Medvedev`...).
     - **Tên Nhật Bản (Anime/Manga/Đồng nhân):** Họ Kanji + Tên ghép Kanji/Kana theo chuẩn Hepburn Romaji (`Naruto`, `Uchiha Sasuke`, `Hatake Kakashi`, `Luffy`, `Zoro`...).
     - **Tên Hàn Quốc (Manhwa/Hunter/Hanja):** Cấu trúc Họ Hanja + Tên đệm chuyển đổi theo chuẩn Revised Romanization (`Kim Hyun`, `Sung Jin-Woo`, `Park`, `Lee`, `Choi`...).
   - **Giao diện duyệt thực thể:** Chỉnh sửa trực tiếp bản dịch ngay trên danh sách, nút loại bỏ từ sai/từ rác (`[ 🗑 ]`).
   - **Nạp hàng loạt (Batch Import) vào 2 đích đến phân định rõ:**
     - Đích 1: Nạp vào **Từ điển QT (`Names.txt` / `VietPhrase.txt`)** theo chuẩn text gốc (`Từ_Trung=Từ_Việt`).
     - Đích 2: Nạp vào **BỘ NHỚ DỊCH (Story Memory & World Building Graph)** theo đúng thiết lập bộ nhớ dịch (nhân vật vào `entities`, cảnh giới vào `worldBuilding(realm)`, pháp bảo vào `artifact`, vật phẩm vào `item`, môn phái vào `organization`, kế thừa Series nếu bật, `userEdited = true`), **không bị nhầm lẫn với từ điển thô**.
4. **Unified Model Hub UI (Chuẩn Hình 3 - Tuyệt đối không dùng tag `VMODEL`):** Đưa Cài đặt TTS ra menu Cài đặt chính; tinh giản thông tin kỹ thuật rườm rà (ẩn tên file zip, ẩn SHA-256); chuyển đổi thẻ mô hình sang dạng Avatar badge ngôn ngữ (VI/ZH/EN), tags chuẩn DrDucBook (`Piper`, `ZeroTTS`, `ONNX`, `Offline`, `Zstd`), dòng thông số súc tích và nút download tròn tím thanh thoát.

---

## 2. QUY CHUẨN THUẬT TOÁN DỊCH QT CỦA DRDUCBOOK (PURE QT)

- **Thứ tự Ưu tiên Từ điển:** `Names.txt` (ưu tiên cao nhất) $\rightarrow$ `VietPhrase.txt` $\rightarrow$ `Phu.txt` / `ChinesePhonetic.txt` $\rightarrow$ `HanViet.txt` (fallback 1 ký tự).
- **Thuật toán duyệt:** Left-to-Right Greedy Longest Match (từ dài nhất khớp trước).
- **Tuyệt đối Loại bỏ Ngoại lai:**
  - ✂️ **Xóa Jieba:** Không dùng tokenizer CJK làm sai lệch từ ghép có sẵn trong từ điển.
  - ✂️ **Xóa Beam Search:** Không dùng Viterbi đa đường đi, giữ thuật toán tham lam mộc mạc nguyên bản.
  - ✂️ **Xóa Chế độ xưng hô (Pronoun Mode):** Để nguyên đại từ xưng hô tự nhiên từ từ điển.
  - ✂️ **Xóa CSV:** Toàn bộ từ điển nhập/xuất và lưu trữ bằng file `.txt` gốc theo định dạng `Từ_Trung=Từ_Việt`.
- **Tối ưu Bổ trợ:** Bóc tách tiêu đề chương Hán tự (chuyển sang số Ả Rập chuẩn), chuyển đổi Phồn-Giản $O(1)$, và chia batch Coroutines song song trên đa nhân CPU giúp tăng tốc gấp 5 lần ($\le 150\text{ms}$/chương).

---

## 3. QUY TRÌNH GATEKEEPER & BẢNG PHÂN CÔNG 7 PHASES

| Phase | Tên Phase & File Kế Hoạch | Trọng tâm công việc | Gatekeeper Nghiệm Thu |
|:---:|---|---|:---:|
| **01** | [**Phase 01: VBook DRM & Crypto**](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261014-2305-drducbook-vbook-parity/phase-01-vbook-drm-crypto.md) | Tích hợp JNI `SourceCryptoNative` (`libvbcrypto.so`), giải mã DRM V1/V2, Salt, Magic Header | 📦 Build APK Debug $\rightarrow$ User tự test nguồn DRM |
| **02** | [**Phase 02: VBook JSBridge Engine**](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261014-2305-drducbook-vbook-parity/phase-02-vbook-jsbridge-engine.md) | Nâng cấp `VbookExecutor` sang chuẩn `JSBridge.execFunction`, nhúng `core.js` & `crypto.js` shim | 📦 Build APK Debug $\rightarrow$ User tự test chạy extension JS |
| **03** | [**Phase 03: VBook Host Handlers**](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261014-2305-drducbook-vbook-parity/phase-03-vbook-host-handlers.md) | Bổ sung `Graphics2D` Canvas ghép ảnh Manga xáo trộn, `Headless Browser` vượt Cloudflare, `LocalDatabase` | 📦 Build APK Debug $\rightarrow$ User tự test đọc Manga xáo trộn |
| **04** | [**Phase 04: Multi-Category NER (9 Danh Mục), Tây-Nhật-Hàn & Dual Batch Import**](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261014-2305-drducbook-vbook-parity/phase-04-multi-category-ner-story-memory.md) | Quét NER đa chương (**mặc định 50 chương**); **9 danh mục**; Tái tạo tên Tây (Tân Hoa Xã), Nhật (Naruto, Uchiha...), Hàn (Kim Hyun...); Chỉnh sửa & xóa từ rác; **Nạp hàng loạt kép vào Từ điển QT VÀ Story Memory** theo thiết lập | 📦 Build APK Debug $\rightarrow$ User tự test quét 50 chương, sửa/xóa & nạp kép |
| **05** | [**Phase 05: Pure QT Engine & Speed Optimization**](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261014-2305-drducbook-vbook-parity/phase-05-qt-engine-quality-speed-optimization.md) | Khôi phục QT gốc (Longest Match, xóa Jieba, xóa Beam Search, xóa Pronoun Mode, xóa CSV chỉ dùng TXT gốc); chuẩn hóa số chương Hán tự; Coroutines song song | 📦 Build APK Debug $\rightarrow$ User tự test tốc độ & độ mộc mạc QT |
| **06** | [**Phase 06: TTS Settings, Compact Blocks & Model Hub UI**](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261014-2305-drducbook-vbook-parity/phase-06-tts-settings-unified-model-hub-ui.md) | Thêm mục TTS vào `ConfigNavScreen`, tinh giản block info, thiết kế lại Model Hub theo chuẩn Hình 3 (bỏ tag `VMODEL`) | 📦 Build APK Debug $\rightarrow$ User tự test giao diện Model Hub |
| **07** | [**Phase 07: Testing & Dual-Engine Assurance**](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261014-2305-drducbook-vbook-parity/phase-07-testing-verification.md) | Kiểm thử tương thích toàn diện: VBook runtime, NER 9 danh mục & Latin reconstruction, Pure QT benchmark, Model Download và bảo toàn 100% Legado | 📦 Build APK Debug Final $\rightarrow$ Nghiệm thu toàn diện |

---

## 4. LỆNH ĐIỀU KHIỂN NHANH (QUICK COMMANDS)
- Bắt đầu Phase 1 (DRM): `/code phase-01`
- Bắt đầu Phase 4 (NER 9 danh mục & Tái tạo tên Tây-Nhật-Hàn & Nạp kép): `/code phase-04`
- Bắt đầu Phase 5 (Khôi phục QT gốc thuần túy & Coroutines song song): `/code phase-05`
- Bắt đầu Phase 6 (UI Model Hub chuẩn Hình 3 & TTS): `/code phase-06`
- Kiểm tra tiến độ: `/next`
- Lưu trạng thái: `/save-brain`
