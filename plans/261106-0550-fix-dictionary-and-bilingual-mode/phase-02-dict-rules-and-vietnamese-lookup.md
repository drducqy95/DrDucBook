# Phase 02: Bổ Sung Quy Tắc Từ Điển Mặc Định & Hỗ Trợ Tra Từ Tiếng Việt/Hán Việt

Status: ✅ Complete
Dependencies: Phase 01

## Objective
Khôi phục và nâng cấp khả năng tra từ điển (`DictSheet`) để hoạt động tốt cho cả tiếng Việt, từ Hán Việt, tiếng Trung và tiếng Anh. Cung cấp bộ quy tắc từ điển trực tuyến chất lượng cao mặc định và xử lý linh hoạt khi chưa có file từ điển offline.

## Requirements

### Functional
1. Cập nhật `app/src/main/assets/defaultData/dictRules.json`:
   - Bổ sung quy tắc từ điển Hán Việt trực tuyến (vd: Hán Việt Thiều Chửu / Giác Ngộ / TuDienOnline / VDict).
   - Bổ sung quy tắc từ điển Tiếng Việt trực tuyến (vd: Soha Tra từ / VDict tiếng Việt / Từ điển Tiếng Việt).
   - Bổ sung quy tắc từ điển Anh - Việt trực tuyến (vd: Soha Anh-Việt / Laban Dict / VDict).
   - Giữ lại Baidu Hanyu cho tiếng Trung.
2. Nâng cấp `DictViewModel.kt`:
   - Khi load từ tra cứu, phát hiện ngôn ngữ/bảng chữ cái của từ (`detectLocale`):
     - Nếu từ là tiếng Việt hoặc từ Latinh: ưu tiên hiển thị tab Từ điển Tiếng Việt / Anh - Việt trước.
     - Nếu từ chứa chữ Hán: hiển thị tab Hán Việt, Chi tiết chữ Hán, Quick Translator, và Baidu Hanyu.
   - Thêm tab "Giải nghĩa / AI Tra từ" hoặc fallback thân thiện khi không tìm thấy từ trong kho offline thay vì để màn hình trống rỗng.
3. Cơ chế tự động import/cập nhật `dictRules`:
   - Khi app khởi chạy hoặc khi bảng `dictRules` chưa có các quy tắc tiếng Việt mới, tự động đồng bộ từ `defaultData/dictRules.json`.

## Implementation Steps
1. Soạn thảo các quy tắc trong `defaultData/dictRules.json` với selector Jsoup chính xác:
   - Từ điển Hán Việt (tudienhanviet.org hoặc hvdic.thivien.net).
   - Từ điển Tiếng Việt (tratu.soha.vn hoặc vdict.com).
   - Từ điển Anh-Việt (tratu.soha.vn).
2. Sửa `DictRuleRepository.kt` hoặc `AppDatabase.kt` để cập nhật/nạp các rule mới nếu chưa có.
3. Tinh chỉnh `DictViewModel.kt`:
   - Logic sắp xếp tab thông minh theo loại ký tự được tra.
   - Xử lý trạng thái rỗng (`emptyReason`) với nút gợi ý tra trên trình duyệt hoặc tra bằng AI.

## Files to Modify
- `app/src/main/assets/defaultData/dictRules.json`
- `app/src/main/java/io/legado/app/ui/dict/DictViewModel.kt`
- `app/src/main/java/io/legado/app/ui/dict/DictSheet.kt`
- `app/src/main/java/io/legado/app/data/repository/DictRuleRepository.kt`

## Test Criteria
- [ ] Bôi đen từ tiếng Việt (ví dụ "cường giả", "nguyên thạch", "tu vi", "bác sĩ") và ấn Tra từ: `DictSheet` mở ra với các tab tra từ tiếng Việt/Hán Việt có định dạng đẹp mắt.
- [ ] Bôi đen chữ Hán (ví dụ "魔", "道", "穿越"): `DictSheet` hiển thị giải nghĩa Hán Việt, âm đọc và cấu tạo chữ.

---
Next Phase: [phase-03-quick-dict-selection-in-reader.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261106-0550-fix-dictionary-and-bilingual-mode/phase-03-quick-dict-selection-in-reader.md)
