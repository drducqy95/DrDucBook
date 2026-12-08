#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Comprehensive Audit Suite for Qwen Story SFT Dataset v3 (20,000 Samples).
Audits:
1. ChatML structure & completeness.
2. 4-Stage Quality Gate:
   - Hanzi purity (0% leaked Chinese in Vietnamese output)
   - QT machine artifacts (0% banned QT words)
   - Random English junk (0% repetition/garbage)
3. Dual-Category Taxonomy:
   - IP-Specific terms maintained original (Shikai, Bankai, Zanpakuto, Sharingan, Haki, etc.)
   - Generic tropes translated into natural Vietnamese (Thợ săn cấp S, Hầm ngục, Người thức tỉnh, etc.)
   - Sino-Vietnamese bug elimination (Tru Tiên Kiếm, Ngoan Nhân Đại Đế, Tử Tinh Ma Viên)
4. Glossary Fidelity: 100% of specified glossary targets MUST be present in assistant response.
5. Vocabulary Richness & Non-repetitive Entropy: zero duplicate template sentences.
"""

import os
import sys
import json
import re
from collections import Counter

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.abspath(os.path.join(SCRIPT_DIR, "..", "..", ".."))
DATA_DIR = os.path.join(PROJECT_ROOT, "data", "sft_v3")
TRAIN_FILE = os.path.join(DATA_DIR, "train_story_sft_v3_20k.jsonl")
VAL_FILE = os.path.join(DATA_DIR, "val_story_sft_v3_2k.jsonl")

# Banned QT artifacts
BANNED_QT_ARTIFACTS = [
    "ngã môn", "tha môn", "nhĩ môn", "hốt nhiên", "lập khắc",
    "khán kiến", "thập ma", "nhất cá", "tại giá", "tại na"
]

# Banned English junk
BANNED_ENGLISH_JUNK = [
    "left left", "better better", "a connection web", "a trang web",
    "future connect", "a web connection", "cannot help but"
]

# Known Sino-Vietnamese errors to catch
SINO_VIET_ERRORS = [
    ("Trú Tiên Kiếm", "Tru Tiên Kiếm"),
    ("Hận Nhân Đại Đế", "Ngoan Nhân Đại Đế"),
    ("Tử Tình Ma Viên", "Tử Tinh Ma Viên"),
    ("Trú Tiên", "Tru Tiên"),
]

# IP-Specific terms that MUST NOT be literal Vietnamese
BANNED_IP_VIETNAMESE = [
    ("thủy giải", "Shikai"),
    ("khởi giải", "Shikai"),
    ("vạn giải", "Bankai"),
    ("trảm phách đao", "Zanpakuto"),
    ("trảm hồn đao", "Zanpakuto"),
    ("tả luân nhãn", "Sharingan"),
    ("uế thổ chuyển sinh", "Edo Tensei"),
    ("đá vô cực", "Infinity Stones"),
    ("găng tay vô cực", "Infinity Gauntlet"),
    ("thần thuẫn cục", "S.H.I.E.L.D."),
]

# Generic terms that MUST NOT be left in English
BANNED_GENERIC_ENGLISH = [
    ("s-rank hunter", "Thợ săn cấp S"),
    ("dungeon break", "Hầm ngục bạo tẩu / Vỡ hầm ngục"),
    ("hunter association", "Hiệp hội Thợ săn"),
    ("shadow soldier", "Binh sĩ bóng tối"),
    ("nichirin blade", "Nhật Luân Đao"),
]


def audit_file(filepath: str, name: str) -> Dict[str, Any]:
    print(f"\n=======================================================")
    print(f"AUDITING: {name} ({filepath})")
    print(f"=======================================================")

    if not os.path.exists(filepath):
        print(f"ERROR: File not found: {filepath}")
        return {"status": "FAIL", "error": "File not found"}

    total_rows = 0
    chatml_valid = 0
    glossary_samples = 0
    glossary_fidelity_passes = 0
    glossary_fidelity_fails = 0
    
    hanzi_leaks = 0
    qt_leaks = 0
    junk_leaks = 0
    sino_viet_bugs = 0
    ip_translated_bugs = 0
    generic_english_bugs = 0

    all_tokens = []
    sentence_hashes = set()
    duplicate_sentences = 0

    with open(filepath, "r", encoding="utf-8") as f:
        for idx, line in enumerate(f):
            total_rows += 1
            try:
                data = json.loads(line)
            except Exception as e:
                print(f"Row {idx+1}: JSON parse error: {e}")
                continue

            messages = data.get("messages", [])
            if len(messages) != 3 or messages[0]["role"] != "system" or messages[1]["role"] != "user" or messages[2]["role"] != "assistant":
                print(f"Row {idx+1}: Invalid ChatML format!")
                continue
            chatml_valid += 1

            user_content = messages[1]["content"]
            asst_content = messages[2]["content"]

            # Check duplicate assistant outputs
            clean_asst = asst_content.strip()
            if clean_asst in sentence_hashes:
                duplicate_sentences += 1
            else:
                sentence_hashes.add(clean_asst)

            # Token collection for vocabulary richness
            words = re.findall(r'\w+', asst_content.lower())
            all_tokens.extend(words)

            # 1. Hanzi leak check in assistant content
            if re.search(r'[\u4e00-\u9fff]{2,}', asst_content):
                hanzi_leaks += 1
                if hanzi_leaks <= 3:
                    print(f"Row {idx+1}: Leaked Hanzi detected: {asst_content[:80]}")

            asst_lower = asst_content.lower()

            # 2. QT artifacts check
            for qt in BANNED_QT_ARTIFACTS:
                if qt in asst_lower:
                    qt_leaks += 1
                    if qt_leaks <= 3:
                        print(f"Row {idx+1}: Banned QT artifact '{qt}' found in: {asst_content[:80]}")

            # 3. English junk check
            for junk in BANNED_ENGLISH_JUNK:
                if junk in asst_lower:
                    junk_leaks += 1
                    if junk_leaks <= 3:
                        print(f"Row {idx+1}: English junk '{junk}' found in: {asst_content[:80]}")

            # 4. Sino-Vietnamese bugs check
            for bug, correction in SINO_VIET_ERRORS:
                if bug.lower() in asst_lower:
                    sino_viet_bugs += 1
                    print(f"Row {idx+1}: Sino-Viet bug '{bug}' found! (Expected: '{correction}')")

            # 5. IP-Specific translated check
            for vi_bug, orig in BANNED_IP_VIETNAMESE:
                if vi_bug in asst_lower:
                    ip_translated_bugs += 1
                    print(f"Row {idx+1}: IP-Specific term '{vi_bug}' translated! (Should be original '{orig}')")

            # 6. Generic left in English check
            for eng_bug, vi_req in BANNED_GENERIC_ENGLISH:
                if eng_bug in asst_lower:
                    generic_english_bugs += 1
                    print(f"Row {idx+1}: Generic trope '{eng_bug}' left in English! (Should be Vietnamese '{vi_req}')")

            # 7. Glossary Fidelity check
            if "Glossary:\n" in user_content or "### GLOSSARY:" in user_content:
                glossary_samples += 1
                if "Translate into Vietnamese" in user_content:
                    glossary_block = user_content.split("Translate into Vietnamese")[0]
                    pairs = re.findall(r'([^\n=>]+)=>\s*([^\n]+)', glossary_block)
                    glossary_terms = [p[1].strip() for p in pairs if "Glossary" not in p[0]]
                else:
                    glossary_block = user_content.split("### CHINESE:")[0]
                    pairs = re.findall(r'([^:\n]+):\s*([^\n]+)', glossary_block)
                    glossary_terms = [p[1].strip() for p in pairs if "###" not in p[0]]
                
                missing = []
                for term in glossary_terms:
                    if term.lower() not in asst_lower:
                        missing.append(term)

                if missing:
                    glossary_fidelity_fails += 1
                    if glossary_fidelity_fails <= 3:
                        print(f"Row {idx+1}: Missing glossary terms in translation: {missing}")
                else:
                    glossary_fidelity_passes += 1

    unique_tokens = len(set(all_tokens))
    vocab_richness = unique_tokens / len(all_tokens) if all_tokens else 0.0

    print(f"\n--- AUDIT SUMMARY FOR {name} ---")
    print(f"Total Rows:                   {total_rows:,}")
    print(f"Valid ChatML Format:          {chatml_valid:,} ({(chatml_valid/total_rows)*100:.2f}%)")
    print(f"Unique Sentences:             {len(sentence_hashes):,} (Duplicate: {duplicate_sentences})")
    print(f"Total Tokens Analyzed:        {len(all_tokens):,}")
    print(f"Unique Vocabulary Count:      {unique_tokens:,} (TTR: {vocab_richness:.4f})")
    print(f"Glossary Samples Tested:      {glossary_samples:,}")
    if glossary_samples > 0:
        print(f"Glossary Fidelity Rate:       {glossary_fidelity_passes}/{glossary_samples} ({(glossary_fidelity_passes/glossary_samples)*100:.2f}%)")
    print(f"Hanzi Leaks (>=2 chars):      {hanzi_leaks}")
    print(f"Banned QT Artifacts:          {qt_leaks}")
    print(f"Banned English Junk:          {junk_leaks}")
    print(f"Sino-Vietnamese Typos:        {sino_viet_bugs}")
    print(f"IP-Specific Translated Bugs:  {ip_translated_bugs}")
    print(f"Generic Left In English Bugs: {generic_english_bugs}")

    pass_all = (
        chatml_valid == total_rows and
        hanzi_leaks == 0 and
        qt_leaks == 0 and
        junk_leaks == 0 and
        sino_viet_bugs == 0 and
        ip_translated_bugs == 0 and
        generic_english_bugs == 0 and
        (glossary_fidelity_fails == 0) and
        (duplicate_sentences == 0)
    )

    if pass_all:
        print(f"\n>>> [RESULT] {name}: PASSED 100% QUALITY GATES! <<<")
    else:
        print(f"\n>>> [RESULT] {name}: FAILED - See errors above! <<<")

    return {
        "total_rows": total_rows,
        "chatml_valid": chatml_valid,
        "unique_vocab": unique_tokens,
        "passed": pass_all
    }


def main():
    res_train = audit_file(TRAIN_FILE, "TRAIN SET (20k)")
    res_val = audit_file(VAL_FILE, "VAL SET (2k)")

    if res_train.get("passed") and res_val.get("passed"):
        print("\n=======================================================")
        print("ALL DATASET V3 AUDITS PASSED WITH ZERO DEFECTS (100% ACCURACY)!")
        print("=======================================================")
        sys.exit(0)
    else:
        print("\n=======================================================")
        print("AUDIT FAILED! Please review issues above.")
        print("=======================================================")
        sys.exit(1)


if __name__ == "__main__":
    main()
