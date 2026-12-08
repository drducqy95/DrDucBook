---
title: Use Gemini 3.5 Transcribe for Video Auto Subtitles and Password Masking for HF Token
type: decision
slug: use-gemini-35-transcribe-for-video-auto-subtitles-and-password-masking-for-hf-token
category: decisions
created: 2026-11-03T23:36:29
updated: 2026-11-03T23:36:29
status: active
source: /plan
tags: ["p171", "gemini-stt", "security", "auto"]
---

# Use Gemini 3.5 Transcribe for Video Auto Subtitles and Password Masking for HF Token

Context: Cần bảo mật token Hugging Face tránh rò rỉ khi copy và hỗ trợ model STT/TTS từ Gemini API để tạo phụ đề video tự động. Rationale: Gemini 3.5 Transcribe là model chuyên dụng của Google cho STT và timestamps WebVTT; PasswordVisualTransformation kết hợp Anti-Copy Clipboard đảm bảo token chỉ hiển thị và copy dạng ****. Alternatives: Dùng inline multimodal text prompt chậm hơn hoặc để plaintext token nguy hiểm. Impact: Tăng cường bảo mật và nâng cao độ chính xác, tốc độ tạo phụ đề video.
