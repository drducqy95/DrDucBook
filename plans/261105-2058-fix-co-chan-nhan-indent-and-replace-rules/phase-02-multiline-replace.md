# Phase 02: Multiline Replace & NBSP Normalization in `ContentProcessor.kt`

Status: ⬜ Pending

## Objective
Hỗ trợ các quy tắc lọc rác đa dòng (vắt qua nhiều thẻ HTML/khối `<usehtml>`) và chuẩn hóa khoảng trắng không ngắt (`\u00A0`).

## Implementation Steps
1. [ ] Trong `ContentProcessor.applyReplaceRulesToHtmlBlock()`:
   - Chuẩn hóa ký tự khoảng trắng `\u00A0` và các khoảng trắng Unicode về khoảng trắng tiêu chuẩn `\u0020` khi so khớp pattern literal và regex.
2. [ ] Bổ sung cơ chế `applyMultilineReplaceRulesToHtmlBlocks()` trong `ContentProcessor`:
   - Quét các quy tắc lọc rác có chứa ký tự xuống dòng `\n`.
   - Ghép nối text sạch giữa các khối `<usehtml>` liên tiếp và so khớp.
   - Khi phát hiện khớp, xóa hoặc thay thế tương ứng các khối HTML liên quan trong `useHtmlMap`.

## Files to Modify
- `app/src/main/java/io/legado/app/help/book/ContentProcessor.kt`
