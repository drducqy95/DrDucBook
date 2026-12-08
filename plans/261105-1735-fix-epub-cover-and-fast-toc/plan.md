# Plan: Fix EPUB Cover/Endpaper & Ultra-Fast TOC Optimization

Created: 2026-11-05T17:35:00+07:00
Status: 🟡 In Progress
Milestone: P176-EPUB-ENGINE-VBOOK-PARITY

## Overview
Đại tu hệ thống phân trang và hiển thị EPUB của DrDucBook đối chiếu với kiến trúc engine vBook:
1. Sửa triệt để lỗi không hiển thị Bìa (`cover.xhtml`) và Tờ gác (`endpaper.xhtml`) trong truyện Hàng Xóm Của Tôi Là Yêu Quái.
2. Tối ưu hóa siêu tốc thời gian phân trang chương Mục lục (`toc.xhtml` 2.938 links) của Cổ Chân Nhân.
3. Xác thực trực quan 1:1 trên thiết bị Huawei Nova 12 SE (`2FK0224429001286`).

## Phases

| Phase | Name | Status | Progress |
|---|---|---|---|
| 01 | Đại tu toạ độ vẽ & RenderNode cho Cover/Endpaper | ⬜ Pending | 0% |
| 02 | Tối ưu hóa siêu tốc chương Mục Lục Cổ Chân Nhân | ⬜ Pending | 0% |
| 03 | Cài đặt thiết bị thật Huawei Nova 12 SE & Kiểm chứng | ⬜ Pending | 0% |

## Quick Commands
- Start Phase 1: `/code phase-01`
- Check progress: `/next`
- Save context: `/save-brain`
