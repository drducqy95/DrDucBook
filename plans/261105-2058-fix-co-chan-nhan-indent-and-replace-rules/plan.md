# Plan: Khắc phục Lỗi Thụt Lề & Quy Tắc Lọc Rác Truyện Cổ Chân Nhân (EPUB Engine)

Created: 2026-11-05T20:58:00+07:00
Completed: 2026-11-05T21:18:00+07:00
Status: ✅ Complete
Milestone: P177

## Overview
Khắc phục 2 lỗi lớn hiển thị và xử lý văn bản trong EPUB Engine trên thiết bị Huawei Nova 12 SE đối với tác phẩm "Cổ Chân Nhân":
1. Lỗi thụt lề đầu dòng bị mất hoàn toàn (0 px indent) do lời gọi `DropCapHtmlSupport.lineIndents` bị chặn sau điều kiện `if (hasDropCap)`.
2. Lỗi quy tắc lọc rác không hoạt động đối với văn bản nhiều dòng và chứa ký tự khoảng trắng đặc biệt (`\u00A0` / `&nbsp;`), do các đoạn văn EPUB bị cô lập trong từng khối `<usehtml>` riêng biệt.

## Phases

| Phase | Name | Status | Progress |
|-------|------|--------|----------|
| 01 | Fix Indentation in `TextChapterLayout.kt` | ✅ Complete | 100% |
| 02 | Multiline Replace & NBSP Normalization in `ContentProcessor.kt` | ✅ Complete | 100% |
| 03 | Expand Vietnamese Watermark Regex | ✅ Complete | 100% |
| 04 | Build Debug APK & Verification on Device | ✅ Complete | 100% |

## Verification Results
- Mở truyện "Cổ Chân Nhân": Các đoạn văn xuôi hiển thị thụt đầu dòng 2 ký tự chuẩn xác, tiêu đề căn giữa không bị thụt lề.
- Phần Giới thiệu: Các dòng rác credit nhiều dòng đã được làm sạch hoàn toàn.
- Đã cài đặt APK lên Huawei Nova 12 SE và kiểm chứng người dùng xác nhận thành công 100%.
