---
title: P197-Dataset-NER-LuatNhan-Skill
type: decision
slug: p197-dataset-ner-luatnhan-skill
category: decisions
created: 2026-11-10T08:00:32
updated: 2026-11-10T08:00:32
status: active
source: /plan
tags: ["dataset", "ner", "luatnhan", "skill", "auto"]
---

# P197-Dataset-NER-LuatNhan-Skill

Bối cảnh: Dataset 270 chương còn thiếu 145 chương NER/REL, cú pháp NER còn chú thích và gom nhóm //, tên riêng ngoại lai (Nhật, Âu Mỹ, Anime) chưa dịch chuẩn. Quyết định: 1) Phủ 100% NER và REL cho 270 chương; 2) Khóa cứng cú pháp NER chuẩn raw=dịch, cấm chú thích, cấm gom //; 3) Chuẩn hóa tên quốc tế và Romaji; 4) Hoàn thiện LuatNhan cho QT2025; 5) Đóng gói Skill story-dataset-engineer.
