---
title: Pure ONNX Piper Engine with Phonetic Harmonization
type: decision
slug: pure-onnx-piper-engine-with-phonetic-harmonization
category: decisions
created: 2026-10-16T01:15:04
updated: 2026-10-16T01:15:04
status: active
source: /plan
tags: ["tts", "piper", "onnx", "harmonization", "architecture", "auto"]
---

# Pure ONNX Piper Engine with Phonetic Harmonization

Context: Piper and Valtec are monolingual Vietnamese models with strictly Vietnamese symbol vocabularies. Raw foreign IPA causes UNK (ID 305) in Valtec and missing token/glitch in Piper. Additionally, Piper's TTS path previously relied on OfflineTts from sherpa-onnx and required espeak-ng-data (duplicating ~36 MB on disk). Rationale: Preserve sherpa-onnx.aar in the project for future and ongoing Speech-to-Text (STT), Automatic Speech Recognition (ASR), and voice command features. Decouple sherpa-onnx strictly from the Piper TTS synthesis loop, replacing OfflineTts with Pure ONNX PiperDirectOnnxEngine via onnxruntime-android directly. Deploy Dual-Layer Phonetic Harmonizer (text-level pacing and phonetic mapping) to safely map foreign words (En, Fr, De, It, Ja, Ko) into Vietnamese acoustic representations without UNK errors. Impact: Bypasses espeak-ng-data runtime disk copying in TTS, preserves reader highlight via SpeechTextMapping, maintains full STT/ASR capability in the codebase, zero crashes.
