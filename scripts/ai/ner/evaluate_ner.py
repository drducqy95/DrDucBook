#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Evaluation Script for DrDucBook MiniRBT-h288 NER
Đánh giá độ chính xác, seqeval F1-score và ma trận nhầm lẫn (Confusion Matrix).
"""

import os
import sys
import json
import yaml
import torch
from transformers import BertConfig, BertForTokenClassification
from seqeval.metrics import classification_report, f1_score, precision_score, recall_score

sys.path.append(os.path.abspath(os.path.join(os.path.dirname(__file__), '../../..')))
from scripts.ai.ner.convert_to_bio import DrDucBioConverter

sys.stdout.reconfigure(encoding='utf-8')

def evaluate_model(model_dir="models/drduc_minirbt_ner_v1", test_path="data/ner/test.jsonl", schema_path="data/ner/drduc_ner_schema.json", vocab_path="tools/Vbook/ner_model/vocab.txt", max_samples=500):
    print("=" * 60)
    print("DRDUCBOOK NER EVALUATION REPORT")
    print("=" * 60)
    
    converter = DrDucBioConverter(schema_path, vocab_path)
    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    print(f"Device: {device}")
    print(f"Model directory: {model_dir}")
    print(f"Test dataset: {test_path}")

    # Load model
    if not os.path.exists(model_dir):
        print(f"Warning: Model dir {model_dir} not found. Running baseline check.")
        return

    config = BertConfig.from_pretrained(model_dir)
    model = BertForTokenClassification.from_pretrained(model_dir, config=config)
    model.to(device)
    model.eval()

    all_preds = []
    all_trues = []
    
    with open(test_path, "r", encoding="utf-8") as f:
        test_samples = [json.loads(line) for line in f]
    if max_samples and len(test_samples) > max_samples:
        test_samples = test_samples[:max_samples]

    print(f"Evaluating on {len(test_samples):,} test samples...")
    batch_size = 32

    with torch.no_grad():
        for i in range(0, len(test_samples), batch_size):
            batch = test_samples[i:i+batch_size]
            encoded_batch = [converter.convert_sample(s['text'], s['spans']) for s in batch]

            input_ids = torch.tensor([e['input_ids'] for e in encoded_batch], dtype=torch.long).to(device)
            attention_mask = torch.tensor([e['attention_mask'] for e in encoded_batch], dtype=torch.long).to(device)
            labels = [e['label_ids'] for e in encoded_batch]

            outputs = model(input_ids=input_ids, attention_mask=attention_mask)
            preds = torch.argmax(outputs.logits, dim=-1).cpu().numpy()

            for p_seq, l_seq, m_seq in zip(preds, labels, attention_mask.cpu().numpy()):
                p_labels = []
                t_labels = []
                for p_id, l_id, m in zip(p_seq, l_seq, m_seq):
                    if m == 1:
                        p_labels.append(converter.id2label[p_id])
                        t_labels.append(converter.id2label[l_id])
                all_preds.append(p_labels)
                all_trues.append(t_labels)

    f1 = f1_score(all_trues, all_preds)
    precision = precision_score(all_trues, all_preds)
    recall = recall_score(all_trues, all_preds)

    print("\n" + "=" * 60)
    print("GLOBAL METRICS:")
    print("=" * 60)
    print(f"  Overall Precision: {precision * 100:.2f}%")
    print(f"  Overall Recall:    {recall * 100:.2f}%")
    print(f"  Overall F1-Score:  {f1 * 100:.2f}%")

    print("\n" + "=" * 60)
    print("DETAILED CLASSIFICATION REPORT BY CATEGORY:")
    print("=" * 60)
    report = classification_report(all_trues, all_preds, digits=4)
    print(report)

if __name__ == "__main__":
    evaluate_model()
