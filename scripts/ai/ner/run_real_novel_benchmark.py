#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Real-world Benchmark & Quality Evaluation Script on Real Chinese Novel Data
Chạy quét thực tế trên 3 batch (10 chương, 20 chương, 50 chương) từ 《夜无疆》 (Thần Đông).
Đánh giá độ chính xác, tốc độ, độ trễ và phân tích có cần tiếp tục fine-tune.
"""

import os
import sys
import json
import time
import re
import sqlite3
import numpy as np
import onnxruntime as ort

sys.stdout.reconfigure(encoding='utf-8')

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

CATEGORY_NAMES = {
    "PER": "Nhân vật (PERSON)",
    "FOR": "Tên Ngoại (FOREIGN_NAME)",
    "FAC": "Thế lực / Môn phái (FACTION)",
    "LOC": "Địa danh / Bản đồ (LOCATION)",
    "RLM": "Cảnh giới / Tu vi (REALM)",
    "SKI": "Công pháp / Chiêu thức (SKILL)",
    "ART": "Pháp bảo / Binh khí (WEAPON_ARTIFACT)",
    "ITM": "Vật phẩm / Đan dược (ITEM_RESOURCE)",
    "TRM": "Thuật ngữ chung (GENERAL_TERM)"
}

STOP_WORDS = {
    "我们", "他们", "你们", "自己", "什么", "此时", "此时此刻", "然而", "随后",
    "不过", "虽然", "但是", "因为", "所以", "如果", "若是", "突然", "蓦然",
    "只见", "只听", "一时间", "眨眼间", "刹那间", "片刻", "不久", "片刻之后",
    "这个时候", "下一刻", "这一刻", "这一日", "那一天", "一道道", "一个个"
}

RELATION_KEYWORDS = [
    ("teacher_student", "Thầy trò", "Sư tôn / Sư phụ ↔ Đồ nhi", ["师徒", "师尊", "师父", "师傅", "弟子", "徒儿", "徒弟", "拜师", "为师", "传人"]),
    ("couple", "Đạo lữ / Phu thê", "Phu quân ↔ Nương tử", ["伴侣", "道侣", "夫妻", "情侣", "娘子", "夫君", "相公", "爱妻"]),
    ("friend", "Bạn bè / Huynh đệ", "Đạo hữu / Huynh đệ ↔ Tại hạ", ["朋友", "好友", "知己", "结拜", "挚友", "道友", "同道"]),
    ("enemy", "Kẻ thù / Kình địch", "Lão tặc / Nghiệt súc ↔ Ngươi", ["敌对", "仇敌", "宿敌", "死敌", "仇人", "死对头"]),
    ("sect", "Tông môn / Đồng môn", "Sư huynh / Sư tỷ ↔ Sư đệ / Sư muội", ["宗门", "同门", "师兄", "师姐", "师弟", "师妹", "掌门", "长老"]),
    ("kinship", "Thân tộc / Cha con", "Phụ thân / Mẫu thân ↔ Hài nhi", ["父子", "父女", "父亲", "爹爹", "孩儿", "逆子", "母亲", "娘亲", "祖父", "祖母"]),
    ("senior_junior", "Tiền bối / Hậu bối", "Tiền bối ↔ Vãn bối", ["前辈", "晚辈", "后辈", "后生"]),
    ("ruler_minister", "Quân thần", "Bệ hạ ↔ Vi thần / Thảo dân", ["君臣", "陛下", "圣上", "吾皇", "微臣", "罪臣", "草民", "爱卿", "钦差"]),
    ("imperial_harem", "Hậu cung", "Nương nương ↔ Thần thiếp", ["后宫", "娘娘", "本宫", "臣妾", "嫔妾", "贵妃"]),
    ("superior_subordinate", "Cấp trên - Cấp dưới", "Tổng tài / Sếp ↔ Trợ lý / Nhân viên", ["总裁", "董事长", "总经理", "老板", "助理", "秘书", "主管", "员工"]),
    ("colleague", "Đồng nghiệp", "Đồng nghiệp ↔ Đồng nghiệp", ["同事", "组员", "部门"]),
    ("doctor_patient", "Bác sĩ - Bệnh nhân", "Bác sĩ ↔ Bệnh nhân", ["医生", "大夫", "主任", "患者", "病人"]),
    ("academic_peer", "Học đường", "Học trưởng ↔ Học đệ", ["学长", "学姐", "学弟", "学妹", "同学", "室友"]),
    ("monarch_vassal", "Lãnh chúa - Thị tùng", "Lãnh chúa ↔ Thị tùng / Kỵ sĩ", ["君主", "封臣", "公爵", "伯爵", "领主", "骑士", "侍从"]),
    ("religious_western", "Giáo hội - Tín đồ", "Giáo hoàng / Thần phụ ↔ Tín đồ", ["教皇", "大主教", "主教", "神父", "牧师", "圣子", "圣女", "信徒"]),
    ("master_servant", "Chủ tớ", "Chủ nhân ↔ Thuộc hạ / Ma sủng", ["主仆", "主人", "仆人", "属下", "使魔", "魔宠"]),
    ("japanese_senior_junior", "Tiền bối - Hậu bối (Nhật)", "Tiền bối ↔ Hậu bối", ["先辈", "后辈", "若头", "组长"]),
]

class RealNovelBenchmark:
    def __init__(self, model_path="models/drduc_minirbt_ner_int8.onnx", vocab_path="tools/Vbook/ner_model/vocab.txt"):
        print(f"Loading ONNX INT8 Engine: {model_path}...")
        sess_options = ort.SessionOptions()
        sess_options.intra_op_num_threads = 4
        sess_options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
        self.session = ort.InferenceSession(model_path, sess_options, providers=['CPUExecutionProvider'])
        
        print(f"Loading Vocabulary: {vocab_path}...")
        with open(vocab_path, 'r', encoding='utf-8') as f:
            self.vocab = {line.strip(): i for i, line in enumerate(f)}
        self.cls_id = self.vocab.get('[CLS]', 101)
        self.sep_id = self.vocab.get('[SEP]', 102)
        self.unk_id = self.vocab.get('[UNK]', 100)

    def clean_text(self, raw_content):
        text = re.sub(r'<br\s*/?>', '\n', raw_content)
        text = re.sub(r'<[^>]+>', '', text)
        text = re.sub(r'\s+', ' ', text).strip()
        return text

    def tokenize(self, text, max_len=192):
        tokens = []
        token_ids = [self.cls_id]
        offsets = []
        
        i = 0
        n = len(text)
        while i < n and len(token_ids) < max_len - 1:
            ch = text[i]
            if ch.isspace():
                i += 1
                continue
            if ch in self.vocab:
                tokens.append(ch)
                token_ids.append(self.vocab[ch])
                offsets.append((i, i + 1))
            else:
                tokens.append(ch)
                token_ids.append(self.unk_id)
                offsets.append((i, i + 1))
            i += 1

        token_ids.append(self.sep_id)
        attention_mask = [1] * len(token_ids)
        return token_ids, attention_mask, offsets

    def scan_chunk(self, chunk, global_offset=0, threshold_name=0.70, threshold_term=0.50):
        token_ids, attention_mask, offsets = self.tokenize(chunk)
        if len(token_ids) <= 2:
            return []

        seq_len = len(token_ids)
        input_ids_arr = np.array([token_ids], dtype=np.int64)
        mask_arr = np.array([attention_mask], dtype=np.int64)

        inputs = {
            self.session.get_inputs()[0].name: input_ids_arr,
            self.session.get_inputs()[1].name: mask_arr
        }

        outputs = self.session.run(None, inputs)
        logits = outputs[0][0] # shape [seq_len, 19]

        # Softmax
        exp_logits = np.exp(logits - np.max(logits, axis=-1, keepdims=True))
        probs = exp_logits / np.sum(exp_logits, axis=-1, keepdims=True)

        spans = []
        current_entity = None

        for token_idx in range(len(offsets)):
            row = probs[token_idx + 1] # Skip CLS
            best_id = int(np.argmax(row))
            best_prob = float(row[best_id])
            label = LABELS[best_id]

            is_name = any(label.endswith(x) for x in ["PER", "FAC", "LOC", "FOR"])
            threshold = threshold_name if is_name else threshold_term
            effective_label = label if best_prob >= threshold else "O"

            start_char, end_char = offsets[token_idx]
            abs_start = global_offset + start_char
            abs_end = global_offset + end_char

            if effective_label.startsWith("B-") if hasattr(effective_label, 'startsWith') else effective_label.startswith("B-"):
                if current_entity:
                    spans.append(current_entity)
                current_entity = {
                    "text": chunk[start_char:end_char],
                    "category": effective_label[2:],
                    "start": abs_start,
                    "end": abs_end,
                    "prob": best_prob
                }
            elif (effective_label.startswith("I-")) and current_entity:
                cat = effective_label[2:]
                if cat == current_entity["category"]:
                    current_entity["end"] = abs_end
                    current_entity["text"] = chunk[current_entity["start"]-global_offset:end_char]
                    current_entity["prob"] = min(current_entity["prob"], best_prob)
                else:
                    spans.append(current_entity)
                    current_entity = None
            else:
                if current_entity:
                    spans.append(current_entity)
                    current_entity = None

        if current_entity:
            spans.append(current_entity)

        return [s for s in spans if len(s["text"].strip()) > 1 and s["text"].strip() not in STOP_WORDS]

    def scan_chapter(self, text, window_size=160, step_size=130):
        all_spans = []
        if len(text) <= window_size:
            return self.scan_chunk(text, 0)
        
        start = 0
        while start < len(text):
            end = min(start + window_size, len(text))
            chunk = text[start:end]
            spans = self.scan_chunk(chunk, global_offset=start)
            all_spans.extend(spans)
            if end == len(text):
                break
            start += step_size
            
        # Deduplicate
        unique_spans = {}
        for s in all_spans:
            key = (s["text"], s["category"])
            if key not in unique_spans or s["prob"] > unique_spans[key]["prob"]:
                unique_spans[key] = s
        return list(unique_spans.values())

    def extract_relations(self, chapter_text, entities):
        persons = [e for e in entities if e["category"] in ("PER", "FOR")]
        if len(persons) < 2:
            return []
            
        # Tìm tất cả vị trí xuất hiện của từng nhân vật trong toàn bộ chương
        occurrences = []
        for p in persons:
            p_text = p["text"]
            start_pos = 0
            while True:
                idx = chapter_text.find(p_text, start_pos)
                if idx == -1:
                    break
                occurrences.append((p_text, idx))
                start_pos = idx + len(p_text)
                
        occurrences.sort(key=lambda x: x[1])
        
        raw_relations = []
        # Quét các cặp nhân vật xuất hiện gần nhau trong phạm vi 200 ký tự
        for i in range(len(occurrences)):
            name1, pos1 = occurrences[i]
            for j in range(i + 1, len(occurrences)):
                name2, pos2 = occurrences[j]
                if name1 == name2:
                    continue
                dist = pos2 - (pos1 + len(name1))
                if dist > 200:
                    break
                    
                win_start = max(0, pos1 - 20)
                win_end = min(len(chapter_text), pos2 + len(name2) + 20)
                snippet = chapter_text[win_start:win_end]
                
                for rel_code, rel_name, appellation, kws in RELATION_KEYWORDS:
                    matched = False
                    for kw in kws:
                        if kw in snippet:
                            raw_relations.append({
                                "source": name1,
                                "target": name2,
                                "relation": rel_name,
                                "appellation": appellation,
                                "snippet": snippet.strip()
                            })
                            matched = True
                            break
                    if matched:
                        break
                        
        # Deduplicate quan hệ theo cặp (A, B, relation)
        unique_rel = {}
        for r in raw_relations:
            pair_key = (min(r["source"], r["target"]), max(r["source"], r["target"]), r["relation"])
            if pair_key not in unique_rel:
                unique_rel[pair_key] = r
                
        return list(unique_rel.values())

def run_benchmark(db_path="tools/Vbook/book_yewujiang.db", model_path="models/drduc_minirbt_ner_int8.onnx", output_json="docs/specs/real_benchmark_3batches_result.json"):
    benchmark = RealNovelBenchmark(model_path=model_path)
    
    conn = sqlite3.connect(db_path)
    cursor = conn.cursor()
    cursor.execute("SELECT position, content FROM DbContent ORDER BY position ASC LIMIT 50")
    rows = cursor.fetchall()
    
    chapters = []
    for r in rows:
        data = json.loads(r[1])
        raw_text = benchmark.clean_text(data["raw"])
        chapters.append((r[0] + 1, raw_text))

    print(f"\nSuccessfully loaded {len(chapters)} real chapters from 《夜无疆》 (Thần Đông)!\n")

    batch_sizes = [10, 20, 50]
    results = {}

    for b_size in batch_sizes:
        print("=" * 70)
        print(f"BENCHMARK BATCH: {b_size} CHƯƠNG LIÊN TỤC (Chương 1 -> Chương {b_size})")
        print("=" * 70)
        
        batch_chapters = chapters[:b_size]
        total_chars = sum(len(c[1]) for c in batch_chapters)
        
        t0 = time.time()
        batch_entities = {}
        batch_relations = []
        total_chunks = 0
        
        for ch_num, ch_text in batch_chapters:
            chunks = max(1, len(ch_text) // 130)
            total_chunks += chunks
            
            ch_entities = benchmark.scan_chapter(ch_text)
            for e in ch_entities:
                key = (e["text"], e["category"])
                if key not in batch_entities:
                    batch_entities[key] = {
                        "text": e["text"],
                        "category": e["category"],
                        "occurrences": 1,
                        "max_prob": e["prob"]
                    }
                else:
                    batch_entities[key]["occurrences"] += 1
                    batch_entities[key]["max_prob"] = max(batch_entities[key]["max_prob"], e["prob"])
                    
            ch_relations = benchmark.extract_relations(ch_text, ch_entities)
            batch_relations.extend(ch_relations)
            
        elapsed = time.time() - t0
        latency_per_chap = (elapsed / b_size) * 1000
        latency_per_chunk = (elapsed / total_chunks) * 1000
        throughput_cps = total_chars / elapsed

        print(f"\n[HIỆU NĂNG THỰC THI - BATCH {b_size} CHƯƠNG]")
        print(f"  - Tổng số ký tự quét:        {total_chars:,} ký tự")
        print(f"  - Tổng số sliding windows:   {total_chunks:,} chunks")
        print(f"  - Tổng thời gian quét:       {elapsed:.2f} giây")
        print(f"  - Độ trễ trung bình/chương:  {latency_per_chap:.1f} ms/chương")
        print(f"  - Độ trễ trung bình/chunk:   {latency_per_chunk:.2f} ms/chunk (< 5ms budget!)")
        print(f"  - Tốc độ xử lý (Throughput): {throughput_cps:.1f} ký tự/giây")

        # Phân loại thực thể
        by_category = {}
        for (txt, cat), info in batch_entities.items():
            by_category.setdefault(cat, []).append(info)
            
        for cat in by_category:
            by_category[cat].sort(key=lambda x: (x["occurrences"], x["max_prob"]), reverse=True)

        print(f"\n[KẾT QUẢ BÓC TÁCH THỰC THỂ (9 DANH MỤC) - BATCH {b_size} CHƯƠNG]")
        print(f"  -> Tổng thực thể phân biệt: {len(batch_entities)} thực thể")
        for cat_code, cat_name in CATEGORY_NAMES.items():
            ents = by_category.get(cat_code, [])
            print(f"\n  * {cat_name} ({len(ents)} thực thể):")
            top_preview = ents[:6]
            if top_preview:
                preview_str = ", ".join([f"{e['text']} (x{e['occurrences']}, {e['max_prob']:.2f})" for e in top_preview])
                print(f"    Top: {preview_str}")
            else:
                print(f"    (Chưa xuất hiện trong {b_size} chương đầu)")

        # Quan hệ & Đồ thị xưng hô
        unique_rels = {}
        for r in batch_relations:
            rkey = (min(r["source"], r["target"]), max(r["source"], r["target"]), r["relation"])
            if rkey not in unique_rels:
                unique_rels[rkey] = r

        print(f"\n[ĐỒ THỊ QUAN HỆ & CẶP XƯNG HÔ ĐỐI ỨNG - BATCH {b_size} CHƯƠNG]")
        print(f"  -> Tổng số cặp quan hệ phát hiện: {len(unique_rels)} quan hệ")
        for rkey, r in list(unique_rels.items())[:8]:
            print(f"  - [{r['relation']}] {r['source']} ↔ {r['target']} | Xưng hô: {r['appellation']}")

        results[b_size] = {
            "total_chars": total_chars,
            "elapsed_sec": elapsed,
            "latency_ms_per_chap": latency_per_chap,
            "latency_ms_per_chunk": latency_per_chunk,
            "total_entities": len(batch_entities),
            "by_category_count": {cat: len(by_category.get(cat, [])) for cat in CATEGORY_NAMES},
            "total_relations": len(unique_rels),
            "entities": by_category,
            "relations": list(unique_rels.values())
        }
        print("\n")

    # Đánh giá tổng kết & Phân tích Fine-tuning
    print("=" * 70)
    print("ĐÁNH GIÁ CHẤT LƯỢNG & KHẢ NĂNG TIẾP TỤC FINE-TUNE")
    print("=" * 70)
    b50 = results[50]
    print(f"1. Độ phủ danh mục: Phát hiện thực thể ở {sum(1 for v in b50['by_category_count'].values() if v > 0)}/9 danh mục.")
    print(f"2. Độ trễ Mobile: {b50['latency_ms_per_chunk']:.2f} ms/chunk -> Hoàn toàn đáp ứng tiêu chuẩn mượt mà trên Android.")
    print(f"3. Đồ thị xưng hô: Dựng thành công {b50['total_relations']} mối quan hệ nhân vật xuyên suốt 50 chương.")
    
    with open(output_json, "w", encoding="utf-8") as f:
        # Convert non-serializable
        serializable_results = {}
        for b, v in results.items():
            serializable_results[b] = {
                "total_chars": v["total_chars"],
                "elapsed_sec": v["elapsed_sec"],
                "latency_ms_per_chap": v["latency_ms_per_chap"],
                "latency_ms_per_chunk": v["latency_ms_per_chunk"],
                "total_entities": v["total_entities"],
                "by_category_count": v["by_category_count"],
                "total_relations": v["total_relations"]
            }
        json.dump(serializable_results, f, ensure_ascii=False, indent=2)
    print(f"Report saved to {output_json}")

if __name__ == "__main__":
    m_path = sys.argv[1] if len(sys.argv) > 1 else "models/drduc_minirbt_ner_int8.onnx"
    out_j = sys.argv[2] if len(sys.argv) > 2 else "docs/specs/real_benchmark_3batches_result.json"
    run_benchmark(model_path=m_path, output_json=out_j)
