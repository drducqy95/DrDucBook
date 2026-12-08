#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
BIO Sequence Converter & Validator for DrDucBook NER
Chuyển đổi Character Spans sang BIO Token Labels tương thích với BERT/MiniRBT.
"""

import json
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')

class DrDucBioConverter:
    def __init__(self, schema_path, vocab_path):
        with open(schema_path, 'r', encoding='utf-8') as f:
            self.schema = json.load(f)
            
        with open(vocab_path, 'r', encoding='utf-8') as f:
            self.vocab = {line.strip(): i for i, line in enumerate(f)}
            
        self.label_list = self.schema['ner_labels']
        self.label2id = {l: i for i, l in enumerate(self.label_list)}
        self.id2label = {i: l for i, l in enumerate(self.label_list)}
        self.max_len = self.schema.get('max_seq_len', 192)
        
        self.cls_id = self.vocab.get('[CLS]', 101)
        self.sep_id = self.vocab.get('[SEP]', 102)
        self.pad_id = self.vocab.get('[PAD]', 0)
        self.unk_id = self.vocab.get('[UNK]', 100)

    def tokenize_with_offsets(self, text):
        """
        Tokenize tiếng Trung và Latinh, lưu lại vị trí offset ký tự (start, end).
        """
        tokens = []
        token_ids = []
        offsets = []
        
        i = 0
        n = len(text)
        while i < n:
            ch = text[i]
            if ch.isspace():
                i += 1
                continue
                
            # Kiểm tra ký tự đơn (chữ Hán, dấu câu)
            if ch in self.vocab:
                tokens.append(ch)
                token_ids.append(self.vocab[ch])
                offsets.append((i, i + 1))
                i += 1
            elif ('\u4e00' <= ch <= '\u9fff') or ('\u3400' <= ch <= '\u4dbf'):
                # Chữ Hán hiếm không có trong vocab -> [UNK]
                tokens.append(ch)
                token_ids.append(self.unk_id)
                offsets.append((i, i + 1))
                i += 1
            else:
                # Ký tự Latinh hoặc số
                j = i
                while j < n and not text[j].isspace() and not ('\u4e00' <= text[j] <= '\u9fff'):
                    j += 1
                word = text[i:j].lower()
                # Thử tra nguyên từ
                if word in self.vocab:
                    tokens.append(word)
                    token_ids.append(self.vocab[word])
                    offsets.append((i, j))
                else:
                    # Tách subword đơn giản
                    sub = word
                    sub_start = i
                    while sub:
                        matched = False
                        for l in range(len(sub), 0, -1):
                            candidate = sub[:l]
                            if (sub_start > i and '##' + candidate in self.vocab):
                                tokens.append('##' + candidate)
                                token_ids.append(self.vocab['##' + candidate])
                                offsets.append((sub_start, sub_start + l))
                                sub_start += l
                                sub = sub[l:]
                                matched = True
                                break
                            elif (sub_start == i and candidate in self.vocab):
                                tokens.append(candidate)
                                token_ids.append(self.vocab[candidate])
                                offsets.append((sub_start, sub_start + l))
                                sub_start += l
                                sub = sub[l:]
                                matched = True
                                break
                        if not matched:
                            tokens.append(sub[0])
                            token_ids.append(self.unk_id)
                            offsets.append((sub_start, sub_start + 1))
                            sub_start += 1
                            sub = sub[1:]
                i = j
                
        return tokens, token_ids, offsets

    def convert_sample(self, text, spans):
        """
        Chuyển đổi 1 mẫu gồm (text, spans) thành input_ids, attention_mask, label_ids.
        spans: list of dict {'start': int, 'end': int, 'label': str}
        label: e.g. 'PER', 'FAC', 'LOC', 'RLM', 'SKI', 'ART', 'ITM', 'FOR', 'TRM'
        """
        raw_tokens, raw_ids, offsets = self.tokenize_with_offsets(text)
        
        # Cắt ngắn nếu vượt quá max_len - 2 (dành chỗ cho CLS và SEP)
        max_tokens = self.max_len - 2
        if len(raw_tokens) > max_tokens:
            raw_tokens = raw_tokens[:max_tokens]
            raw_ids = raw_ids[:max_tokens]
            offsets = offsets[:max_tokens]
            
        token_labels = ['O'] * len(raw_tokens)
        
        # Gán nhãn BIO
        for span in spans:
            s_start = span['start']
            s_end = span['end']
            prefix = span['label'].upper()
            if not prefix.startswith(('B-', 'I-')):
                b_label = f"B-{prefix}"
                i_label = f"I-{prefix}"
            else:
                b_label = prefix
                i_label = 'I-' + prefix[2:]
                
            first = True
            for t_idx, (t_start, t_end) in enumerate(offsets):
                # Kiểm tra giao giữa token offset và span
                if max(s_start, t_start) < min(s_end, t_end):
                    if first:
                        token_labels[t_idx] = b_label if b_label in self.label2id else 'O'
                        first = False
                    else:
                        token_labels[t_idx] = i_label if i_label in self.label2id else 'O'
                        
        # Đóng gói với [CLS] và [SEP] (gán -100 để bỏ qua trong hàm mất mát)
        input_ids = [self.cls_id] + raw_ids + [self.sep_id]
        attention_mask = [1] * len(input_ids)
        label_ids = [-100] + [self.label2id.get(l, self.label2id['O']) for l in token_labels] + [-100]
        seq_len = len(input_ids)
        
        # Padding
        padding_len = self.max_len - seq_len
        if padding_len > 0:
            input_ids += [self.pad_id] * padding_len
            attention_mask += [0] * padding_len
            label_ids += [-100] * padding_len
            
        return {
            'input_ids': input_ids,
            'attention_mask': attention_mask,
            'label_ids': label_ids,
            'seq_len': seq_len,
            'tokens': ['[CLS]'] + raw_tokens + ['[SEP]']
        }

    def validate_bio_sequence(self, labels):
        """Kiểm tra không có nhãn I mồ côi mà không có B đi trước"""
        prev_label = 'O'
        for l in labels:
            if l.startswith('I-'):
                ent_type = l[2:]
                if prev_label not in [f'B-{ent_type}', f'I-{ent_type}']:
                    return False
            prev_label = l
        return True


if __name__ == "__main__":
    schema_path = r"data\ner\drduc_ner_schema.json"
    vocab_path = r"tools\Vbook\ner_model\vocab.txt"
    converter = DrDucBioConverter(schema_path, vocab_path)
    
    sample_text = "萧炎修炼了佛怒火莲，手握玄重尺，拜药老为师，前往云岚宗。"
    sample_spans = [
        {"start": 0, "end": 2, "label": "PER", "text": "萧炎"},
        {"start": 6, "end": 10, "label": "SKI", "text": "佛怒火莲"},
        {"start": 13, "end": 16, "label": "ART", "text": "玄重尺"},
        {"start": 18, "end": 20, "label": "PER", "text": "药老"},
        {"start": 25, "end": 28, "label": "FAC", "text": "云岚宗"},
    ]
    
    res = converter.convert_sample(sample_text, sample_spans)
    print("Tokens:", res['tokens'])
    label_names = [converter.id2label.get(i, '[IGNORE]') for i in res['label_ids'][:res['seq_len']]]
    print("Labels:", label_names)
    real_labels = [l for l in label_names if l != '[IGNORE]']
    assert converter.validate_bio_sequence(real_labels)
    print("BIO Sequence is 100% VALID!")
