# Phase 03: Unit Testing, Visual Regression & APK Verification

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Kiểm thử tự động và thủ công nhằm xác nhận 100% các từ trong mọi kịch bản tựa sách (ngắn, dài, chữ Hán, tác giả dài) đều nằm hoàn toàn bên trong ô, không bị phình hoặc chạm mép viền.

## Requirements

### Functional
- [ ] Bổ sung Unit Test kiểm tra thuật toán `fitTextSizeForTokens` trong `OrientalCoverAndDictTest.kt`.
- [ ] Sinh ảnh kiểm tra (visual regression tests) với các trường hợp:
  - "Cổ Chân Nhân" (Tên ngắn 3 từ)
  - "Hàng Xóm Của Tôi Là Yêu Quái" (Tên dài 7 từ)
  - "Trọng Sinh Đô Thị Tu Tiên" (Tên dài 6 từ)
  - "蛊真人" (Chữ Hán)
- [ ] Xác nhận biên giới pixel của toàn bộ văn bản sau khi vẽ nằm nghiêm ngặt trong tọa độ của ô.

### Non-Functional
- [ ] Compile không lỗi (`.\gradlew.bat :app:compileAppDebugKotlin`).
- [ ] 100% test cases passed.

## Implementation Steps
1. [ ] Cập nhật unit test trong `app/src/test/java/io/legado/app/help/dict/OrientalCoverAndDictTest.kt`.
2. [ ] Chạy `.\gradlew.bat testAppDebugUnitTest`.
3. [ ] Build APK và render ảnh nghiệm thu.

## Files to Modify
- `app/src/test/java/io/legado/app/help/dict/OrientalCoverAndDictTest.kt`
