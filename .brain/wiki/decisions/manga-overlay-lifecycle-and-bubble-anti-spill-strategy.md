---
title: Manga Overlay Lifecycle and Bubble Anti Spill Strategy
type: decision
slug: manga-overlay-lifecycle-and-bubble-anti-spill-strategy
category: decisions
created: 2026-11-02T01:27:46
updated: 2026-11-02T01:27:46
status: active
source: /plan
tags: ["manga", "ocr", "overlay", "typography", "decision"]
---

# Manga Overlay Lifecycle and Bubble Anti Spill Strategy

Context: Manga reader Webtoon continuous scroll causes overlay desync, missed bubbles, and text spilling out of panels. Rationale: Reset overlay on view recycle, bind 1-to-1 imageUrl tag, fix fitLines fallback from single-line to multi-tier downscale, apply boundary clamping and AABB collision separation. Alternatives: Static page rendering (too slow for webtoon). Impact: Prevents overlay bleed-through, fixes text overflowing panels, and eliminates bubble collisions.
