#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Verification Script for Pure 5-Language SFT v2 Dataset
"""
import sys
import json
from collections import Counter

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

def verify_dataset(filepath: str, min_samples: int = 2500):
    print(f"Verifying dataset: {filepath}")
    tasks = Counter()
    pairs = Counter()
    total = 0
    has_json = 0
    has_code = 0
    total_zh_chars = 0
    zh_count = 0
    total_en_words = 0
    en_count = 0

    with open(filepath, "r", encoding="utf-8") as f:
        for line in f:
            total += 1
            d = json.loads(line)
            t = d["metadata"].get("task", "unknown")
            p = d["metadata"].get("pair", "none")
            tasks[t] += 1
            pairs[p] += 1
            
            user_c = d["messages"][1]["content"]
            asst_c = d["messages"][2]["content"]
            
            if "```json" in asst_c or '"entities":' in asst_c:
                has_json += 1
            if "def " in asst_c or "import " in asst_c:
                has_code += 1
                
            if p == "zh_vi":
                total_zh_chars += len(user_c)
                zh_count += 1
            elif p == "en_vi":
                total_en_words += len(user_c.split())
                en_count += 1

    print(f"Total Samples: {total:,}")
    print("Task Distribution:")
    for k, v in tasks.items():
        print(f"  - {k}: {v:,} ({v/total*100:.1f}%)")
    print("Pair Distribution:")
    for k, v in pairs.items():
        print(f"  - {k}: {v:,} ({v/total*100:.1f}%)")
    print(f"Corrupted JSON count: {has_json}")
    print(f"Corrupted Code count: {has_code}")
    print(f"Average Zh-Vi Prompt length: {total_zh_chars / max(1, zh_count):.1f} chars")
    print(f"Average En-Vi Prompt length: {total_en_words / max(1, en_count):.1f} words")
    assert has_json == 0, "Found JSON corruption!"
    assert has_code == 0, "Found Code corruption!"
    assert total >= min_samples, f"Dataset size less than {min_samples}!"
    print("\n✅ DATASET VERIFICATION PASSED 100%!\n")

if __name__ == "__main__":
    verify_dataset("data/sft/train_story_sft_v2_50k.jsonl", min_samples=47500)
    verify_dataset("data/sft/val_story_sft_v2_50k.jsonl", min_samples=2500)
