---
title: Audiobook Concurrency & Reader Priority Lock
type: decision
slug: audiobook-concurrency-reader-priority-lock
category: decisions
created: 2026-10-30T08:42:36
updated: 2026-10-30T08:42:36
status: active
source: /plan
tags: ["tts", "concurrency", "architecture", "decision"]
---

# Audiobook Concurrency & Reader Priority Lock

Context: Cả Reader TTS và Studio Export đều sử dụng ONNX Runtime. Rationale: Reader TTS là tương tác người dùng trực tiếp, có quyền ưu tiên cao nhất (#1). Studio Export phải tự động pause/resume không gây xung đột CPU/JNI lock. Alternatives: Chạy song song (gây OOM/lag), Chặn Reader (trải nghiệm xấu). Impact: Tránh hoàn toàn crash native ONNX.
