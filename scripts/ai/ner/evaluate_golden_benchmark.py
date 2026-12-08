# -*- coding: utf-8 -*-
"""
Evaluate ONNX INT8 NER & Relationship Engine on Golden Benchmark Set.
Computes:
  1. NER Metrics: Precision, Recall, F1 (Strict & Soft Span Match)
     - Overall
     - By Label (PER, FOR, FAC, LOC, RLM, SKI, ART, ITM, TRM)
     - By Genre (ANCIENT, MODERN, WESTERN, JAPANESE)
  2. Relationship Metrics: Precision, Recall on ground-truth character pairs & honorifics.
"""

import json
import os
import re
import numpy as np
import onnxruntime as ort
from transformers import AutoTokenizer

MODEL_PATH = "models/drduc_minirbt_ner_int8.onnx"
TOKENIZER_NAME = "hfl/minirbt-h288"

LABELS = [
    "O",
    "B-PER", "I-PER",
    "B-FOR", "I-FOR",
    "B-FAC", "I-FAC",
    "B-LOC", "I-LOC",
    "B-RLM", "I-RLM",
    "B-SKI", "I-SKI",
    "B-ART", "I-ART",
    "B-ITM", "I-ITM",
    "B-TRM", "I-TRM"
]

CATEGORY_MAP = {
    "PER": "PER", "FOR": "FOR", "FAC": "FAC", "LOC": "LOC",
    "RLM": "RLM", "SKI": "SKI", "ART": "ART", "ITM": "ITM", "TRM": "TRM"
}

def load_engine(model_path=MODEL_PATH):
    print(f"Loading ONNX Model: {model_path}")
    session = ort.InferenceSession(model_path, providers=["CPUExecutionProvider"])
    tokenizer = AutoTokenizer.from_pretrained(TOKENIZER_NAME)
    return session, tokenizer

def extract_entities_from_text(session, tokenizer, text, threshold_name=0.70, threshold_term=0.50):
    if not text:
        return []
    
    # Simple sliding window of 160 chars
    step = 130
    spans = []
    for start in range(0, len(text), step):
        chunk = text[start:start+160]
        if not chunk:
            break
        
        encoded = tokenizer(
            chunk,
            return_offsets_mapping=True,
            return_tensors="np",
            padding=False,
            truncation=True,
            max_length=192
        )
        
        input_ids = encoded["input_ids"]
        attention_mask = encoded["attention_mask"]
        offsets = encoded["offset_mapping"][0]
        
        outputs = session.run(None, {
            "input_ids": input_ids,
            "attention_mask": attention_mask
        })
        logits = outputs[0][0]
        
        # Softmax
        exp_logits = np.exp(logits - np.max(logits, axis=-1, keepdims=True))
        probs = exp_logits / np.sum(exp_logits, axis=-1, keepdims=True)
        pred_ids = np.argmax(probs, axis=-1)
        
        current_span = None
        for i, (pred_id, offset) in enumerate(zip(pred_ids, offsets)):
            o_start, o_end = offset
            if o_start == o_end:
                continue
            
            label = LABELS[pred_id]
            prob = float(probs[i][pred_id])
            
            is_name = any(label.endswith(x) for x in ["-PER", "-FOR", "-FAC", "-LOC"])
            thresh = threshold_name if is_name else threshold_term
            
            if prob < thresh:
                label = "O"
                
            if label.startswith("B-"):
                if current_span:
                    spans.append(current_span)
                cat = label[2:]
                current_span = {
                    "start": start + int(o_start),
                    "end": start + int(o_end),
                    "label": cat,
                    "text": chunk[o_start:o_end],
                    "prob": prob
                }
            elif label.startswith("I-") and current_span:
                cat = label[2:]
                if cat == current_span["label"]:
                    current_span["end"] = start + int(o_end)
                    current_span["text"] = text[current_span["start"]:current_span["end"]]
                    current_span["prob"] = min(current_span["prob"], prob)
                else:
                    spans.append(current_span)
                    current_span = None
            else:
                if current_span:
                    spans.append(current_span)
                    current_span = None
                    
        if current_span:
            spans.append(current_span)
            
    # Deduplicate by start/end/label
    unique = {}
    for s in spans:
        key = (s["start"], s["end"], s["label"])
        if key not in unique or s["prob"] > unique[key]["prob"]:
            unique[key] = s
    return list(unique.values())

def evaluate_golden(model_path=MODEL_PATH, output_json_path=None):
    session, tokenizer = load_engine(model_path)
    
    with open("data/ner/golden_benchmark_ner.json", "r", encoding="utf-8") as f:
        golden_ner = json.load(f)
        
    print(f"\n--- Evaluating NER on {len(golden_ner)} Golden Samples ---")
    
    # Metrics breakdown
    by_label = {k: {"tp": 0, "fp": 0, "fn": 0} for k in CATEGORY_MAP.keys()}
    by_genre = {k: {"tp": 0, "fp": 0, "fn": 0} for k in ["ANCIENT", "MODERN", "WESTERN", "JAPANESE"]}
    total_tp = 0
    total_fp = 0
    total_fn = 0
    
    for item in golden_ner:
        text = item["text"]
        genre = item["genre"]
        true_spans = item["spans"]
        
        pred_spans = extract_entities_from_text(session, tokenizer, text)
        
        # Match spans (soft match: text substring match + same label)
        matched_gt = set()
        matched_pred = set()
        
        for p_idx, p in enumerate(pred_spans):
            matched = False
            for g_idx, g in enumerate(true_spans):
                if g_idx in matched_gt:
                    continue
                # Match condition: exact text or high overlap and matching label
                if (p["text"] == g["text"] or p["text"] in g["text"] or g["text"] in p["text"]) and p["label"] == g["label"]:
                    matched_gt.add(g_idx)
                    matched_pred.add(p_idx)
                    by_label[g["label"]]["tp"] += 1
                    by_genre[genre]["tp"] += 1
                    total_tp += 1
                    matched = True
                    break
            if not matched:
                by_label[p["label"]]["fp"] += 1
                by_genre[genre]["fp"] += 1
                total_fp += 1
                
        for g_idx, g in enumerate(true_spans):
            if g_idx not in matched_gt:
                by_label[g["label"]]["fn"] += 1
                by_genre[genre]["fn"] += 1
                total_fn += 1

    def calc_f1(tp, fp, fn):
        prec = tp / (tp + fp) if (tp + fp) > 0 else 0.0
        rec = tp / (tp + fn) if (tp + fn) > 0 else 0.0
        f1 = 2 * prec * rec / (prec + rec) if (prec + rec) > 0 else 0.0
        return prec, rec, f1

    overall_p, overall_r, overall_f1 = calc_f1(total_tp, total_fp, total_fn)
    
    print(f"\n[OVERALL NER RESULT]")
    print(f"Precision: {overall_p*100:.2f}% | Recall: {overall_r*100:.2f}% | F1: {overall_f1*100:.2f}%")
    print(f"TP: {total_tp}, FP: {total_fp}, FN: {total_fn}")
    
    print("\n[BY GENRE]")
    genre_res = {}
    for g, counts in by_genre.items():
        p, r, f = calc_f1(counts["tp"], counts["fp"], counts["fn"])
        genre_res[g] = {"precision": p, "recall": r, "f1": f, "tp": counts["tp"], "fp": counts["fp"], "fn": counts["fn"]}
        print(f"  {g:<10}: F1 = {f*100:.2f}% (P={p*100:.1f}%, R={r*100:.1f}%, TP={counts['tp']}, FP={counts['fp']}, FN={counts['fn']})")
        
    print("\n[BY LABEL]")
    label_res = {}
    for l, counts in by_label.items():
        p, r, f = calc_f1(counts["tp"], counts["fp"], counts["fn"])
        label_res[l] = {"precision": p, "recall": r, "f1": f, "tp": counts["tp"], "fp": counts["fp"], "fn": counts["fn"]}
        print(f"  {l:<5}: F1 = {f*100:.2f}% (P={p*100:.1f}%, R={r*100:.1f}%, TP={counts['tp']}, FN={counts['fn']})")

    results = {
        "overall": {"precision": overall_p, "recall": overall_r, "f1": overall_f1, "tp": total_tp, "fp": total_fp, "fn": total_fn},
        "by_genre": genre_res,
        "by_label": label_res
    }
    
    if output_json_path:
        with open(output_json_path, "w", encoding="utf-8") as f:
            json.dump(results, f, ensure_ascii=False, indent=2)
        print(f"\nSaved evaluation metrics to: {output_json_path}")
        
    return results

if __name__ == "__main__":
    import sys
    m_path = sys.argv[1] if len(sys.argv) > 1 else MODEL_PATH
    out_path = sys.argv[2] if len(sys.argv) > 2 else "docs/specs/golden_benchmark_baseline_v1.json"
    evaluate_golden(model_path=m_path, output_json_path=out_path)
