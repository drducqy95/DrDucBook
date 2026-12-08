# Phase 02: Tích Hợp Full Dữ Liệu Offline & Sửa ShowRule

Status: ⬜ Pending
Dependencies: Phase 01

## 1. Objective

Tạo công cụ đóng gói database SQLite `offline_dict.db` nén gọn chứa đầy đủ các bộ từ điển: `ThieuChuu.txt`, `LacViet.txt`, `TrichDan.txt`, `SPDict-Anh-Viet-Anh`, `star_trungviet`, `Wikipedia`. Nạp database này vào app và kết nối với [`DictViewModel.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/ui/dict/DictViewModel.kt). Sửa quy tắc online fallback `showRule` trong `dictRules.json`.

## 2. Requirements

### Functional
- [ ] **Công cụ đóng gói SQLite Database `tools/build_offline_dict_db.py`:**
  - Nạp 10,026 chữ Hán từ `ThieuChuu.txt` vào bảng `dict_content`.
  - Nạp 66,450 từ ghép từ `LacViet.txt` vào bảng `dict_content`.
  - Nạp 23,449 mục từ từ `TrichDan.txt` vào bảng `dict_content`.
  - Nạp chỉ mục `(word, offset, length)` của `star_trungviet` (161,194 dòng) vào bảng `dict_entries`.
  - Nạp chỉ mục của `SPDict-Anh-Viet-Anh` (513,876 dòng) vào bảng `dict_entries`.
  - Nạp chỉ mục của `Wikipedia` (218,181 dòng) vào bảng `dict_entries`.
  - Tạo các chỉ mục B-Tree: `idx_dict_content_word` và `idx_dict_entries_word` với `COLLATE NOCASE`.
  - Xuất ra file database `offline_dict.db` chuẩn SQLite.
- [ ] **Tích hợp vào App (`DictViewModel.kt` & `HanVietCharacterHelper.kt`):**
  - Tự động nhận diện file `offline_dict.db` trong `getExternalFilesDir("dict")` hoặc assets.
  - Khi người dùng tra từ trong reader:
    - Nếu tra chữ Hán đơn (ví dụ `并`, `道`, `修`, `真`): Trả về Tab **Hán Việt (Thiều Chửu Offline)** và Tab **Lạc Việt (Offline)**.
    - Nếu tra từ ghép tiếng Trung (ví dụ `长生`, `修真`): Trả về Tab **Lạc Việt (Offline)** hoặc **Trung - Việt (StarDict)**.
    - Nếu tra tiếng Anh (ví dụ `hello`, `world`): Trả về Tab **Anh - Việt (SPDict Offline)**.
    - Nếu tra tiếng Việt (ví dụ `Hồ Chí Minh`, `Việt Nam`): Trả về Tab **Bách Khoa (Wikipedia Offline)**.
- [ ] **Sửa Online Rule `dictRules.json`:**
  - Cập nhật quy tắc `Hán Việt Thiều Chửu`:
    - `showRule`:
      ```javascript
      @js:var jsoup = org.jsoup.Jsoup.parse(result);
      jsoup.select("script, style, form, #LookupForm, .vbtn-group, .main-form-row, .ads-col, ins, header, footer, .adsense-unit, #dark-mode-selector").remove();
      jsoup.select(".info, .hvres, .multi-words-list").outerHtml();
      ```
    - Tự động đồng bộ cập nhật vào Room database `dictRules` trên thiết bị.

## 3. Implementation Steps

1. [ ] Viết script `tools/build_offline_dict_db.py` và sinh file `offline_dict.db` hoàn chỉnh.
2. [ ] Cập nhật `HanVietCharacterHelper.kt` để truy vấn trực tiếp bảng `dict_content` trong `offline_dict.db`.
3. [ ] Cập nhật `DictViewModel.kt` hiển thị kết quả các từ điển offline theo tabs tương ứng.
4. [ ] Cập nhật `dictRules.json` và cơ chế auto-sync trong `DefaultData.kt` / `DictRuleRepository.kt`.

## 4. Files to Modify/Create
- `tools/build_offline_dict_db.py` (New)
- `app/src/main/java/io/legado/app/help/dict/HanVietCharacterHelper.kt`
- `app/src/main/java/io/legado/app/ui/dict/DictViewModel.kt`
- `app/src/main/assets/defaultData/dictRules.json`

---
Next Phase: [Phase 03: Dual Nano AI TTS (Chinese & English)](phase-03-dual-nano-ai-tts-zh-en.md)
