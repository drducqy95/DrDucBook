# Phase 06: Verification, Benchmark & Runtime Testing

Status: ⬜ Pending
Dependencies: Phase 05

## Objective
Kiểm thử toàn diện, đo lường hiệu năng và xác thực chất lượng thực tế của toàn bộ pipeline NER & Relationship Graph trên các chương tiểu thuyết thật:
1. Chạy Unit Tests và Instrumentation Tests trên Android.
2. Kiểm tra quét batch 50 - 100 chương truyện tiên hiệp nặng (ví dụ: *Đấu Phá Thương Khung*, *Cổ Chân Nhân*).
3. Đánh giá chất lượng phân loại 9 danh mục thực thể và độ chính xác của đồ thị xưng hô.
4. Xác thực runtime trên LDPlayer (Android 14) và thiết bị thực tế (Huawei Nova 12 SE), build APK release.

## Requirements

### Functional
- [ ] Chạy kiểm thử quét toàn bộ chương 1 của tiểu thuyết mẫu:
  - Bóc tách đầy đủ nhân vật chính, nhân vật phụ, môn phái, địa danh, công pháp, vũ khí, cảnh giới.
  - Tự động dựng quan hệ: ví dụ "Tiêu Viêm" ↔ "Dược Lão" (Thầy trò, Sư tôn ↔ Đồ nhi), "Tiêu Viêm" ↔ "Tiêu Huân Nhi" (Đạo lữ, Phu quân ↔ Nương tử / Huynh ↔ Muội).
  - Kết xuất Graph tương tác hiển thị trên Story Memory Wiki.
- [ ] Kiểm tra cơ chế tự động đồng bộ thực thể đã quét vào từ điển QuickDictionary và tự động áp dụng vào bộ dịch QuickTranslator / NMT.
- [ ] Kiểm thử biên (Edge Cases):
  - Chương rỗng, chương toàn thơ/vần, chương không có nhân vật.
  - Tên nhân vật 1 chữ hoặc tên nhân vật dài bất thường (4-6 chữ Hán).
  - Tên ngoại quốc phiên âm Hán tự (ví dụ: "Tiêu Ân", "Hắc Trạch", "Arthur").

### Non-Functional
- [ ] Tốc độ quét batch 50 chương: $\le 10$ giây trên điện thoại tầm trung.
- [ ] 100% Kotlin unit test pass.
- [ ] Biên dịch sạch `compileAppDebugKotlin` và build thành công APK không lỗi R8/Proguard.

## Implementation Steps
1. [ ] Viết Unit Test `DrDucNerEngineTest.kt` kiểm tra inference với chuỗi văn bản tiếng Trung chuẩn.
2. [ ] Viết Integration Test `FullNerAndRelationshipPipelineTest.kt` chạy từ Raw Text -> NER -> Relation Extractor -> Graph Builder -> Room DB.
3. [ ] Đo đạc benchmark tốc độ (latency), RAM và CPU footprint.
4. [ ] Build APK debug và cài đặt lên máy ảo LDPlayer / thiết bị thật qua adb.
5. [ ] Chụp màn hình xác thực giao diện quét NER 9 danh mục và Story Wiki Graph.

## Files to Create/Modify
- `app/src/test/java/io/legado/app/help/nlp/DrDucNerEngineTest.kt` - Unit tests cho NER Engine.
- `app/src/test/java/io/legado/app/domain/usecase/FullNerPipelineTest.kt` - Integration tests toàn trình.
- `docs/reports/drduc_ner_evaluation_report.md` - Báo cáo tổng kết hiệu năng và độ chính xác.

## Test Criteria
- [ ] 100% Unit Tests & Integration Tests pass.
- [ ] Tốc độ quét $\ge 15$ chương/giây.
- [ ] Đồ thị xưng hô hiển thị chính xác, không có lỗi runtime crash.
- [ ] Biên dịch hoàn tất `assembleAppDebug` / `assembleAppRelease`.

---
Next Phase: Hoàn thành toàn bộ Milestone P185!
