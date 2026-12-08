# Phase 03: Expand Vietnamese Watermark Regex

Status: ⬜ Pending

## Objective
Mở rộng bộ regex nhận diện rác watermark tiếng Việt trong `ContentProcessor.kt` để tự động dọn sạch các biến thể credit như "Từ chương X - Y: Editor: ...", "Từ chương X trở đi: Edit".

## Implementation Steps
1. [ ] Bổ sung pattern nhận diện rác credit vào `WATERMARK_PREFIX_REGEX` trong `ContentProcessor.kt`:
   - Pattern: `^(?:Từ chương\s+\d+.*?(?:Editor|Edit|Dịch|Biên dịch|Biên tập).*)$`
2. [ ] Bảo đảm không ảnh hưởng đến văn bản nội dung cốt truyện.

## Files to Modify
- `app/src/main/java/io/legado/app/help/book/ContentProcessor.kt`
