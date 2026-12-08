---
title: Curated WebP Game Asset Pipeline and Zero-Allocation Canvas UI
type: decision
slug: curated-webp-game-asset-pipeline-and-zero-allocation-canvas-ui
category: decisions
created: 2026-10-21T06:43:22
updated: 2026-10-21T06:43:22
status: active
source: /plan
tags: ["game", "asset", "ui", "compose", "webp"]
---

# Curated WebP Game Asset Pipeline and Zero-Allocation Canvas UI

Context: UI Game rat don so vi toan bo asset hon 3300 file o tools/Game/extracted_game_data chua duoc import vao Android app, man hinh dang dung Canvas ve cac hinh tron mau phang va Material Icon thuan. Rationale: Chon loc ~200 asset tinh hoa gom Map parchment, Node sprites, Avatars, Skills, Items, nen sang WebP lossless de bundle tong cong duoi 3.5MB, dung Coil ImageLoader va zero-allocation drawWithCache tren Canvas Compose. Alternatives: De nguyen asset lon hon 100MB (gay phinh to APK) hoac tiep tuc dung Canvas hinh hoc phang (trai nghiem rat don so). Impact: Nang cap giao dien game len dang cap Studio Roguelike 60 FPS ma khong gay cham ung dung.
