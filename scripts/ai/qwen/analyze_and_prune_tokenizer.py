#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Analysis and Pruning Tool for Qwen 2.5 Tokenizer & Vocabulary
Filters vocabulary strictly to 5 target languages:
- English (ASCII Latin, numbers, punctuation)
- Vietnamese (Latin-1 Supplement, Latin Extended-A, Latin Extended Additional)
- Chinese (CJK Unified Ideographs, Extension A, Chinese punctuation)
- Japanese (Hiragana, Katakana, Kanji, Japanese punctuation)
- Korean (Hangul Syllables, Jamo, Compatibility Jamo)
- Byte Fallback (all 256 individual byte tokens so NO crash on foreign characters)
- Special Tokens (<|im_start|>, <|im_end|>, <|endoftext|>, etc.)
- Uses BPE Transitive Ancestor Closure to prevent merge chain shattering
"""

import os
import sys
import json
import re
from typing import Set, Dict, List, Tuple

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

def get_byte_decoder() -> Dict[str, int]:
    """GPT-2 / Tiktoken byte-to-unicode reverse mapping."""
    bs = (
        list(range(ord("!"), ord("~") + 1))
        + list(range(ord("¡"), ord("¬") + 1))
        + list(range(ord("®"), ord("ÿ") + 1))
    )
    cs = bs[:]
    n = 0
    for b in range(2**8):
        if b not in bs:
            bs.append(b)
            cs.append(2**8 + n)
            n += 1
    return {chr(c): b for c, b in zip(cs, bs)}

BYTE_DECODER = get_byte_decoder()

def decode_token(tok_str: str) -> str:
    """Decodes a BPE vocabulary token into its actual UTF-8 text string."""
    if tok_str.startswith("<|") and tok_str.endswith("|>"):
        return tok_str
    try:
        raw_bytes = bytes([BYTE_DECODER[c] for c in tok_str if c in BYTE_DECODER])
        return raw_bytes.decode("utf-8", errors="replace")
    except Exception:
        return tok_str

def is_token_in_5_languages(tok_str: str) -> bool:
    """Checks whether a token belongs exclusively to En, Zh, Vi, Ja, Ko, or special/byte tokens."""
    # Special tokens
    if tok_str.startswith("<|") and tok_str.endswith("|>"):
        return True
    # Byte tokens e.g. <0x00>
    if re.match(r"^<0x[0-9A-Fa-f]{2}>$", tok_str):
        return True
    # Base single characters in byte alphabet (all 256 bytes) MUST be kept for BPE fallback
    if len(tok_str) == 1 and tok_str in BYTE_DECODER:
        return True

    text = decode_token(tok_str)
    
    for ch in text:
        cp = ord(ch)
        # 1. Basic Latin (English, digits, ASCII symbols, whitespace)
        if 0x0000 <= cp <= 0x007F:
            continue
        # 2. Vietnamese Latin (Latin-1 Supplement, Latin Extended A/B, Latin Extended Additional)
        if (0x00C0 <= cp <= 0x024F) or (0x1EA0 <= cp <= 0x1EFF):
            continue
        # 3. Chinese / Kanji (CJK Unified Ideographs, Extension A)
        if (0x4E00 <= cp <= 0x9FFF) or (0x3400 <= cp <= 0x4DBF):
            continue
        # 4. Japanese (Hiragana, Katakana, Punctuation)
        if (0x3040 <= cp <= 0x309F) or (0x30A0 <= cp <= 0x30FF) or (0x3000 <= cp <= 0x303F):
            continue
        # 5. Korean (Hangul Syllables, Jamo, Compatibility Jamo)
        if (0xAC00 <= cp <= 0xD7AF) or (0x1100 <= cp <= 0x11FF) or (0x3130 <= cp <= 0x318F):
            continue
        # Common general typography & fullwidth punctuation
        if (0x2000 <= cp <= 0x206F) or (0xFF00 <= cp <= 0xFFEF):
            continue
            
        # Any other script: Cyrillic, Arabic, Devanagari, Thai, etc.
        return False
        
    return True

def prune_tokenizer_with_ancestor_closure(
    source_tokenizer_json: str,
    output_tokenizer_json: str,
    output_mapping_json: str
) -> Tuple[int, int]:
    print("=" * 80)
    print("TIẾN HÀNH CẮT TỈA TOKEN VÀ VOCABULARY CỦA MODEL (5 NGÔN NGỮ - ANCESTOR CLOSURE)")
    print("=" * 80)
    print(f"Đọc tokenizer gốc từ: {source_tokenizer_json}")
    
    with open(source_tokenizer_json, "r", encoding="utf-8") as f:
        tok_data = json.load(f)
        
    original_vocab = tok_data["model"]["vocab"]
    original_merges = tok_data["model"].get("merges", [])
    added_tokens = tok_data.get("added_tokens", [])
    
    print(f"-> Vocabulary gốc: {len(original_vocab):,} tokens")
    print(f"-> Merge rules gốc: {len(original_merges):,} rules")
    print(f"-> Added/Special tokens: {len(added_tokens):,} tokens")
    
    # 1. Tập ban đầu: Tất cả token thuộc 5 ngôn ngữ
    initial_kept = set()
    for tok_str, old_id in original_vocab.items():
        if is_token_in_5_languages(tok_str):
            initial_kept.add(tok_str)
            
    print(f"-> Số token lọc ban đầu theo 5 ngôn ngữ: {len(initial_kept):,}")
    
    # 2. Xây dựng bản đồ merges để truy vết tổ tiên
    # merge: (p1, p2) -> merged_token
    merge_map: Dict[str, Tuple[str, str]] = {}
    for m in original_merges:
        if isinstance(m, list):
            p1, p2 = m[0], m[1]
        elif isinstance(m, str):
            parts = m.split(" ")
            p1, p2 = parts[0], parts[1]
        else:
            continue
        merge_map[p1 + p2] = (p1, p2)
        
    # 3. Đóng bao tổ tiên (Transitive Ancestor Closure)
    # Bất kỳ token nào được giữ lại thì toàn bộ node cha mẹ trong cây BPE Merges cũng phải được giữ lại
    stack = list(initial_kept)
    closed_kept = set(initial_kept)
    ancestors_added = 0
    
    while stack:
        tok = stack.pop()
        if tok in merge_map:
            p1, p2 = merge_map[tok]
            for p in (p1, p2):
                if p not in closed_kept:
                    closed_kept.add(p)
                    stack.append(p)
                    ancestors_added += 1
                    
    print(f"-> Đã truy vết và bảo tồn {ancestors_added:,} node tổ tiên BPE (tiền tố UTF-8 trung gian)")
    print(f"-> Tổng base tokens sạch được giữ lại: {len(closed_kept):,}")
    
    # 4. Sắp xếp lại vocab theo thứ tự ID gốc để giữ tính ổn định
    sorted_kept = sorted(closed_kept, key=lambda t: original_vocab[t])
    new_base_vocab = {}
    old_to_new_id = {}
    new_to_old_id = {}
    
    for new_id, tok_str in enumerate(sorted_kept):
        new_base_vocab[tok_str] = new_id
        old_id = original_vocab[tok_str]
        old_to_new_id[old_id] = new_id
        new_to_old_id[new_id] = old_id
        
    base_vocab_size = len(new_base_vocab)
    
    # 5. Xử lý Added / Special tokens (nối tiếp ngay sau base vocab)
    new_added_tokens = []
    for idx, at in enumerate(added_tokens):
        at_copy = dict(at)
        new_id = base_vocab_size + idx
        at_copy["id"] = new_id
        new_added_tokens.append(at_copy)
        
        old_to_new_id[at["id"]] = new_id
        new_to_old_id[new_id] = at["id"]
        
    total_pruned_vocab_size = base_vocab_size + len(new_added_tokens)
    
    # 6. Lọc Merge rules: Giữ lại merge nếu cả p1, p2 và merged đều nằm trong new_base_vocab
    new_merges = []
    for m in original_merges:
        if isinstance(m, list):
            p1, p2 = m[0], m[1]
        elif isinstance(m, str):
            parts = m.split(" ")
            p1, p2 = parts[0], parts[1]
        else:
            continue
            
        if p1 in new_base_vocab and p2 in new_base_vocab and (p1 + p2) in new_base_vocab:
            new_merges.append(m)
            
    pruned_count = len(original_vocab) - base_vocab_size
    print(f"\nKẾT QUẢ CẮT TỈA TỐI ƯU:")
    print(f"- Số Base Tokens giữ lại (5 ngôn ngữ + Byte Fallback + Ancestors): {base_vocab_size:,}")
    print(f"- Số Special Tokens giữ lại: {len(new_added_tokens):,}")
    print(f"- Tổng kích thước Vocabulary mới: {total_pruned_vocab_size:,} tokens")
    print(f"- Số token ngoại ngữ thừa đã loại bỏ: {pruned_count:,} ({pruned_count/len(original_vocab)*100:.1f}%)")
    print(f"- Số Merge rules còn lại: {len(new_merges):,} (giảm {len(original_merges) - len(new_merges):,})")
    
    # 7. Ghi tokenizer.json mới
    new_tok_data = dict(tok_data)
    new_tok_data["model"]["vocab"] = new_base_vocab
    new_tok_data["model"]["merges"] = new_merges
    new_tok_data["added_tokens"] = new_added_tokens
    
    os.makedirs(os.path.dirname(output_tokenizer_json), exist_ok=True)
    with open(output_tokenizer_json, "w", encoding="utf-8") as f:
        json.dump(new_tok_data, f, ensure_ascii=False, indent=2)
        
    # 8. Ghi file ánh xạ ID để cắt tỉa trọng số Embedding & LM Head của Model
    mapping_data = {
        "original_vocab_size": len(original_vocab) + len(added_tokens),
        "pruned_vocab_size": total_pruned_vocab_size,
        "base_vocab_size": base_vocab_size,
        "added_tokens_count": len(new_added_tokens),
        "kept_old_ids": [new_to_old_id[i] for i in range(total_pruned_vocab_size)],
        "target_languages": ["en", "zh", "vi", "ja", "ko"],
        "byte_fallback_preserved": True,
        "ancestor_closure": True
    }
    with open(output_mapping_json, "w", encoding="utf-8") as f:
        json.dump(mapping_data, f, ensure_ascii=False, indent=2)
        
    print(f"\n[OK] Đã xuất Tokenizer mới -> {output_tokenizer_json}")
    print(f"[OK] Đã xuất Bảng ánh xạ Embedding -> {output_mapping_json}")
    print("=" * 80)
    
    return len(original_vocab), total_pruned_vocab_size

if __name__ == "__main__":
    src_json = r"data\models\qwen25_story_mnn\tokenizer.json"
    if not os.path.exists(src_json):
        src_json = r"data\models\qwen25_05b_story_lora\tokenizer.json"
        
    out_dir = r"data\models\pruned_5lang_tokenizer"
    out_json = os.path.join(out_dir, "tokenizer.json")
    out_map = os.path.join(out_dir, "token_prune_mapping.json")
    
    prune_tokenizer_with_ancestor_closure(src_json, out_json, out_map)
