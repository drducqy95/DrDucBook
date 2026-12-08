#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Real-World Novel Evaluation Suite for Fine-Tuned Qwen 2.5 0.5B Story MNN:
Translates and evaluates first 10 chapters across all 9 books in `tools/Test model`.
Measures:
1. Quality (1:1 Layout preservation, Entity/Glossary adherence, Genre style)
2. RAM consumption (Peak Process RSS MB)
3. Response time & Throughput (Inference Latency, TPS)
"""

import os
import sys
import json
import time
import re
from typing import List, Dict, Tuple, Any

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

import psutil
import MNN.llm as llm

# ==============================================================================
# 1. NOVEL CONFIGURATIONS & GLOSSARY REGISTRY
# ==============================================================================

NOVEL_REGISTRY = {
    "Chủ Thần Đại Đạo_Cổ Nguyệt Cư Sĩ.txt": {
        "title": "Chủ Thần Đại Đạo",
        "author": "Cổ Nguyệt Cư Sĩ",
        "genre": "Vô hạn lưu / Đạo giáo kỳ ngộ",
        "style": "Vô hạn lưu / Huyền huyễn tiên hiệp",
        "protagonist": ("赵奇", "Triệu Kỳ"),
        "base_glossary": [
            ("赵奇", "Triệu Kỳ"),
            ("主神空间", "Chủ Thần không gian"),
            ("小千世界", "Tiểu Thiên thế giới"),
            ("量子智能副脑", "Lượng tử trí năng phó não"),
            ("无限世界", "Vô Hạn thế giới")
        ],
        "expected_pronouns": ["hắn"]
    },
    "Gen Đại Thời Đại_Trư Tam Bất.txt": {
        "title": "Gen Đại Thời Đại",
        "author": "Trư Tam Bất",
        "genre": "Khoa huyễn / Đô thị dị năng",
        "style": "Khoa huyễn / Đô thị dị năng",
        "protagonist": ("许退", "Hứa Thoái"),
        "base_glossary": [
            ("许退", "Hứa Thoái"),
            ("于泽平", "Vu Trạch Bình"),
            ("程默", "Trình Mặc"),
            ("华亚大区", "Hoa Á đại khu"),
            ("基因委员会", "Ủy ban Gen"),
            ("蓝星联盟", "Lam Tinh Liên Minh"),
            ("基因统考", "Tổng khảo Gen")
        ],
        "expected_pronouns": ["hắn", "cậu"]
    },
    "Hành Trình Vu Sư_Nhất Hành Bạch Lộ Thượng Thanh Thiên.txt": {
        "title": "Hành Trình Vu Sư",
        "author": "Nhất Hành Bạch Lộ Thượng Thanh Thiên",
        "genre": "Tây phương huyễn tưởng / Vu sư ma pháp",
        "style": "Tây phương huyễn tưởng / Vu sư ma pháp",
        "protagonist": ("格林", "Grimm"),
        "base_glossary": [
            ("格林", "Grimm"),
            ("汉姆", "Ham"),
            ("老汉姆", "lão Ham"),
            ("巫师世界", "thế giới Vu Sư"),
            ("子爵府", "Tử Tước Phủ"),
            ("猎魔巫师", "Thợ Săn Ma Vu Sư")
        ],
        "expected_pronouns": ["hắn", "gã"]
    },
    "Ta Tế Bào Ngục Giam_Xuyên Hoàng Y Đích A Phì.txt": {
        "title": "Ta Tế Bào Ngục Giam",
        "author": "Xuyên Hoàng Y Đích A Phì",
        "genre": "Kỳ huyễn Cthulhu / Hắc ám huyền nghi",
        "style": "Kỳ huyễn Cthulhu / Hắc ám huyền nghi",
        "protagonist": ("韩东", "Hàn Đông"),
        "base_glossary": [
            ("韩东", "Hàn Đông"),
            ("细胞监狱", "Tế bào ngục giam"),
            ("命运空间", "không gian Vận Mệnh"),
            ("神秘监狱", "ngục giam thần bí")
        ],
        "expected_pronouns": ["hắn"]
    },
    "Theo Tử Thần Bắt Đầu Đánh Xuyên Qua Tổng Mạn Vô Hạn_Khởi Phi Đích Đại Tượng.txt": {
        "title": "Theo Tử Thần Bắt Đầu Đánh Xuyên Qua Tổng Mạn Vô Hạn",
        "author": "Khởi Phi Đích Đại Tượng",
        "genre": "Đồng nhân Anime / Bleach / Vô hạn lưu",
        "style": "Đồng nhân Manga/Anime / Vô hạn lưu",
        "protagonist": ("牧野", "Mục Dã"),
        "base_glossary": [
            ("牧野", "Mục Dã"),
            ("终焉空间", "Chung Yên không gian"),
            ("卯之花", "Unohana"),
            ("卯之花烈", "Unohana Retsu"),
            ("蓝染", "Aizen"),
            ("蓝染惣右介", "Aizen Sousuke"),
            ("死神", "Tử Thần"),
            ("瀞灵廷", "Tĩnh Linh Đình"),
            ("斩魄刀", "Zanpakuto"),
            ("始解", "Shikai"),
            ("卍解", "Bankai")
        ],
        "expected_pronouns": ["hắn"]
    },
    "Thái Nhất Đạo Quả_Hàm Vũ.txt": {
        "title": "Thái Nhất Đạo Quả",
        "author": "Hàm Vũ",
        "genre": "Tiên hiệp / Đạo môn cổ phong",
        "style": "Tiên hiệp / Huyền huyễn cổ phong",
        "protagonist": ("姜离", "Khương Ly"),
        "base_glossary": [
            ("姜离", "Khương Ly"),
            ("道果", "Đạo Quả"),
            ("因果集", "Nhân Quả Tập"),
            ("鼎湖派", "Đỉnh Hồ Phái"),
            ("半步无敌神功", "bán bộ vô địch thần công"),
            ("宗人府", "Tông Nhân Phủ")
        ],
        "expected_pronouns": ["hắn", "tại hạ"]
    },
    "Vạn Yêu Chi Tổ_Cô Độc Phiêu Lưu.txt": {
        "title": "Vạn Yêu Chi Tổ",
        "author": "Cô Độc Phiêu Lưu",
        "genre": "Tiên hiệp / Yêu tu Hồng Hoang",
        "style": "Tiên hiệp cổ phong / Yêu tu Hồng Hoang",
        "protagonist": ("白虎", "Bạch Hổ"),
        "base_glossary": [
            ("白虎", "Bạch Hổ"),
            ("兽中王者", "vua của loài thú"),
            ("虎啸", "tiếng hổ gầm"),
            ("日月精华", "tinh hoa nhật nguyệt"),
            ("妖族", "Yêu tộc")
        ],
        "expected_pronouns": ["hắn", "nó"]
    },
    "Địa Ngục Rạp Chiếu Phim_Hắc Sắc Hỏa Chủng.txt": {
        "title": "Địa Ngục Rạp Chiếu Phim",
        "author": "Hắc Sắc Hỏa Chủng",
        "genre": "Linh dị / Kinh dị / Vô hạn lưu",
        "style": "Linh dị kinh dị / Huyền nghi vô hạn",
        "protagonist": ("叶想", "Diệp Tưởng"),
        "base_glossary": [
            ("叶想", "Diệp Tưởng"),
            ("地狱电影院", "Rạp Chiếu Phim Địa Ngục"),
            ("赎死券", "phiếu chuộc chết"),
            ("真实恐怖电影", "phim kinh dị có thật")
        ],
        "expected_pronouns": ["hắn"]
    },
    "Địa Phủ Tái Nhập Nhân Gian_Liên Sơn Dịch Tử.txt": {
        "title": "Địa Phủ Tái Nhập Nhân Gian",
        "author": "Liên Sơn Dịch Tử",
        "genre": "Huyền bí đô thị / Thần thoại phục sinh",
        "style": "Thần thoại đô thị / Huyền bí kỳ ảo",
        "protagonist": ("封青岩", "Phong Thanh Nham"),
        "base_glossary": [
            ("封青岩", "Phong Thanh Nham"),
            ("大青山", "Đại Thanh Sơn"),
            ("青山村", "Thôn Thanh Sơn"),
            ("土地神", "Thổ Địa Thần"),
            ("户籍录", "Hộ Tịch Lục"),
            ("高山流水", "Cao Sơn Lưu Thủy")
        ],
        "expected_pronouns": ["hắn"]
    }
}

# ==============================================================================
# 2. CHAPTER PARSER & SLICER
# ==============================================================================

CHAP_REGEX = re.compile(r'^\s*(?:第[\d一二三四五六七八九十百千]+[章回节集卷]|Chương\s+\d+|[\d]+\.第[\d]+章)', re.IGNORECASE)

def parse_first_10_chapters(filepath: str) -> List[Dict[str, Any]]:
    """Trích xuất 10 chương đầu của tệp tiểu thuyết TXT."""
    with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
        content = f.read(1500000) # Đọc tối đa 1.5MB đầu
        
    lines = content.splitlines()
    chapters = []
    current_title = None
    current_paras = []
    
    for line in lines:
        s = line.strip()
        if not s:
            continue
        if CHAP_REGEX.match(s):
            if current_title is not None and current_paras:
                chapters.append({
                    "title": current_title,
                    "paragraphs": current_paras
                })
                if len(chapters) == 10:
                    break
            current_title = s
            current_paras = []
        else:
            if current_title is not None:
                current_paras.append(s)
                
    if current_title is not None and current_paras and len(chapters) < 10:
        chapters.append({
            "title": current_title,
            "paragraphs": current_paras
        })
        
    return chapters

def select_chapter_eval_slices(paragraphs: List[str], max_slices: int = 1) -> List[List[str]]:
    """
    Chọn lát cắt đoạn văn tiêu biểu trong chương:
    - Lấy 3 đến 4 đoạn văn có độ dài câu hợp lý, chứa hội thoại hoặc bối cảnh nhân vật.
    """
    if len(paragraphs) <= 4:
        return [paragraphs]
    
    slices = []
    # Lát cắt 1: Mở đầu chương (3 đoạn đầu)
    slices.append(paragraphs[:3])
    
    if max_slices > 1 and len(paragraphs) >= 8:
        # Lát cắt 2: Đoạn giữa chương chứa hành động / hội thoại
        mid_idx = len(paragraphs) // 2
        slices.append(paragraphs[mid_idx:mid_idx+3])
        
    return slices

# ==============================================================================
# 3. PROMPT BUILDER (100% LOCAL AI TRANSLATION PROMPT SPEC)
# ==============================================================================

def build_translation_prompt(paragraphs: List[str], glossary: List[Tuple[str, str]], style: str) -> str:
    glossary_lines = []
    text_content = "\n".join(paragraphs)
    # Lọc glossary có trong văn bản
    for src, tgt in glossary:
        if src in text_content:
            glossary_lines.append(f"{src} => {tgt}")
            
    glossary_block = "\n".join(glossary_lines) if glossary_lines else ""
    glossary_section = f"Glossary:\n{glossary_block}\n\n" if glossary_block else ""
    
    p_count = len(paragraphs)
    
    user_prompt = (
        f"{glossary_section}"
        f"Translate into Vietnamese (翻译为流畅越南语，人名使用标准汉越音，禁止拼音). {p_count} paragraphs. Only output translation:\n\n"
        f"{text_content}"
    )
    
    full_prompt = (
        "<|im_start|>system\n"
        "Expert literary translator into Vietnamese.\n"
        "Rules:\n"
        "1. Names: All Chinese person/place names MUST be transliterated into standard Sino-Vietnamese (Hán-Việt, e.g. 崔桂英→Thôi Quế Anh, 李伟汉→Lý Vĩ Hán). NEVER use English Pinyin (Cui Guiying/Li Weihan).\n"
        "2. Pronouns: Use natural Vietnamese pronouns suited to context (hắn/gã/nàng/cô ấy/ta/ngươi).\n"
        "3. Layout: Keep EXACT paragraph count. Output ONLY translation text without notes.\n"
        f"Style: {style}\n"
        "<|im_end|>\n"
        "<|im_start|>user\n"
        f"{user_prompt}\n"
        "<|im_end|>\n"
        "<|im_start|>assistant\n"
    )
    return full_prompt

# ==============================================================================
# 4. MAIN EVALUATION RUNNER
# ==============================================================================

def main():
    print("=" * 80)
    print("QWEN 2.5 0.5B STORY MNN (P188) REAL-WORLD NOVEL EVALUATION")
    print("Evaluating first 10 chapters across 9 books in tools/Test model")
    print("=" * 80)
    
    test_dir = r"tools\Test model"
    out_dir = r"tools\Test model\translated_output"
    os.makedirs(out_dir, exist_ok=True)
    
    proc = psutil.Process(os.getpid())
    base_ram_mb = proc.memory_info().rss / (1024 * 1024)
    print(f"[*] Process Baseline RAM: {base_ram_mb:.2f} MB")
    
    # 1. Load MNN model
    cfg_path = r"data\models\qwen25_story_mnn\mnn_config.json"
    print(f"[*] Initializing MNN LLM engine: {cfg_path}")
    t_load_start = time.time()
    model = llm.create(cfg_path)
    model.load()
    t_load_end = time.time()
    loaded_ram_mb = proc.memory_info().rss / (1024 * 1024)
    net_model_ram_mb = loaded_ram_mb - base_ram_mb
    print(f"[+] Model loaded in {t_load_end - t_load_start:.2f}s | RAM: {loaded_ram_mb:.2f} MB (+{net_model_ram_mb:.2f} MB)")
    
    overall_results = {
        "engine": "Qwen 2.5 0.5B Story MNN INT4 Block-64",
        "device": "AMD Ryzen 5 5500U (CPU Native ARM/AVX2 Kernel)",
        "model_ram_mb": round(net_model_ram_mb, 2),
        "total_books": len(NOVEL_REGISTRY),
        "evaluated_at": time.strftime("%Y-%m-%dT%H:%M:%S"),
        "books": {}
    }
    
    global_total_slices = 0
    global_layout_matches = 0
    global_total_entities = 0
    global_entity_hits = 0
    global_total_tokens = 0
    global_total_time = 0.0
    global_peak_ram_mb = loaded_ram_mb
    
    book_index = 0
    for fname, meta in NOVEL_REGISTRY.items():
        book_index += 1
        fpath = os.path.join(test_dir, fname)
        if not os.path.exists(fpath):
            print(f"[!] Warning: File {fname} not found, skipping...")
            continue
            
        print("\n" + "-" * 75)
        print(f"[{book_index}/{len(NOVEL_REGISTRY)}] NOVEL: {meta['title']} ({meta['genre']})")
        print(f"    File: {fname}")
        print("-" * 75)
        
        # Parse 10 chapters
        chaps = parse_first_10_chapters(fpath)
        print(f"    -> Extracted {len(chaps)} chapters.")
        
        book_out_dir = os.path.join(out_dir, meta["title"].replace(" ", "_"))
        os.makedirs(book_out_dir, exist_ok=True)
        
        book_eval = {
            "title": meta["title"],
            "genre": meta["genre"],
            "style": meta["style"],
            "chapters_evaluated": len(chaps),
            "chapters": [],
            "book_slices": 0,
            "book_layout_matches": 0,
            "book_entity_hits": 0,
            "book_entity_total": 0,
            "book_tokens": 0,
            "book_time_s": 0.0,
            "peak_ram_mb": loaded_ram_mb
        }
        
        for c_idx, chap in enumerate(chaps, 1):
            c_title = chap["title"]
            paras = chap["paragraphs"]
            # Chọn lát cắt đánh giá: Chương 1 lấy 2 lát cắt, các chương sau lấy 1 lát cắt đại diện
            slices = select_chapter_eval_slices(paras, max_slices=2 if c_idx == 1 else 1)
            
            chap_translations = []
            
            for s_idx, slice_paras in enumerate(slices, 1):
                prompt = build_translation_prompt(slice_paras, meta["base_glossary"], meta["style"])
                
                # Bắt buộc model.reset() trước mỗi lần gọi response để tránh tràn KV cache
                model.reset()
                t_slice_0 = time.time()
                try:
                    trans_output = model.response(prompt).strip()
                except Exception as e:
                    print(f"    [!] Warning on slice {s_idx}: {e}")
                    model.reset()
                    trans_output = "[Lỗi giải mã token UTF-8 trong MNN inference]"
                t_slice_elapsed = time.time() - t_slice_0
                
                curr_ram_mb = proc.memory_info().rss / (1024 * 1024)
                if curr_ram_mb > book_eval["peak_ram_mb"]:
                    book_eval["peak_ram_mb"] = curr_ram_mb
                if curr_ram_mb > global_peak_ram_mb:
                    global_peak_ram_mb = curr_ram_mb
                    
                # Phân tách đoạn văn
                out_paras = [p for p in re.split(r'[\t ]*(?:\r?\n[\t ]*)+', trans_output) if p.strip()]
                layout_match = (len(out_paras) == len(slice_paras))
                
                # Kiểm tra Entity Glossary
                slice_text_src = "\n".join(slice_paras)
                ent_hits = 0
                ent_total = 0
                for src, tgt in meta["base_glossary"]:
                    if src in slice_text_src:
                        ent_total += 1
                        if tgt.lower() in trans_output.lower():
                            ent_hits += 1
                            
                # Ước lượng tokens (1 từ tiếng Việt ~ 1.3 subword tokens)
                word_count = len(trans_output.split())
                est_tokens = int(word_count * 1.3)
                tps = est_tokens / t_slice_elapsed if t_slice_elapsed > 0 else 0
                
                # Cập nhật metrics
                book_eval["book_slices"] += 1
                if layout_match:
                    book_eval["book_layout_matches"] += 1
                book_eval["book_entity_hits"] += ent_hits
                book_eval["book_entity_total"] += ent_total
                book_eval["book_tokens"] += est_tokens
                book_eval["book_time_s"] += t_slice_elapsed
                
                global_total_slices += 1
                if layout_match:
                    global_layout_matches += 1
                global_total_entities += ent_total
                global_entity_hits += ent_hits
                global_total_tokens += est_tokens
                global_total_time += t_slice_elapsed
                
                chap_translations.append({
                    "slice_index": s_idx,
                    "input_paragraphs": len(slice_paras),
                    "output_paragraphs": len(out_paras),
                    "layout_perfect": layout_match,
                    "entity_compliance": f"{ent_hits}/{ent_total}" if ent_total > 0 else "N/A",
                    "latency_seconds": round(t_slice_elapsed, 2),
                    "tps": round(tps, 1),
                    "output_sample": out_paras[0][:90] + "..." if out_paras else ""
                })
                
                print(f"  [{c_idx:02d}/10] {c_title[:30]:<30} | S{s_idx} ({len(slice_paras)}p->{len(out_paras)}p) | "
                      f"Glossary: {ent_hits}/{ent_total} | Latency: {t_slice_elapsed:.2f}s ({tps:.1f} TPS)")
                
            # Lưu bản dịch chương vào tệp
            chap_out_path = os.path.join(book_out_dir, f"chap_{c_idx:02d}.txt")
            with open(chap_out_path, "w", encoding="utf-8") as cfp:
                cfp.write(f"=== {c_title} ===\n\n")
                cfp.write(trans_output + "\n")
                
            book_eval["chapters"].append({
                "chapter_index": c_idx,
                "title": c_title,
                "slices": chap_translations
            })
            
        # Thống kê cuốn sách
        b_slices = book_eval["book_slices"]
        b_layout_pct = (book_eval["book_layout_matches"] / b_slices * 100) if b_slices > 0 else 100
        b_ent_pct = (book_eval["book_entity_hits"] / book_eval["book_entity_total"] * 100) if book_eval["book_entity_total"] > 0 else 100
        b_avg_tps = book_eval["book_tokens"] / book_eval["book_time_s"] if book_eval["book_time_s"] > 0 else 0
        
        book_eval["layout_preservation_rate"] = round(b_layout_pct, 1)
        book_eval["glossary_adherence_rate"] = round(b_ent_pct, 1)
        book_eval["average_tps"] = round(b_avg_tps, 1)
        book_eval["total_time_seconds"] = round(book_eval["book_time_s"], 2)
        book_eval["peak_ram_mb"] = round(book_eval["peak_ram_mb"], 1)
        
        overall_results["books"][meta["title"]] = book_eval
        print(f"  ==> {meta['title']}: 1:1 Layout={b_layout_pct:.1f}% | Glossary={b_ent_pct:.1f}% | "
              f"TPS={b_avg_tps:.1f} | Peak RAM={book_eval['peak_ram_mb']}MB")
        
    # Thống kê toàn thể
    tot_layout_pct = (global_layout_matches / global_total_slices * 100) if global_total_slices > 0 else 100
    tot_ent_pct = (global_entity_hits / global_total_entities * 100) if global_total_entities > 0 else 100
    tot_avg_tps = global_total_tokens / global_total_time if global_total_time > 0 else 0
    
    overall_results["summary"] = {
        "total_slices_evaluated": global_total_slices,
        "overall_1_to_1_layout_rate": round(tot_layout_pct, 1),
        "overall_glossary_adherence_rate": round(tot_ent_pct, 1),
        "average_generation_tps": round(tot_avg_tps, 1),
        "total_inference_time_seconds": round(global_total_time, 2),
        "global_peak_ram_mb": round(global_peak_ram_mb, 1),
        "net_model_ram_mb": round(net_model_ram_mb, 1)
    }
    
    # Ghi kết quả JSON
    report_json_path = r"docs\reports\qwen25_story_mnn_real_novel_stress_test.json"
    os.makedirs(os.path.dirname(report_json_path), exist_ok=True)
    with open(report_json_path, "w", encoding="utf-8") as f:
        json.dump(overall_results, f, ensure_ascii=False, indent=2)
    print(f"\n[+] Detailed JSON report written to: {report_json_path}")
    
    print("\n" + "=" * 80)
    print("FINAL SUMMARY - 9 NOVELS x 10 CHAPTERS STRESS TEST RESULTS")
    print("=" * 80)
    print(f"Total Slices Evaluated:          {global_total_slices}")
    print(f"1:1 Paragraph Layout Match:     {tot_layout_pct:.1f}%")
    print(f"Glossary Entity Adherence:      {tot_ent_pct:.1f}%")
    print(f"Average Generation Throughput:  {tot_avg_tps:.1f} Tokens/s")
    print(f"Model Net RAM Usage:            {net_model_ram_mb:.1f} MB")
    print(f"Peak Process RAM Footprint:     {global_peak_ram_mb:.1f} MB")
    print(f"Total Elapsed Time:             {global_total_time:.1f}s")
    print("=" * 80)

if __name__ == "__main__":
    main()
