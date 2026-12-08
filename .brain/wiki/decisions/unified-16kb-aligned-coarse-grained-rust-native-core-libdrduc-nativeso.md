---
title: Unified 16KB-Aligned Coarse-Grained Rust Native Core (libdrduc_native.so)
type: decision
slug: unified-16kb-aligned-coarse-grained-rust-native-core-libdrduc-nativeso
category: decisions
created: 2026-12-08T16:48:44
updated: 2026-12-08T16:48:44
status: active
source: /plan
tags: ["architecture", "plan", "rust", "jni", "16kb-page-size", "quick-translator", "dfa"]
---

# Unified 16KB-Aligned Coarse-Grained Rust Native Core (libdrduc_native.so)

Consolidate CPU/GC hotspots (QuickTranslator QTDCT001 mmap/DirectByteBuffer, ReplaceRules Hybrid Aho-Corasick + DFA, DictZip miniz_oxide 4-chunk LRU, Audio 80-Mel realfft + BPE/WordPiece UTF-16 tokenizers, CENC MP4 AES-128-CTR mmap, DeepSeekHashV1 23/24-round PoW) into a single Cargo workspace producing one 16KB-aligned cdylib (libdrduc_native.so) across arm64-v8a, armeabi-v7a, x86_64 via :modules:native-core with @Keep R8 rules (ERR_0006) and FeatureFlag Kotlin fallbacks. Keep Android UI/StaticLayout, Rhino @js:/PCRE backreference rules, and ONNX orchestration in modularized Kotlin.
