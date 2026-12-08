#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Multi-Language & Multi-Worldview Story SFT Dataset Generator (50,000 Samples)
Tuân thủ 100% Pipeline Dịch Thuật LocalAiTranslationPrompt.kt của Legado
Bao phủ 6 nhóm thể loại, Đồng nhân, Tên chồng lấn & Ma trận xưng hô
"""

import os
import sys
import json
import random
import re
from typing import List, Dict, Tuple, Any

sys.stdout.reconfigure(encoding='utf-8')

# Seed để đảm bảo tính tất định (Deterministic reproducibility)
random.seed(42)

# ==============================================================================
# 1. TỪ ĐIỂN VÀ TRI THỨC ĐA THẾ GIỚI QUAN (KNOWLEDGE BASES)
# ==============================================================================

# --- NHÓM A: TIÊN HIỆP, CỔ PHONG, TU CHÂN ---
ZH_NAMES_ANCIENT = [
    ("萧炎", "Tiêu Viêm"), ("药尘", "Dược Trần"), ("药老", "Dược Lão"),
    ("纳兰嫣然", "Nạp Lan Yên Nhiên"), ("美杜莎", "Mỹ Đỗ Toa"), ("云韵", "Vân Vận"),
    ("韩枫", "Hàn Phong"), ("林动", "Lâm Động"), ("绫清竹", "Lăng Thanh Trúc"),
    ("牧尘", "Mục Trần"), ("洛璃", "Lạc Ly"), ("石昊", "Thạch Hạo"),
    ("叶凡", "Diệp Phàm"), ("狠人大帝", "Ngoan Nhân Đại Đế"), ("白小纯", "Bạch Tiểu Thuần"),
    ("孟浩", "Mạnh Hạo"), ("王林", "Vương Lâm"), ("李慕婉", "Lý Mộ Uyển"),
    ("韩立", "Hàn Lập"), ("南宫婉", "Nam Cung Uyển"), ("陈平安", "Trần Bình An"),
    ("宁姚", "Ninh Diêu"), ("齐静春", "Tề Tĩnh Xuân"), ("洛言", "Lạc Ngôn"),
    ("玄虚子", "Huyền Hư Tử"), ("秦铭", "Tần Minh"), ("陆泽", "Lục Trạch")
]

SECTS_ANCIENT = [
    ("云岚宗", "Vân Lam Tông"), ("五行观", "Ngũ Hành Quan"), ("七玄门", "Thất Huyền Môn"),
    ("青云门", "Thanh Vân Môn"), ("天音寺", "Thiên Âm Tự"), ("焚香谷", "Phần Hương Cốc"),
    ("鬼王宗", "Quỷ Vương Tông"), ("落霞宗", "Lạc Hà Tông"), ("天剑宗", "Thiên Kiếm Tông"),
    ("紫霄阁", "Tử Tiêu Các"), ("万毒门", "Vạn Độc Môn"), ("丹鼎派", "Đan Đỉnh Phái")
]

REALMS_ANCIENT = [
    ("炼气期", "Luyện Khí kỳ"), ("筑基期", "Trúc Cơ kỳ"), ("金丹期", "Kim Đan kỳ"),
    ("元婴期", "Nguyên Anh kỳ"), ("化神期", "Hóa Thần kỳ"), ("炼虚期", "Luyện Hư kỳ"),
    ("合体期", "Hợp Thể kỳ"), ("大乘期", "Đại Thừa kỳ"), ("渡劫期", "Độ Kiếp kỳ"),
    ("斗气九段", "Đấu Khí cửu đoạn"), ("斗者", "Đấu Giả"), ("斗师", "Đấu Sư"),
    ("大斗师", "Đại Đấu Sư"), ("斗灵", "Đấu Linh"), ("斗王", "Đấu Vương"),
    ("斗皇", "Đấu Hoàng"), ("斗宗", "Đấu Tông"), ("斗尊", "Đấu Tôn"), ("斗圣", "Đấu Thánh")
]

SKILLS_ARTIFACTS_ANCIENT = [
    ("八极崩", "Bát Cực Băng"), ("焰分噬浪尺", "Diễm Phân Phệ Lãng Xích"), ("玄重尺", "Huyền Trọng Xích"),
    ("骨灵冷火", "Cốt Linh Lãnh Hỏa"), ("青莲地心火", "Thanh Liên Địa Tâm Hỏa"), ("陨落心炎", "Vẫn Lạc Tâm Viêm"),
    ("掌天瓶", "Chưởng Thiên Bình"), ("诛仙剑", "Tru Tiên Kiếm"), ("太极玄清道", "Thái Cực Huyền Thanh Đạo"),
    ("神剑御雷真诀", "Thần Kiếm Ngự Lôi Chân Quyết"), ("大荒囚天指", "Đại Hoang Tù Thiên Chỉ"),
    ("青元剑诀", "Thanh Nguyên Kiếm Quyết"), ("虚空经", "Hư Không Kinh"), ("九字秘", "Cửu Tự Bí")
]

# --- NHÓM B: ĐỒNG NHÂN ĐA VŨ TRỤ (FANFICTION) ---
FANFIC_NARUTO = [
    ("宇智波佐助", "Uchiha Sasuke"), ("佐助", "Sasuke"), ("漩涡鸣人", "Uzumaki Naruto"),
    ("鸣人", "Naruto"), ("旗木卡卡西", "Hatake Kakashi"), ("卡卡西", "Kakashi"),
    ("宇智波鼬", "Uchiha Itachi"), ("宇智波斑", "Uchiha Madara"), ("春野樱", "Haruno Sakura"),
    ("自来也", "Jiraiya"), ("纲手", "Tsunade"), ("大蛇丸", "Orochimaru"),
    ("波风水门", "Namikaze Minato"), ("千手柱间", "Senju Hashirama"),
    ("写轮眼", "Sharingan"), ("万花筒写轮眼", "Mangekyo Sharingan"), ("轮回眼", "Rinnegan"),
    ("螺旋丸", "Rasengan"), ("千鸟", "Chidori"), ("天照", "Amaterasu"),
    ("须佐能乎", "Susanoo"), ("木叶隐村", "Làng Lá"), ("火影", "Hokage"), ("尾兽", "Vĩ Thú")
]

FANFIC_ONE_PIECE = [
    ("路飞", "Luffy"), ("蒙奇·D·路飞", "Monkey D. Luffy"), ("索隆", "Zoro"),
    ("山治", "Sanji"), ("娜美", "Nami"), ("罗宾", "Robin"), ("白胡子", "Râu Trắng"),
    ("艾斯", "Ace"), ("香克斯", "Shanks"), ("海军本部", "Tổng Bộ Hải Quân"),
    ("恶魔果实", "Trái Ác Quỷ"), ("霸气", "Haki"), ("霸王色霸气", "Haki Bá Vương"),
    ("草帽海贼团", "Băng Hải Tặc Mũ Rơm"), ("伟大航路", "Đại Hải Trình")
]

FANFIC_WESTERN_COMICS = [
    ("哈利·波特", "Harry Potter"), ("邓布利多", "Dumbledore"), ("伏地魔", "Voldemort"),
    ("斯内普", "Snape"), ("赫敏·格兰杰", "Hermione Granger"), ("霍格沃茨", "Hogwarts"),
    ("格兰芬多", "Gryffindor"), ("斯莱特林", "Slytherin"), ("阿瓦达索命", "Avada Kedavra"),
    ("托尼·斯塔克", "Tony Stark"), ("钢铁侠", "Iron Man"), ("史蒂夫·罗杰斯", "Steve Rogers"),
    ("美国队长", "Captain America"), ("神盾局", "S.H.I.E.L.D."), ("九头蛇", "HYDRA"),
    ("灭霸", "Thanos"), ("无限手套", "Infinity Gauntlet"), ("无限宝石", "Infinity Stones")
]

# --- NHÓM C: TÂY PHƯƠNG HUYỄN TƯỞNG & SCI-FI (EN-VI) ---
EN_WESTERN_NOVEL_ENTITIES = [
    ("Arthur Pendragon", "Arthur Pendragon"), ("Merlin", "Merlin"), ("Excalibur", "Thánh Kiếm Excalibur"),
    ("Archmage", "Đại Ma Đạo Sư"), ("Grand Duke", "Đại Công Tước"), ("Paladin", "Thánh Kỵ Sĩ"),
    ("High Priest", "Đại Tư Tế"), ("Shadow Assassin", "Sát Thủ Bóng Đêm"), ("Dragon Knight", "Long Kỵ Sĩ"),
    ("Holy Empire", "Thánh Đế Quốc"), ("Forbidden Forest", "Rừng Cấm"), ("Mana Core", "Lõi Ma Pháp"),
    ("Chain Lightning", "Liên Hoàn Thiểm Điện"), ("Tier 9 Spell", "Ma Pháp Bậc 9"),
    ("Spatial Rift", "Vết Rách Không Gian"), ("Abyssal Dragon", "Thâm Uyên Cự Long")
]

# --- NHÓM D: ĐÔ THỊ, DỊ NĂNG & MẠT THẾ ---
MODERN_ENTITIES = [
    ("江辰", "Giang Thần"), ("林婉儿", "Lâm Uyển Nhi"), ("楚天", "Sở Thiên"),
    ("苏清雪", "Tô Thanh Tuyết"), ("龙腾集团", "Tập đoàn Long Đằng"), ("暗夜会", "Hội Ám Dạ"),
    ("基因药剂", "Dược dịch Gen"), ("三阶觉醒者", "Người thức tỉnh cấp 3"),
    ("机甲战士", "Chiến sĩ Cơ giáp"), ("超凡局", "Cục Siêu Phàm"), ("丧尸之王", "Tang Thi Chi Vương")
]

# ==============================================================================
# 2. TEMPLATES VÀ BỘ KHUNG NGỮ PHÁP (PROMPT & DIALOGUE GENERATORS)
# ==============================================================================

def get_system_prompt(style: str) -> str:
    return (
        "Expert literary translator into Vietnamese.\n"
        "Rules:\n"
        "1. Names: All Chinese person/place names MUST be transliterated into standard Sino-Vietnamese "
        "(Hán-Việt, e.g. 崔桂英→Thôi Quế Anh, 李伟汉→Lý Vĩ Hán). NEVER use English Pinyin (Cui Guiying/Li Weihan).\n"
        "2. Pronouns: Use natural Vietnamese pronouns suited to context (hắn/gã/nàng/cô ấy/ta/ngươi).\n"
        "3. Layout: Keep EXACT paragraph count. Output ONLY translation text without notes.\n"
        f"Style: {style}"
    )

def format_user_prompt(
    text: str,
    prior_context: str = "",
    glossary: List[Tuple[str, str]] = None,
    target_lang: str = "vi"
) -> str:
    paragraphs = [p for p in re.split(r'[\t ]*(?:\r?\n[\t ]*)+', text) if p.strip()]
    p_count = len(paragraphs)
    
    parts = []
    if prior_context:
        parts.append(f"[Prior context, do NOT translate]:\n{prior_context.strip()}\n")
        
    if glossary:
        gloss_str = "Glossary:\n"
        for orig, trans in glossary:
            gloss_str += f"{orig} => {trans}\n"
        parts.append(gloss_str)
        
    action_prompt = "Translate into Vietnamese (翻译为流畅越南语，人名使用标准汉越音，禁止拼音)"
    action_prompt += f". {p_count} paragraphs. Only output translation:\n\n{text}"
    parts.append(action_prompt)
    
    return "\n".join(parts)


# ==============================================================================
# 3. GENERATOR CHO 6 NHÓM DỮ LIỆU
# ==============================================================================

class DatasetGenerator:
    def __init__(self):
        self.samples = []
        
    # --- NHÓM A: ZH-VI TIÊN HIỆP, CỔ PHONG (20,000 MẪU) ---
    def generate_group_a_xianxia(self, count: int = 20000) -> List[Dict]:
        print(f"Generating Group A (Xianxia & Cultivation): {count:,} samples...")
        results = []
        
        action_patterns = [
            # Pattern 1: Đột phá cảnh giới & vận chuyển linh lực
            (
                "{p1_zh}盘膝坐于古洞之中，默默运转{skill_zh}，体内的灵力如江河奔涌。\n\n"
                "伴随着轰然一声鸣响，阻碍已久的瓶颈应声而破，赫然踏入了{realm_zh}！\n\n"
                "守候在洞府之外的{p2_zh}面露欣慰之色，抚须大笑道：“好，不愧是我{sect_zh}的麒麟儿！”",
                
                "{p1_vi} ngồi xếp bằng trong cổ động, âm thầm vận chuyển {skill_vi}, linh lực bên trong cơ thể cuồn cuộn như sông lớn.\n\n"
                "Kèm theo một tiếng nổ vang trầm đục, bình cảnh ngăn trở bấy lâu nay bỗng nhiên vỡ tan, chính thức bước vào {realm_vi}!\n\n"
                "{p2_vi} thủ hộ ngoài động phủ lộ rõ vẻ mặt vui mừng, vuốt râu cười lớn nói: “Tốt, không hổ là kỳ lân nhi của {sect_vi} chúng ta!”",
                "Tiên hiệp / Huyền huyễn tu chân",
                "Đệ tử bế quan đột phá cảnh giới mới dưới sự hộ pháp của trưởng lão tông môn."
            ),
            # Pattern 2: Giao chiến & thi triển tuyệt kỹ
            (
                "{p1_zh}双眸微凝，手中的{art_zh}激荡出万千神光，直指对面的强敌。\n\n"
                "“今日便让你见识一番，何谓真正的力量！”{p1_zh}一声清喝，猛然挥出了至强的一击。\n\n"
                "{p2_zh}脸色骤变，急忙撑起护体灵罡，然而在那惊世骇俗的威能之下，整个人依旧被狠狠震飞出去。",
                
                "{p1_vi} hai mắt khẽ ngưng tụ, {art_vi} trong tay kích động ra vạn đạo thần quang, chỉ thẳng về phía cường địch đối diện.\n\n"
                "“Hôm nay liền cho ngươi mở mang kiến thức một chút, thế nào mới là lực lượng chân chính!” {p1_vi} quát khẽ một tiếng, dứt khoát vung ra một đòn chí mạng.\n\n"
                "{p2_vi} sắc mặt đột biến, vội vàng chống đỡ hộ thể linh cương, nhưng dưới uy năng kinh thế hãi tục kia, cả người vẫn bị đánh bay ngược ra ngoài.",
                "Tiên hiệp / Chiến đấu kịch liệt",
                "Trận quyết chiến đỉnh phong giữa hai đại cao thủ trẻ tuổi trên lôi đài."
            ),
            # Pattern 3: Đối thoại tôn kính Sư Đồ
            (
                "{p1_zh}躬身行礼道：“师尊，弟子近日参悟{skill_zh}，尚有几处滞涩不通，特来请教。”\n\n"
                "{p2_zh}缓缓睁开双眼，目光温和：“修炼之道贵在循序渐进，切莫急于求成。你且将疑惑道来，为师替你解惑。”",
                
                "{p1_vi} khom người hành lễ nói: “Sư tôn, đệ tử gần đây lĩnh ngộ {skill_vi}, vẫn còn mấy chỗ vướng mắc chưa thông, đặc biệt đến đây xin chỉ điểm.”\n\n"
                "{p2_vi} chậm rãi mở hai mắt, ánh mắt ấm áp ôn hòa: “Đạo tu luyện quý ở chỗ tuần tự tiến tới, chớ nên nóng vội cầu thành. Ngươi cứ nói nghi hoặc ra, vi sư sẽ thay ngươi giải đáp.”",
                "Tiên hiệp / Sư đồ truyền thụ",
                "Đệ tử thành kính hướng sư phụ thỉnh giáo đạo lý tu luyện tại đại điện."
            )
        ]
        
        for i in range(count):
            p1 = random.choice(ZH_NAMES_ANCIENT)
            p2 = random.choice([p for p in ZH_NAMES_ANCIENT if p != p1])
            sect = random.choice(SECTS_ANCIENT)
            realm = random.choice(REALMS_ANCIENT)
            skill = random.choice(SKILLS_ARTIFACTS_ANCIENT)
            art = random.choice(SKILLS_ARTIFACTS_ANCIENT)
            
            zh_tmpl, vi_tmpl, style, prior = random.choice(action_patterns)
            
            source_text = zh_tmpl.format(p1_zh=p1[0], p2_zh=p2[0], sect_zh=sect[0], realm_zh=realm[0], skill_zh=skill[0], art_zh=art[0])
            target_text = vi_tmpl.format(p1_vi=p1[1], p2_vi=p2[1], sect_vi=sect[1], realm_vi=realm[1], skill_vi=skill[1], art_vi=art[1])
            
            # Tạo glossary với các thực thể có trong bài
            glossary = [p1, p2, sect, realm, skill, art]
            # Lọc chỉ giữ thực thể có xuất hiện trong source_text
            actual_glossary = [g for g in glossary if g[0] in source_text]
            
            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt(style)},
                    {"role": "user", "content": format_user_prompt(source_text, prior, actual_glossary)},
                    {"role": "assistant", "content": target_text}
                ],
                "metadata": {"group": "GROUP_A_XIANXIA", "idx": i}
            }
            results.append(sample)
            
        return results

    # --- NHÓM B: ĐỒNG NHÂN ĐA VŨ TRỤ (7,000 MẪU) ---
    def generate_group_b_fanfic(self, count: int = 7000) -> List[Dict]:
        print(f"Generating Group B (Cross-Universe Fanfiction): {count:,} samples...")
        results = []
        
        naruto_patterns = [
            (
                "{c1_zh}紧紧盯着面前的{c2_zh}，眼中陡然开启了{skill_zh}。\n\n"
                "“我说过，我一定会成为{rank_zh}，绝对不会在这里倒下！”{c1_zh}大声喊道，掌中开始凝聚狂暴的{jutsu_zh}。\n\n"
                "站在远处的{c3_zh}看着这一幕，心中不由感叹，新一代的忍者已经在{place_zh}悄然崛起了。",
                
                "{c1_vi} gắt gao nhìn chằm chằm {c2_vi} ở trước mặt, trong mắt bỗng nhiên kích hoạt {skill_vi}.\n\n"
                "“Ta đã nói rồi, ta nhất định sẽ trở thành {rank_vi}, tuyệt đối sẽ không ngã xuống ở nơi này!” {c1_vi} hét lớn, trong lòng bàn tay bắt đầu ngưng tụ luồng {jutsu_vi} cuồng bạo.\n\n"
                "Đứng ở đằng xa, {c3_vi} nhìn thấy cảnh tượng này, trong lòng không khỏi cảm thán, thế hệ ninja mới đã âm thầm quật khởi tại {place_vi}.",
                "Đồng nhân Anime / Naruto Shippuden",
                "Trận so tài sinh tử giữa hai người bạn thân tại thung lũng tận cùng."
            )
        ]
        
        hp_marvel_patterns = [
            (
                "{c1_zh}手握魔杖，谨慎地走在幽暗的走廊之中。不远处，属于{house_zh}的旗帜在微风中轻轻摇曳。\n\n"
                "忽然间，一道冰冷刺骨的声音从阴影中传来：“你以为你能阻止这一切吗，年轻人？”\n\n"
                "{c1_zh}没有丝毫退缩，坚定地念出了咒语：“{spell_zh}！”耀眼的白光瞬间撕裂了黑暗。",
                
                "{c1_vi} nắm chặt đũa phép, cẩn thận bước đi giữa hành lang u ám tĩnh mịch. Ở cách đó không xa, lá cờ của nhà {house_vi} khẽ đung đưa trong làn gió nhẹ.\n\n"
                "Bất thình lình, một giọng nói lạnh lẽo thấu xương từ trong bóng tối vang lên: “Ngươi tưởng rằng ngươi có thể ngăn cản được tất cả những chuyện này sao, chàng trai trẻ?”\n\n"
                "{c1_vi} không chút lùi bước, kiên định đọc vang câu thần chú: “{spell_vi}!” Ánh sáng trắng chói lòa lập tức xé toạc màn đêm tăm tối.",
                "Đồng nhân Western Fantasy / Harry Potter",
                "Cuộc chạm trán bí mật lúc nửa đêm giữa các phù thủy trong lâu đài."
            )
        ]
        
        for i in range(count):
            if i % 2 == 0:
                # Naruto / One Piece
                c1 = random.choice([("漩涡鸣人", "Naruto"), ("佐助", "Sasuke"), ("路飞", "Luffy"), ("索隆", "Zoro")])
                c2 = random.choice([("佐助", "Sasuke"), ("宇智波斑", "Madara"), ("黑胡子", "Râu Đen"), ("卡卡西", "Kakashi")])
                c3 = random.choice([("旗木卡卡西", "Kakashi"), ("自来也", "Jiraiya"), ("香克斯", "Shanks"), ("白胡子", "Râu Trắng")])
                skill = random.choice([("写轮眼", "Sharingan"), ("轮回眼", "Rinnegan"), ("霸王色霸气", "Haki Bá Vương")])
                jutsu = random.choice([("螺旋丸", "Rasengan"), ("千鸟", "Chidori"), ("天照", "Amaterasu")])
                rank = random.choice([("火影", "Hokage"), ("海贼王", "Vua Hải Tặc")])
                place = random.choice([("木叶村", "Làng Lá"), ("伟大航路", "Đại Hải Trình")])
                
                zh_tmpl, vi_tmpl, style, prior = naruto_patterns[0]
                source_text = zh_tmpl.format(c1_zh=c1[0], c2_zh=c2[0], c3_zh=c3[0], skill_zh=skill[0], jutsu_zh=jutsu[0], rank_zh=rank[0], place_zh=place[0])
                target_text = vi_tmpl.format(c1_vi=c1[1], c2_vi=c2[1], c3_vi=c3[1], skill_vi=skill[1], jutsu_vi=jutsu[1], rank_vi=rank[1], place_vi=place[1])
                
                glossary = [g for g in [c1, c2, c3, skill, jutsu, rank, place] if g[0] in source_text]
            else:
                # Harry Potter / Marvel
                c1 = random.choice([("哈利·波特", "Harry Potter"), ("托尼·斯塔克", "Tony Stark"), ("赫敏·格兰杰", "Hermione Granger")])
                house = random.choice([("格兰芬多", "Gryffindor"), ("斯莱特林", "Slytherin"), ("神盾局", "S.H.I.E.L.D.")])
                spell = random.choice([("守护神咒", "Expecto Patronum"), ("阿瓦达索命", "Avada Kedavra"), ("掌心炮", "Repulsor Beam")])
                
                zh_tmpl, vi_tmpl, style, prior = hp_marvel_patterns[0]
                source_text = zh_tmpl.format(c1_zh=c1[0], house_zh=house[0], spell_zh=spell[0])
                target_text = vi_tmpl.format(c1_vi=c1[1], house_vi=house[1], spell_vi=spell[1])
                glossary = [g for g in [c1, house, spell] if g[0] in source_text]
                
            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt(style)},
                    {"role": "user", "content": format_user_prompt(source_text, prior, glossary)},
                    {"role": "assistant", "content": target_text}
                ],
                "metadata": {"group": "GROUP_B_FANFIC", "idx": i}
            }
            results.append(sample)
            
        return results

    # --- NHÓM C: TÂY PHƯƠNG HUYỄN TƯỞNG & SCI-FI (EN-VI) (13,000 MẪU) ---
    def generate_group_c_western_en_vi(self, count: int = 13000) -> List[Dict]:
        print(f"Generating Group C (Western Fantasy & Sci-Fi En-Vi): {count:,} samples...")
        results = []
        
        en_patterns = [
            (
                "\"My Lord {duke_en}, the vanguard has arrived at {forest_en},\" {knight_en} reported with a deep bow.\n\n"
                "{lord_en} drew {sword_en} from its scabbard, the holy blade humming with raw magical energy. \"Tell the {order_en} to stand ready. We advance upon the citadel at twilight.\"\n\n"
                "Standing atop the observation tower, the {mage_en} began chanting an incantation, weaving a massive {spell_en} to protect the legions.",
                
                "\"Thưa {duke_vi}, quân tiên phong đã tiến vào {forest_vi},\" {knight_vi} cúi mình thật sâu báo cáo.\n\n"
                "{lord_vi} rút {sword_vi} ra khỏi vỏ kiếm, thanh thánh kiếm ngân vang mang theo luồng ma lực thuần khiết chấn động. \"Truyền lệnh cho {order_vi} chuẩn bị sẵn sàng. Chúng ta sẽ tiến công tòa thành trì trước khi hoàng hôn buông xuống.\"\n\n"
                "Đứng trên đỉnh tháp quan sát, {mage_vi} bắt đầu ngâm tụng thần chú, dệt nên một đạo {spell_vi} khổng lồ bao bọc lấy các quân đoàn.",
                "Tây phương huyễn tưởng / Epic Fantasy",
                "Quân vương cùng các kỵ sĩ chuẩn bị cho trận công thành quyết định."
            )
        ]
        
        for i in range(count):
            lord = ("Arthur Pendragon", "Arthur Pendragon")
            duke = ("Grand Duke", "Đại Công Tước")
            knight = random.choice([("Roland", "Roland"), ("Lancelot", "Lancelot"), ("Gawain", "Gawain")])
            sword = ("Excalibur", "Thánh Kiếm Excalibur")
            order = ("Paladin order", "quân đoàn Thánh Kỵ Sĩ")
            mage = ("Archmage", "Đại Ma Đạo Sư")
            spell = random.choice([("Tier 9 Barrier", "Kết Giới Bậc 9"), ("Chain Lightning", "Liên Hoàn Thiểm Điện")])
            forest = random.choice([("the Forbidden Forest", "Rừng Cấm"), ("the Shadow Valley", "Thung Lũng Bóng Đêm")])
            
            tmpl_en, tmpl_vi, style, prior = en_patterns[0]
            source_text = tmpl_en.format(duke_en=duke[0], knight_en=knight[0], lord_en=lord[0], sword_en=sword[0], order_en=order[0], mage_en=mage[0], spell_en=spell[0], forest_en=forest[0])
            target_text = tmpl_vi.format(duke_vi=duke[1], knight_vi=knight[1], lord_vi=lord[1], sword_vi=sword[1], order_vi=order[1], mage_vi=mage[1], spell_vi=spell[1], forest_vi=forest[1])
            
            glossary = [
                ("Arthur Pendragon", "Arthur Pendragon"),
                ("Grand Duke", "Đại Công Tước"),
                ("Archmage", "Đại Ma Đạo Sư"),
                ("Paladin", "Thánh Kỵ Sĩ"),
                ("Excalibur", "Thánh Kiếm Excalibur")
            ]
            
            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt(style)},
                    {"role": "user", "content": format_user_prompt(source_text, prior, glossary, target_lang="vi")},
                    {"role": "assistant", "content": target_text}
                ],
                "metadata": {"group": "GROUP_C_WESTERN_EN_VI", "idx": i}
            }
            results.append(sample)
            
        return results

    # --- NHÓM D: ĐÔ THỊ, DỊ NĂNG & MẠT THẾ (5,000 MẪU) ---
    def generate_group_d_modern(self, count: int = 5000) -> List[Dict]:
        print(f"Generating Group D (Modern & Urban Powers): {count:,} samples...")
        results = []
        
        modern_patterns = [
            (
                "{p1_zh}站在{org_zh}的顶层落地窗前，俯瞰着整座灯火辉煌的繁华都市。\n\n"
                "“少爷，{org2_zh}的人刚才在暗处动手了，不过已经被我们的人全部解决。”身后的黑衣保镖恭敬汇报。\n\n"
                "{p1_zh}神色平静地摇晃着杯中的红酒，淡淡道：“跳梁小丑而已，传令下去，按原计划收网。”",
                
                "{p1_vi} đứng trước khung cửa sổ sát đất trên tầng cao nhất của {org_vi}, nhìn bao quát toàn bộ đô thị phồn hoa rực rỡ ánh đèn.\n\n"
                "“Thiếu gia, người của {org2_vi} vừa mới ra tay trong bóng tối, nhưng đều đã bị người của chúng ta giải quyết sạch sẽ.” Vệ sĩ áo đen phía sau cung kính báo cáo.\n\n"
                "{p1_vi} thần sắc bình thản khẽ lắc ly rượu vang đỏ trong tay, thản nhiên nói: “Chỉ là lũ hề nhảy nhót mà thôi, truyền lệnh xuống dưới, cứ theo kế hoạch ban đầu mà cất lưới.”",
                "Đô thị dị năng / Hào môn thế gia",
                "Cuộc đấu trí quyền lực ngầm giữa các tập đoàn tài phiệt trong đêm tối."
            )
        ]
        
        for i in range(count):
            p1 = random.choice([("江辰", "Giang Thần"), ("楚天", "Sở Thiên"), ("林峰", "Lâm Phong")])
            org = random.choice([("龙腾集团", "Tập đoàn Long Đằng"), ("盛世财阀", "Thịnh Thế Tài Phiệt")])
            org2 = random.choice([("暗夜会", "Hội Ám Dạ"), ("黑龙帮", "Hắc Long Bang")])
            
            zh_tmpl, vi_tmpl, style, prior = modern_patterns[0]
            source_text = zh_tmpl.format(p1_zh=p1[0], org_zh=org[0], org2_zh=org2[0])
            target_text = vi_tmpl.format(p1_vi=p1[1], org_vi=org[1], org2_vi=org2[1])
            glossary = [p1, org, org2]
            
            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt(style)},
                    {"role": "user", "content": format_user_prompt(source_text, prior, glossary)},
                    {"role": "assistant", "content": target_text}
                ],
                "metadata": {"group": "GROUP_D_MODERN", "idx": i}
            }
            results.append(sample)
            
        return results

    # --- NHÓM E: TRAU CHUỐT QUICKTRANSLATOR (2,500 MẪU) ---
    def generate_group_e_qt_polish(self, count: int = 2500) -> List[Dict]:
        print(f"Generating Group E (QT Polish & Inversion Repair): {count:,} samples...")
        results = []
        
        qt_pairs = [
            (
                "Lạc Ngôn đích trong mắt hiện lên một tia lạnh lẽo của ánh mắt, bên trong cơ thể của chân khí nhanh chóng lưu chuyển.\n\n"
                "Hắn một phát bắt được bảo hộ của người đích tay nải, không có chút nào do dự hướng phía sau núi phóng đi.",
                
                "Trong mắt Lạc Ngôn hiện lên một tia ánh mắt lạnh lẽo, chân khí bên trong cơ thể nhanh chóng lưu chuyển.\n\n"
                "Hắn chộp lấy tay nải của người được bảo hộ, không có chút nào do dự lập tức lao thẳng về phía sau núi."
            ),
            (
                "Đại trưởng lão đích sắc mặt trở nên dị thường khó coi, hai mắt của giữa tràn ngập sát ý nồng nặc.\n\n"
                "Cái này một gian cổ phác lại ngắn gọn đích trong phòng, không khí trong nháy mắt ngưng đọng lại.",
                
                "Sắc mặt Đại trưởng lão trở nên dị thường khó coi, trong đôi mắt tràn ngập sát ý nồng nặc.\n\n"
                "Bên trong căn phòng cổ kính mà đơn sơ này, không khí trong nháy mắt ngưng đọng lại."
            )
        ]
        
        for i in range(count):
            qt_in, vi_out = random.choice(qt_pairs)
            style = "Biên tập trau chuốt văn phong truyện Việt hóa"
            prior = "Sửa lỗi đảo ngữ cụm danh từ 'của' và loại bỏ từ ngữ Hán Việt thô ráp từ QuickTranslator."
            
            user_msg = (
                f"[Prior context, do NOT translate]:\n{prior}\n\n"
                "Trau chuốt đoạn văn dịch thô ráp sau đây sang tiếng Việt tự nhiên, đúng ngữ pháp, giữ đúng số đoạn văn:\n\n"
                f"{qt_in}"
            )
            
            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt(style)},
                    {"role": "user", "content": user_msg},
                    {"role": "assistant", "content": vi_out}
                ],
                "metadata": {"group": "GROUP_E_QT_POLISH", "idx": i}
            }
            results.append(sample)
            
        return results

    # --- NHÓM F: STORY MEMORY STRICT JSON (2,500 MẪU) ---
    def generate_group_f_story_json(self, count: int = 2500) -> List[Dict]:
        print(f"Generating Group F (Story Memory Strict JSON): {count:,} samples...")
        results = []
        
        for i in range(count):
            p1 = random.choice(ZH_NAMES_ANCIENT)
            p2 = random.choice([p for p in ZH_NAMES_ANCIENT if p != p1])
            sect = random.choice(SECTS_ANCIENT)
            realm = random.choice(REALMS_ANCIENT)
            
            story_context = f"{p1[1]} tại {sect[1]} khổ tu nhiều năm, dưới sự chỉ điểm tận tình của {p2[1]}, rốt cuộc đã thành công đột phá lên {realm[1]}."
            
            target_json = {
                "timeline": [
                    {
                        "chapterIndex": i % 100 + 1,
                        "eventSummary": f"{p1[1]} đột phá {realm[1]} tại {sect[1]}",
                        "impactLevel": "HIGH"
                    }
                ],
                "entities": [
                    {"name": p1[1], "category": "CHARACTER", "realm": realm[1], "faction": sect[1]},
                    {"name": p2[1], "category": "CHARACTER", "role": "Tiền bối / Sư phụ", "faction": sect[1]}
                ],
                "relationships": [
                    {"source": p1[1], "target": p2[1], "relation": "MASTER_DISCIPLE"}
                ]
            }
            
            user_msg = (
                "Dựa vào đoạn văn sau, hãy trích xuất dòng thời gian (Timeline), thực thể (Entities) và mối quan hệ (Relationships) "
                "dưới định dạng JSON nghiêm ngặt, không thêm bất kỳ văn bản giải thích nào khác:\n\n"
                f"{story_context}"
            )
            
            sample = {
                "messages": [
                    {
                        "role": "system",
                        "content": "You are a professional literary knowledge extraction engine. Output strictly valid JSON matching Room DB schema."
                    },
                    {"role": "user", "content": user_msg},
                    {"role": "assistant", "content": json.dumps(target_json, ensure_ascii=False, indent=2)}
                ],
                "metadata": {"group": "GROUP_F_STORY_JSON", "idx": i}
            }
            results.append(sample)
            
        return results


# ==============================================================================
# 4. MAIN EXECUTOR & DATASET SPLITTER
# ==============================================================================

def main():
    print("=" * 70)
    print("KHỞI TẠO BỘ DỮ LIỆU MULTI-TASK STORY SFT 50.000 MẪU (PHASE 02)")
    print("=" * 70)
    
    gen = DatasetGenerator()
    
    samples_a = gen.generate_group_a_xianxia(20000)
    samples_b = gen.generate_group_b_fanfic(7000)
    samples_c = gen.generate_group_c_western_en_vi(13000)
    samples_d = gen.generate_group_d_modern(5000)
    samples_e = gen.generate_group_e_qt_polish(2500)
    samples_f = gen.generate_group_f_story_json(2500)
    
    all_samples = samples_a + samples_b + samples_c + samples_d + samples_e + samples_f
    print(f"\nTổng số mẫu đã sinh: {len(all_samples):,}")
    
    # Shuffle toàn bộ dataset
    random.shuffle(all_samples)
    
    # Chia tập train (95%) và val (5%)
    split_idx = int(len(all_samples) * 0.95)
    train_samples = all_samples[:split_idx]
    val_samples = all_samples[split_idx:]
    
    output_dir = os.path.join("data", "sft")
    os.makedirs(output_dir, exist_ok=True)
    
    train_path = os.path.join(output_dir, "train_story_sft_50k.jsonl")
    val_path = os.path.join(output_dir, "val_story_sft_50k.jsonl")
    sample_preview_path = os.path.join(output_dir, "sample_preview_50k.json")
    
    print(f"Ghi tập Train ({len(train_samples):,} mẫu) -> {train_path}...")
    with open(train_path, "w", encoding="utf-8") as f:
        for s in train_samples:
            f.write(json.dumps(s, ensure_ascii=False) + "\n")
            
    print(f"Ghi tập Val ({len(val_samples):,} mẫu) -> {val_path}...")
    with open(val_path, "w", encoding="utf-8") as f:
        for s in val_samples:
            f.write(json.dumps(s, ensure_ascii=False) + "\n")
            
    print(f"Ghi tệp Preview (10 mẫu) -> {sample_preview_path}...")
    with open(sample_preview_path, "w", encoding="utf-8") as f:
        json.dump(all_samples[:10], f, ensure_ascii=False, indent=2)
        
    print("\n" + "=" * 70)
    print("HOÀN TẤT SINH DỮ LIỆU SFT 50.000 MẪU!")
    print(f"- Tập Train: {train_path} ({os.path.getsize(train_path) / (1024*1024):.2f} MB)")
    print(f"- Tập Val:   {val_path} ({os.path.getsize(val_path) / (1024*1024):.2f} MB)")
    print("=" * 70)

if __name__ == "__main__":
    main()
