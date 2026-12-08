---
title: Lock Game Module for Release Builds
type: decision
slug: lock-game-module-for-release-builds
category: decisions
created: 2026-10-22T21:57:56
updated: 2026-10-22T21:57:56
status: active
source: /plan
tags: ["game", "release", "isolation", "auto"]
---

# Lock Game Module for Release Builds

Context: Tam thoi khoa module Game khoi ban Release de giam dung luong APK va tap trung nguon luc vao fix loi. Rationale: Su dung buildConfigField ENABLE_GAME_MODULE va asset exclude game/**, an tile Workspace va bao ve Navigation route. Alternatives: Xoa bo source code Game (khong phu hop vi lam mat toan bo cong suc da phat trien). Impact: Ban release nhe hon, khong lo module game chua hoan thien, tap trung on dinh app.
