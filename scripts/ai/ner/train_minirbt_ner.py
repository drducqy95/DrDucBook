#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Training Script for DrDucBook MiniRBT-h288 NER (9 Categories, 19 BIO Labels)
Huấn luyện mô hình bóc tách thực thể chuyên biệt của DrDucBook.
"""

import os
import sys
import json
import yaml
import torch
import torch.nn as nn
from torch.utils.data import Dataset, DataLoader
from transformers import (
    BertConfig,
    BertForTokenClassification,
    get_linear_schedule_with_warmup
)
from seqeval.metrics import classification_report, f1_score

sys.path.append(os.path.abspath(os.path.join(os.path.dirname(__file__), '../../..')))
from scripts.ai.ner.convert_to_bio import DrDucBioConverter

sys.stdout.reconfigure(encoding='utf-8')

class NovelNerDataset(Dataset):
    def __init__(self, jsonl_path, converter, max_samples=None):
        self.samples = []
        with open(jsonl_path, 'r', encoding='utf-8') as f:
            for i, line in enumerate(f):
                if max_samples and i >= max_samples:
                    break
                item = json.loads(line)
                encoded = converter.convert_sample(item['text'], item['spans'])
                self.samples.append(encoded)

    def __len__(self):
        return len(self.samples)

    def __getitem__(self, idx):
        s = self.samples[idx]
        return {
            'input_ids': torch.tensor(s['input_ids'], dtype=torch.long),
            'attention_mask': torch.tensor(s['attention_mask'], dtype=torch.long),
            'labels': torch.tensor(s['label_ids'], dtype=torch.long)
        }

class FocalTokenLoss(nn.Module):
    def __init__(self, gamma=2.0, ignore_index=-100):
        super().__init__()
        self.gamma = gamma
        self.ignore_index = ignore_index
        self.ce = nn.CrossEntropyLoss(reduction='none', ignore_index=ignore_index)

    def forward(self, logits, targets):
        ce_loss = self.ce(logits.view(-1, logits.size(-1)), targets.view(-1))
        pt = torch.exp(-ce_loss)
        focal_loss = ((1.0 - pt) ** self.gamma) * ce_loss
        mask = targets.view(-1) != self.ignore_index
        return focal_loss[mask].mean()

def train_model(config_path="scripts/ai/ner/config/training_config.yaml"):
    with open(config_path, "r", encoding="utf-8") as f:
        cfg = yaml.safe_load(f)

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    print(f"Using device: {device}")

    # Khởi tạo Tokenizer / BioConverter
    converter = DrDucBioConverter(cfg["dataset"]["schema_path"], cfg["dataset"]["vocab_path"])
    
    max_train = cfg["training"].get("max_train_samples")
    max_val = cfg["training"].get("max_val_samples")
    print(f"Loading training data from {cfg['dataset']['train_path']} (limit: {max_train})...")
    train_ds = NovelNerDataset(cfg["dataset"]["train_path"], converter, max_samples=max_train)
    print(f"Loading validation data from {cfg['dataset']['val_path']} (limit: {max_val})...")
    val_ds = NovelNerDataset(cfg["dataset"]["val_path"], converter, max_samples=max_val)

    train_loader = DataLoader(train_ds, batch_size=cfg["training"]["batch_size"], shuffle=True)
    val_loader = DataLoader(val_ds, batch_size=cfg["training"]["batch_size"], shuffle=False)

    # Khởi tạo kiến trúc MiniRBT-h288
    print(f"Initializing {cfg['model']['base_model_name']} architecture with {cfg['model']['num_labels']} labels...")
    bert_config = BertConfig(
        vocab_size=cfg["model"]["vocab_size"],
        hidden_size=cfg["model"]["hidden_size"],
        num_hidden_layers=cfg["model"]["num_hidden_layers"],
        num_attention_heads=cfg["model"]["num_attention_heads"],
        intermediate_size=cfg["model"]["intermediate_size"],
        hidden_dropout_prob=cfg["model"]["dropout_prob"],
        attention_probs_dropout_prob=cfg["model"]["dropout_prob"],
        max_position_embeddings=512,
        num_labels=cfg["model"]["num_labels"],
        id2label=converter.id2label,
        label2id=converter.label2id,
        classifier_dropout=0.1
    )

    try:
        model = BertForTokenClassification.from_pretrained(
            cfg["model"]["base_model_name"],
            config=bert_config,
            ignore_mismatched_sizes=True
        )
        print("Successfully loaded pre-trained weights from HuggingFace.")
    except Exception as e:
        print(f"HuggingFace download fallback: Initializing model from scratch ({e})")
        model = BertForTokenClassification(bert_config)

    model.to(device)
    loss_fn = FocalTokenLoss(gamma=cfg["training"]["focal_loss_gamma"])

    # Optimizer & Scheduler
    optimizer = torch.optim.AdamW(
        model.parameters(),
        lr=float(cfg["training"]["learning_rate"]),
        weight_decay=float(cfg["training"]["weight_decay"])
    )
    
    total_steps = len(train_loader) * cfg["training"]["num_train_epochs"]
    warmup_steps = int(total_steps * cfg["training"]["warmup_ratio"])
    scheduler = get_linear_schedule_with_warmup(optimizer, warmup_steps, total_steps)

    os.makedirs(cfg["training"]["output_dir"], exist_ok=True)
    best_val_f1 = 0.0

    print("\n" + "=" * 60)
    print("STARTING TRAINING LOOP")
    print("=" * 60)

    for epoch in range(1, cfg["training"]["num_train_epochs"] + 1):
        model.train()
        total_train_loss = 0.0

        for step, batch in enumerate(train_loader):
            input_ids = batch["input_ids"].to(device)
            attention_mask = batch["attention_mask"].to(device)
            labels = batch["labels"].to(device)

            optimizer.zero_grad(set_to_none=True)
            outputs = model(input_ids=input_ids, attention_mask=attention_mask)
            logits = outputs.logits
            loss = loss_fn(logits, labels)
            loss.backward()
            torch.nn.utils.clip_grad_norm_(model.parameters(), 1.0)
            optimizer.step()
            scheduler.step()

            loss_val = loss.item()
            total_train_loss += loss_val
            if (step + 1) % 15 == 0 or (step + 1) == len(train_loader):
                print(f"Epoch {epoch}/{cfg['training']['num_train_epochs']} | Step {step+1}/{len(train_loader)} | Loss: {loss_val:.4f}", flush=True)
            del input_ids, attention_mask, labels, outputs, logits, loss

        avg_train_loss = total_train_loss / len(train_loader)

        # Validation
        model.eval()
        val_preds = []
        val_trues = []

        with torch.no_grad():
            for batch in val_loader:
                input_ids = batch["input_ids"].to(device)
                attention_mask = batch["attention_mask"].to(device)
                labels = batch["labels"].cpu().numpy()

                outputs = model(input_ids=input_ids, attention_mask=attention_mask)
                preds = torch.argmax(outputs.logits, dim=-1).cpu().numpy()

                for p_seq, l_seq, m_seq in zip(preds, labels, batch["attention_mask"].numpy()):
                    p_labels = []
                    t_labels = []
                    for p_id, l_id, m in zip(p_seq, l_seq, m_seq):
                        if l_id != -100 and m == 1:
                            p_labels.append(converter.id2label[p_id])
                            t_labels.append(converter.id2label[l_id])
                    if t_labels:
                        val_preds.append(p_labels)
                        val_trues.append(t_labels)
                del input_ids, attention_mask, outputs, preds

        import gc
        gc.collect()

        val_f1 = f1_score(val_trues, val_preds)
        print(f"\n---> Epoch {epoch} Results | Train Loss: {avg_train_loss:.4f} | Validation F1: {val_f1:.4f}", flush=True)

        if val_f1 > best_val_f1:
            best_val_f1 = val_f1
            save_path = cfg["training"]["output_dir"]
            model.save_pretrained(save_path)
            bert_config.save_pretrained(save_path)
            print(f"*** New best model saved to {save_path} (F1: {best_val_f1:.4f}) ***\n")

    print(f"\nTraining completed! Best Validation F1: {best_val_f1:.4f}")

if __name__ == "__main__":
    cfg_p = sys.argv[1] if len(sys.argv) > 1 else "scripts/ai/ner/config/training_config.yaml"
    train_model(cfg_p)
