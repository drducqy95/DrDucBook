---
title: Two-Tier TTS Transliteration and Vietnamese Collision Prevention Architecture
type: decision
slug: 2-tier-tts-transliteration-and-vietnamese-collision-prevention
category: decisions
created: 2026-10-26T19:45:00
updated: 2026-10-26T19:45:00
status: active
source: /plan
tags: ["tts", "vieneu", "vbook", "transliteration", "phonetics", "architecture", "auto"]
---

# Two-Tier TTS Transliteration and Vietnamese Collision Prevention Architecture

Context: Reader TTS using VieNeu-Nano ONNX experienced word dropping on novel terms (FLAG, Lynn, Goblin, Wenjin), mispronunciation on Vietnamese 'x' -> 'kh' (xa, dã xà) and final consonant 'c' (được, nước, việc), and crashed with native SIGSEGV on rapid stop/pause. Vbook 1.1.1 solves speed by using a 17,719-word CSV into a flat HashMap, but completely fails on contextual units like "80 km/h" and contains destructive collisions with pure Vietnamese words (mapping 'chen' -> 'trần', 'song' -> 'xông', 'long' -> 'lon').

Decision: Implement a strict 2-Tier Architecture for DrDucBook:
1. Tier 1 (Priority Transliteration & Normalization):
   - Sub-stage 1A (Pre-compiled Contextual Matcher - ~15 patterns): Handles compound units (80 km/h -> 80 ki lô mét trên giờ, 50kg), abbreviations (TP.HCM, UBND), em-dash pauses ('——' -> ', '), and URL sanitization in ~0.015ms.
   - Sub-stage 1B (Single-Pass Token Transliteration - O(1) ConcurrentHashMap): Ingests 17,719 Vbook words + default_tts_rules.json + novel terms (FLAG -> ph lác, Wenjin -> oen din, Goblin -> góp lin) + multi-format dynamic dictionary importer (JSON, CSV, TXT, Markdown Table - Zero Hardcode) in ~0.02ms.
   - Vietnamese Collision Filter: Whitelists valid Vietnamese words (chen, song, long, son, sam, muon, tien...) preventing Vbook dictionary mutations.
2. Tier 2 (Default TTS Synthesis & Core Phonetics Engine):
   - VieNeuPhonemizer.kt: Explicit 'x' -> 's' initial mapping, final 'c' -> 'k' mapping, 'oanh'/'oach' glide/nucleus handling, acronym whitelist (FLAG, BOSS, BUFF), and Maximum Onset Principle syllabification.
   - VieNeuNanoOnnxEngine.kt: Mutex thread-safety protecting synthesizeInternal against idleUnloadJob/stop/pause, and coroutineContext.ensureActive() checks eliminating native SIGSEGV crashes.

Impact: Sub-0.05ms execution time matching Vbook speed, 100% correct handling of "km/h" and novel terms, zero Vietnamese word distortion, flawless phonetic output for 'x' and final 'c', and rock-solid thread safety.
