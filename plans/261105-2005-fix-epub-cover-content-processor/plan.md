# Plan: Fix EPUB Cover & Endpaper in ContentProcessor

Phân tích nguyên nhân gốc 1:1 và sửa chữa lỗi xoá nhầm thẻ ảnh bìa/tờ gác trong ContentProcessor.kt.

- Phase 1: Fix removeDuplicateTitlesAware in ContentProcessor.kt
- Phase 2: Protect img tags and update TextChapterLayout page height
- Phase 3: Compile, Build Debug APK & Verify on Huawei Nova 12 SE
