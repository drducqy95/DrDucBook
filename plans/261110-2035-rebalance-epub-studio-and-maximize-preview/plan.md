# Plan Milestone P202: Tái Cấu Trúc Bố Cục Studio EPUB & Tối Đa Hóa Không Gian Preview

## 1. Problem Statement & Visual Evidence
From screenshot `media_1794317719497_a231b978.jpg`:
- Bulk banner box ("Biên Tập Trước Xuất Bản & Đóng Gói EPUB 3.0...") wastes ~80px vertical height.
- Settings panel is too wide (440px, ~45% screen width) with excessive empty space.
- The phone mockup is cramped to ~410px, and its inner header piles up 5 rows of controls + 3 rows of toolbar, leaving only ~250px reading height (<30% of total height).
- User sees only 3 lines of text in the book reading preview.

## 2. Proposed Architecture & Layout
- Topbar EPUB: 1 single streamlined row (~38px) containing chapter nav, ratio selector, nav mode, font/theme controls, and reload/export buttons.
- Settings Panel: narrowed to 320px with a 1-click collapse/expand toggle button (`[◀ Cài Đặt]`).
- E-Reader Mockup:
  - Outer frame takes full remaining width (`flex: 1`).
  - Sleek minimal bezel header (~24px).
  - Single-line compact editing toolbar (~32px, `white-space: nowrap`).
  - Viewport `#epubPreviewViewport` occupies ~88% of frame height.
- Fully omni-responsive: Phone (390px centered), Kindle (620px), Desktop Full (100%), Landscape & Portrait.

## 3. Execution Phases
- Phase 1: Streamline topbar into 1 row, remove white banner.
- Phase 2: De-clutter mockup header & toolbar to 1 line, expand reading viewport.
- Phase 3: Resize settings panel to 320px & implement collapsible toggle.
- Phase 4: Automated tests & live verification across all 117+ tests.
