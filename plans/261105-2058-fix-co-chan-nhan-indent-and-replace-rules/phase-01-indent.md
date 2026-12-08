# Phase 01: Fix Indentation in `TextChapterLayout.kt`

Status: ⬜ Pending

## Objective
Cho phép tất cả các đoạn văn HTML/EPUB thông thường (không có DropCap) được áp dụng thụt lề đầu dòng thông qua `DropCapHtmlSupport.lineIndents()`.

## Implementation Steps
1. [ ] Trong `TextChapterLayout.setTypeHtml()`, tách điều kiện tính `indents`:
   - Nếu `hasDropCap`: giữ nguyên lặp `repeat(3)`.
   - Nếu `!hasDropCap`: vẫn gọi `DropCapHtmlSupport.lineIndents(spanned, staticLayout, defaultIndentPx, textPaint.textSize)`. Nếu kết quả `!= null`, tái tạo `staticLayout = createLayout(indents)`.
2. [ ] Bảo đảm các khối căn giữa (`ALIGN_CENTER`) tiếp tục không bị thụt lề.

## Files to Modify
- `app/src/main/java/io/legado/app/ui/book/read/page/provider/TextChapterLayout.kt`
