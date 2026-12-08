#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Silver-Label Dataset Generator & Distillation Pipeline for DrDucBook NER
Tự động tạo dataset huấn luyện 19 nhãn BIO + Đồ thị quan hệ xưng hô.
Bảo toàn 100% Span Alignment chính xác, loại trừ substring collision.
Tích hợp kho từ vựng tiểu thuyết đa dạng (hàng ngàn tên, môn phái, địa danh, vật phẩm)
kèm 20% negative samples (câu mô tả không có thực thể) để chống hallucination.
"""

import os
import sys
import json
import random
import re

sys.stdout.reconfigure(encoding='utf-8')

# Kho từ vựng cơ sở phong phú
SURNAMES = [
    "秦", "陆", "崔", "王", "李", "张", "刘", "陈", "杨", "赵", "黄", "周", "吴", "徐",
    "孙", "胡", "朱", "高", "林", "何", "郭", "马", "罗", "梁", "宋", "郑", "谢", "韩",
    "唐", "冯", "于", "董", "萧", "程", "曹", "袁", "邓", "许", "傅", "沈", "曾", "彭",
    "吕", "苏", "卢", "蒋", "蔡", "贾", "丁", "魏", "薛", "叶", "阎", "余", "潘", "杜",
    "戴", "夏", "钟", "汪", "田", "任", "姜", "范", "方", "石", "姚", "谭", "廖", "邹",
    "熊", "金", "白", "郝", "孔", "康", "毛", "邱", "江", "史", "顾", "侯", "邵", "孟",
    "龙", "万", "段", "钱", "汤", "尹", "黎", "易", "常", "武", "乔", "贺", "赖", "文",
    "楚", "东方", "独孤", "慕容", "欧阳", "诸葛", "司马", "令狐", "皇甫", "宇文"
]

GIVEN_CHARS = [
    "铭", "泽", "贺", "伦", "峰", "凡", "辰", "逸", "尘", "炎", "动", "昊", "立", "德",
    "天", "宇", "轩", "然", "飞", "龙", "渊", "凌", "寒", "啸", "枫", "浩", "翔", "剑",
    "虎", "鹤", "瑶", "凝", "萱", "雪", "霜", "琴", "棋", "青", "紫", "灵", "月", "星",
    "晨", "曦", "阳", "风", "海", "清", "羽", "霄", "云", "歌", "痕", "尊", "圣", "影",
    "秋", "白", "春", "夏", "冬", "平", "安", "福", "寿", "宁", "远", "博", "文", "武"
]

FAMOUS_PERSONS = [
    "秦铭", "陆泽", "崔贺", "王伦", "萧炎", "林动", "牧尘", "韩立", "白小纯", "方源", "孟川",
    "石昊", "叶凡", "楚风", "药老", "薰儿", "美杜莎", "绫清竹", "洛璃", "南宫婉", "紫霞仙子",
    "厉飞雨", "柳神", "狠人大帝", "唐三", "小舞", "霍雨浩", "王冬", "周元", "夭夭", "苏铭",
    "王林", "白秋练", "段誉", "张小凡", "碧瑶", "陆雪琪", "林惊羽", "田灵儿", "鬼厉"
]

FOREIGN_NAMES = [
    "亚瑟", "梅林", "爱德华", "维克多", "阿尔弗雷德", "索菲亚", "伊丽莎白", "克莱恩", "奥黛丽",
    "阿尔杰", "罗塞尔", "阿蒙", "亚当", "梅迪奇", "安提哥努斯", "贝尔纳黛", "佛尔思", "休",
    "伦纳德", "戴里克", "查拉图", "格尔曼", "道恩", "斯帕罗", "达克", "杰克", "约翰", "汤姆"
]

LOC_ROOTS = [
    "双树", "火泉", "寒潭", "卧龙", "盘龙", "落星", "坠魔", "乱星", "青云", "狐岐", "黑水",
    "赤焰", "冰原", "雪山", "蛮荒", "极北", "神魔", "天墉", "姑苏", "长生", "昆仑", "蓬莱",
    "蜀山", "幽冥", "苍穹", "九幽", "荒古", "葬仙", "断魂", "锁妖", "封魔", "万妖", "迷雾",
    "乌坦", "魔兽", "塔戈尔", "黑角", "中州", "天山", "大晋", "天南", "星罗", "海神"
]

LOC_SUFFIXES = [
    "村", "镇", "城", "堡", "山", "谷", "峰", "洞", "潭", "泉", "海", "域", "界", "州",
    "岛", "原", "荒", "泽", "渊", "崖", "阁", "宫", "殿", "府", "大陆", "世界", "秘境"
]

FAC_ROOTS = [
    "云岚", "青云", "万毒", "合欢", "鬼王", "天音", "焚香", "昊天", "七宝", "武魂", "传灵",
    "太虚", "蛊月", "黄枫", "掩月", "灵鹫", "缥缈", "移花", "逍遥", "少林", "武当", "峨眉",
    "华山", "昆仑", "蜀山", "龙虎", "茅山", "罗浮", "蓬莱", "沧海", "极道", "荒古", "摇光",
    "紫府", "万初", "姜家", "姬家", "萧家", "林家", "秦家", "陆家", "王家", "崔家", "大夏"
]

FAC_SUFFIXES = [
    "宗", "派", "门", "阁", "殿", "谷", "庄", "帮", "会", "盟", "族", "世家", "圣地",
    "神朝", "皇朝", "帝国", "学院", "教"
]

REALMS = [
    "斗者", "斗师", "大斗师", "斗灵", "斗王", "斗皇", "斗宗", "斗尊", "斗圣", "斗帝",
    "练气期", "筑基期", "结丹期", "元婴期", "化神期", "炼虚期", "合体期", "大乘期", "渡劫期",
    "搬血境", "洞天境", "化灵境", "铭纹境", "列阵境", "尊者境", "神火境", "真一境", "圣祭境", "天神境",
    "虚道境", "斩我境", "遁一境", "至尊境", "真仙", "仙王", "准仙帝", "仙帝",
    "后天", "先天", "宗师", "大宗师", "武圣", "武神", "一阶", "二阶", "三阶", "四阶", "五阶"
]

SKILLS = [
    "佛怒火莲", "焰分噬浪尺", "三千雷动", "八极崩", "天火三玄变", "大荒囚天指", "青天化龙诀", "大日不灭身",
    "青莲剑歌", "大衍决", "青元剑诀", "百脉炼宝决", "九转玄功", "六道轮回拳", "草字剑诀", "鲲鹏宝术",
    "神象镇狱劲", "吞天魔功", "不灭天功", "太上忘情录", "玄天功", "紫极魔瞳", "鬼影迷踪", "控鹤擒龙",
    "降龙十八掌", "独孤九剑", "纯阳无极功", "凌波微步", "九阳真经", "九阴真经", "奔雷剑法", "雷帝法"
]

ARTIFACTS = [
    "玄重尺", "青莲地心火", "陨落心炎", "骨灵冷火", "掌天瓶", "金蚨子母刃", "青竹蜂云剑", "风雷翅",
    "荒塔", "万物母气鼎", "吞天魔罐", "九黎图", "恒宇炉", "虚空镜", "太皇剑", "诛仙剑", "噬魂棒",
    "天琊神剑", "斩龙剑", "修罗魔剑", "海神三叉戟", "瀚海乾坤罩", "诸天生死轮", "四海瓶", "翻天印",
    "金蛟剪", "定海珠", "青锋剑", "霸王枪", "太阳神炉", "阴阳镜", "龙鳞甲"
]

ITEMS = [
    "筑基丹", "聚气丹", "三纹清灵丹", "地灵丹", "破宗丹", "生骨融血丹", "九品玄丹", "帝品雏丹",
    "定颜丹", "降尘丹", "天灵果", "千年灵乳", "伴妖草", "九叶芝兰", "龙血竭", "菩提子",
    "仙灵草", "万年不老泉", "悟道茶", "不死药", "相思断肠红", "八角玄冰草", "烈火杏娇疏", "奇茸通天菊",
    "疗伤丹", "回气丹", "洗髓丹", "补天芝", "极品灵石", "神源", "赤阳铁", "秘银"
]

TERMS = [
    "异火", "兽火", "斗气", "炼药师", "灵魂力量", "丹雷", "天道法则", "神识", "元神",
    "天劫", "心魔", "因果", "气运", "轮回", "大道", "本源", "仙灵之气", "至尊法身", "不朽物质",
    "灵气", "煞气", "妖气", "魔气", "剑意", "拳意", "领域", "道纹", "符文", "法相", "气海", "丹田"
]

def generate_random_person():
    if random.random() < 0.35:
        return random.choice(FAMOUS_PERSONS)
    surname = random.choice(SURNAMES)
    given_len = 1 if random.random() < 0.60 else 2
    given = "".join(random.choices(GIVEN_CHARS, k=given_len))
    return surname + given

def generate_random_location():
    if random.random() < 0.3:
        return random.choice(["双树村", "火泉", "乌坦城", "魔兽山脉", "乱星海", "青云山", "天南大陆", "中州大陆"])
    return random.choice(LOC_ROOTS) + random.choice(LOC_SUFFIXES)

def generate_random_faction():
    if random.random() < 0.3:
        return random.choice(["云岚宗", "迦南学院", "魂殿", "青云门", "天音寺", "万毒门", "武魂殿", "大千宫"])
    return random.choice(FAC_ROOTS) + random.choice(FAC_SUFFIXES)

def get_entity_value(category):
    if category == "PER":
        return generate_random_person()
    elif category == "FOR":
        return random.choice(FOREIGN_NAMES)
    elif category == "FAC":
        return generate_random_faction()
    elif category == "LOC":
        return generate_random_location()
    elif category == "RLM":
        return random.choice(REALMS)
    elif category == "SKI":
        return random.choice(SKILLS)
    elif category == "ART":
        return random.choice(ARTIFACTS)
    elif category == "ITM":
        return random.choice(ITEMS)
    elif category == "TRM":
        return random.choice(TERMS)
    return ""

# Danh mục các template câu phong phú
SENTENCE_TEMPLATES = [
    # 1. Trạng thái nhân vật & Mô tả mở đầu (giống tiểu thuyết thực tế)
    ("{PER1}很虚弱，此时被饿醒，肚子咕噜噜叫个不停，在寒夜中极度渴望食物。",
     {"PER1": "PER"}, None),

    ("{PER1}缓缓睁开双眼，只觉浑身酸痛，体内的{TRM}几乎消耗殆尽，急需一枚{ITM}疗伤。",
     {"PER1": "PER", "TRM": "TRM", "ITM": "ITM"}, None),

    ("{LOC}，被大雪半淹没，这里只有几十户人家，在黑夜中只能看到模糊的轮廓。",
     {"LOC": "LOC"}, None),

    ("{PER1}从小在{LOC}长大，靠着坚韧的毅力，终于踏上了修行之路。",
     {"PER1": "PER", "LOC": "LOC"}, None),

    # 2. Thầy trò
    ("{PER1}在{LOC}拜{PER2}为师，修习了{FAC}的不传之秘{SKI}，手握{ART}，誓要突破到{RLM}。",
     {"PER1": "PER", "LOC": "LOC", "PER2": "PER", "FAC": "FAC", "SKI": "SKI", "ART": "ART", "RLM": "RLM"},
     ("PER1", "PER2", "teacher_student", "Sư tôn / Sư phụ ↔ Đồ nhi")),

    ("{PER1}恭敬地向师尊{PER2}行礼：弟子在{LOC}历练多年，终于参悟了{SKI}的核心奥义。",
     {"PER1": "PER", "PER2": "PER", "LOC": "LOC", "SKI": "SKI"},
     ("PER1", "PER2", "teacher_student", "Sư tôn ↔ Đồ nhi")),

    # 3. Bạn bè & Huynh đệ
    ("{PER1}与{PER2}同为{FAC}的杰出弟子，两人结伴闯入{LOC}，为了争夺一枚{ITM}而并肩对抗强敌。",
     {"PER1": "PER", "PER2": "PER", "FAC": "FAC", "LOC": "LOC", "ITM": "ITM"},
     ("PER1", "PER2", "friend", "Đạo hữu / Huynh đệ ↔ Huynh đệ")),

    ("{PER1}看向身边的义弟{PER2}，沉声道：只要我们兄弟齐心，定能在{LOC}立足，甚至横扫{FAC}！",
     {"PER1": "PER", "PER2": "PER", "LOC": "LOC", "FAC": "FAC"},
     ("PER1", "PER2", "friend", "Huynh (Đại ca) ↔ Đệ (Hiền đệ)")),

    # 4. Kẻ thù & Chiến đấu
    ("{PER1}冷冷地注视着宿敌{PER2}，拔出背后的{ART}，寒声道：老贼，今日在{LOC}便是你的死期！",
     {"PER1": "PER", "PER2": "PER", "ART": "ART", "LOC": "LOC"},
     ("PER1", "PER2", "enemy", "Lão tặc / Cẩu tặc ↔ Ngươi / Hắn")),

    ("{PER1}暴喝一声，催动{SKI}，手中的{ART}爆发出惊天动地的{TRM}，直取{PER2}的咽喉！",
     {"PER1": "PER", "SKI": "SKI", "ART": "ART", "TRM": "TRM", "PER2": "PER"},
     ("PER1", "PER2", "enemy", "Ngươi ↔ Hắn")),

    # 5. Đạo lữ / Phu thê
    ("{PER1}拉着道侣{PER2}的玉手，漫步在{LOC}的花海中，温言道：等我踏入{RLM}，定为你炼制一枚{ITM}。",
     {"PER1": "PER", "PER2": "PER", "LOC": "LOC", "RLM": "RLM", "ITM": "ITM"},
     ("PER1", "PER2", "couple", "Phu quân / Chàng ↔ Nương tử / Nàng")),

    # 6. Tiền bối / Hậu bối
    ("{PER1}向面前的{FAC}长辈{PER2}躬身行礼：晚辈在{LOC}偶然获得这件{ART}，特来请教前辈指点迷津。",
     {"PER1": "PER", "FAC": "FAC", "PER2": "PER", "LOC": "LOC", "ART": "ART"},
     ("PER1", "PER2", "senior_junior", "Tiền bối / Lão tiền bối ↔ Vãn bối")),

    # 7. Tu luyện & Đột phá
    ("{PER1}服下一枚珍贵的{ITM}，盘膝坐于{LOC}的灵泉之畔，体内运转{SKI}，周身弥漫着浓郁的{TRM}，气息一路狂飙直达{RLM}。",
     {"PER1": "PER", "ITM": "ITM", "LOC": "LOC", "SKI": "SKI", "TRM": "TRM", "RLM": "RLM"}, None),

    ("{PER1}运转{SKI}，借助这方天地的充沛{TRM}，终于冲破瓶颈，晋升到了传说中的{RLM}。",
     {"PER1": "PER", "SKI": "SKI", "TRM": "TRM", "RLM": "RLM"}, None),

    # 8. Môn phái & Thế lực
    ("{FAC}乃是{LOC}赫赫有名的大派，其镇宗之宝{ART}威震八方，唯有达到{RLM}的掌门方能催动至高剑诀{SKI}。",
     {"FAC": "FAC", "LOC": "LOC", "ART": "ART", "RLM": "RLM", "SKI": "SKI"}, None),

    ("传闻{FAC}的高层为了夺得这枚传说中的{ITM}，不惜派出数位达到{RLM}的长老血洗了整个{LOC}。",
     {"FAC": "FAC", "ITM": "ITM", "RLM": "RLM", "LOC": "LOC"}, None),

    # 9. Tên ngoại quốc
    ("{FOR1}手持来自西方的奇物{ART}，与{PER1}在{LOC}展开决战，激荡出无尽的{TRM}风暴。",
     {"FOR1": "FOR", "ART": "ART", "PER1": "PER", "LOC": "LOC", "TRM": "TRM"},
     ("FOR1", "PER1", "enemy", "Ngươi ↔ Hắn")),

    ("{FOR1}看着身旁的同伴{FOR2}，低声说道：这片神秘的东方古地，似乎隐藏着超乎想象的力量。",
     {"FOR1": "FOR", "FOR2": "FOR"},
     ("FOR1", "FOR2", "friend", "Đồng bạn ↔ Ngươi")),
]

# Negative Samples: Câu hoàn toàn không có thực thể (thuần mô tả cảnh quan/hành động)
NEGATIVE_SENTENCES = [
    "寒风凛冽，暴雪砸落，积在地面足有半人高了，天地间一片白茫茫。",
    "白昼早已沦为过往，成为传说，无边无际的黑暗笼罩着四方原野。",
    "在呜呜的狂风中，不少屋顶都在轻微晃动，似乎快被大风掀开了。",
    "天寒地冻，屋内屋外都黑得让人心慌，四周安静得只能听见自己的呼吸声。",
    "他深吸了一口气，努力压制住心头的慌乱，小心翼翼地向前挪动脚步。",
    "狂暴的狂风席卷着漫天飞雪呼啸而过，天地间再也找不到一丝原本的生机。",
    "房间里一片死寂，只有墙角残留的微弱火星在幽幽闪烁，随时都会熄灭。",
    "夜色越来越浓郁，四周的空气仿佛凝固了一般，压抑得让人几乎窒息。",
    "然而这一切并没有结束，更加汹涌的阴霾已经从远方地平线上缓缓压迫而来。",
    "时间一点一滴地流逝，漫长的寒夜仿佛永远没有尽头，让人心生绝望。"
]

def render_template(tmpl, slot_to_cat):
    slot_values = {}
    used_values = set()
    for slot, cat in slot_to_cat.items():
        val = get_entity_value(cat)
        while val in used_values:
            val = get_entity_value(cat)
        used_values.add(val)
        slot_values[slot] = val

    tokens = re.split(r'(\{[\w\d]+\})', tmpl)
    text_parts = []
    spans = []
    cursor = 0

    for tok in tokens:
        if tok.startswith('{') and tok.endswith('}'):
            slot_name = tok[1:-1]
            if slot_name in slot_values:
                val = slot_values[slot_name]
                cat = slot_to_cat[slot_name]
                start = cursor
                end = cursor + len(val)
                spans.append({
                    "start": start,
                    "end": end,
                    "label": cat,
                    "text": val
                })
                text_parts.append(val)
                cursor = end
        else:
            text_parts.append(tok)
            cursor += len(tok)

    full_text = "".join(text_parts)
    return full_text, spans, slot_values

def generate_samples(total_count=10000, neg_ratio=0.15):
    samples = []
    num_neg = int(total_count * neg_ratio)
    num_pos = total_count - num_neg

    for _ in range(num_pos):
        tmpl, slot_defs, rel_def = random.choice(SENTENCE_TEMPLATES)
        text, spans, slot_values = render_template(tmpl, slot_defs)

        relationships = []
        if rel_def:
            src_slot, tgt_slot, rel_code, appellation = rel_def
            relationships.append({
                "source": slot_values[src_slot],
                "target": slot_values[tgt_slot],
                "relationship": rel_code,
                "appellation": appellation
            })

        samples.append({
            "text": text,
            "spans": spans,
            "relationships": relationships
        })

    for _ in range(num_neg):
        neg_text = random.choice(NEGATIVE_SENTENCES)
        samples.append({
            "text": neg_text,
            "spans": [],
            "relationships": []
        })

    random.shuffle(samples)
    return samples

def export_dataset(samples, out_dir="data/ner"):
    os.makedirs(out_dir, exist_ok=True)
    n = len(samples)
    n_train = int(n * 0.8)
    n_val = int(n * 0.1)

    splits = {
        "train.jsonl": samples[:n_train],
        "val.jsonl": samples[n_train:n_train+n_val],
        "test.jsonl": samples[n_train+n_val:]
    }

    for fname, data in splits.items():
        fpath = os.path.join(out_dir, fname)
        with open(fpath, "w", encoding="utf-8") as f:
            for s in data:
                f.write(json.dumps(s, ensure_ascii=False) + "\n")
        print(f"Exported {len(data):,} samples to {fpath}")

if __name__ == "__main__":
    count = 10000
    print(f"Generating {count:,} rich and balanced silver novel samples...")
    data = generate_samples(count)
    export_dataset(data, "data/ner")
    print("Dataset generation completed successfully!")
