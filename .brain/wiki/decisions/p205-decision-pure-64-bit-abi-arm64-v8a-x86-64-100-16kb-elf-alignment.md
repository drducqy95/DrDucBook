---
title: P205 Decision: Pure 64-Bit ABI (arm64-v8a + x86_64) & 100% 16KB ELF Alignment
type: decision
slug: p205-decision-pure-64-bit-abi-arm64-v8a-x86-64-100-16kb-elf-alignment
category: decisions
created: 2026-12-19T06:49:21
updated: 2026-12-19T06:49:21
status: active
source: /plan
tags: ["p205", "architecture", "native", "16kb", "auto"]
---

# P205 Decision: Pure 64-Bit ABI (arm64-v8a + x86_64) & 100% 16KB ELF Alignment

Context: targetSdk=37 requires 16KB page size while 7 64-bit .so libs had 4KB align and armeabi-v7a lacked 6 AI/TTS libs and broke universal APK. Rationale: Dropping armeabi-v7a unifies ABI matrix across all native modules, cuts Rust/CMake CI time by 33%, and fixes universal APK. Impact: Phase 02 enforces p_align >= 0x4000 across all 64-bit .so libs and disables useLegacyPackaging.
