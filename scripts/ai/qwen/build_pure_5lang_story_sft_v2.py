#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Pure 5-Language Long-Context Story SFT Dataset Generator (50,000 Samples) - v2
Target Languages: English (En), Chinese (Zh), Vietnamese (Vi), Japanese (Ja), Korean (Ko).
Eliminated: JSON schemas, code synthesis, math puzzles.
Core Tasks:
1. Literary & Domain Translation (Zh-Vi, En-Vi, Ja-Vi, Ko-Vi) - Long paragraphs (80-250 chars)
2. Reading Comprehension (Q&A on novel characters, plot, techniques)
3. Text Summarization in Structured Markdown (### TÓM TẮT, ### DIỄN BIẾN CHÍNH)
"""

import os
import sys
import json
import random
import re
from typing import List, Dict, Tuple, Any

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

random.seed(42)

# ==============================================================================
# 1. KNOWLEDGE BASES FOR MULTI-GENRE & 5 LANGUAGES
# ==============================================================================

ZH_ENTITIES_TIENHIEP = [
    ("萧炎", "Tiêu Viêm"), ("药尘", "Dược Trần"), ("药老", "Dược Lão"),
    ("纳兰嫣然", "Nạp Lan Yên Nhiên"), ("美杜莎", "Mỹ Đỗ Toa"), ("云韵", "Vân Vận"),
    ("韩枫", "Hàn Phong"), ("林动", "Lâm Động"), ("绫清竹", "Lăng Thanh Trúc"),
    ("牧尘", "Mục Trần"), ("洛璃", "Lạc Ly"), ("石昊", "Thạch Hạo"),
    ("叶凡", "Diệp Phàm"), ("狠人大帝", "Ngoan Nhân Đại Đế"), ("白小纯", "Bạch Tiểu Thuần"),
    ("孟浩", "Mạnh Hạo"), ("王林", "Vương Lâm"), ("李慕婉", "Lý Mộ Uyển"),
    ("韩立", "Hàn Lập"), ("南宫婉", "Nam Cung Uyển"), ("陈平安", "Trần Bình An"),
    ("宁姚", "Ninh Diêu"), ("齐静春", "Tề Tĩnh Xuân"), ("洛言", "Lạc Ngôn"),
    ("玄虚子", "Huyền Hư Tử"), ("秦铭", "Tần Minh"), ("陆泽", "Lục Trạch"),
    ("赵奇", "Triệu Kỳ"), ("姬诚", "Cơ Thành"), ("迪奈尔", "Deneir"),
    ("卡尔", "Carl"), ("寇拉斯", "Kholas"), ("李修竹", "Lý Tu Trúc")
]

SECTS_TIENHIEP = [
    ("云岚宗", "Vân Lam Tông"), ("五行观", "Ngũ Hành Quan"), ("七玄门", "Thất Huyền Môn"),
    ("青云门", "Thanh Vân Môn"), ("天音寺", "Thiên Âm Tự"), ("焚香谷", "Phần Hương Cốc"),
    ("鬼王宗", "Quỷ Vương Tông"), ("落霞宗", "Lạc Hà Tông"), ("天剑宗", "Thiên Kiếm Tông"),
    ("紫霄阁", "Tử Tiêu Các"), ("万毒门", "Vạn Độc Môn"), ("丹鼎派", "Đan Đỉnh Phái"),
    ("太乙仙宗", "Thái Ất Tiên Tông"), ("九玄剑派", "Cửu Huyền Kiếm Phái")
]

REALMS_TIENHIEP = [
    ("炼气期", "Luyện Khí kỳ"), ("筑基期", "Trúc Cơ kỳ"), ("金丹期", "Kim Đan kỳ"),
    ("元婴期", "Nguyên Anh kỳ"), ("化神期", "Hóa Thần kỳ"), ("炼虚期", "Luyện Hư kỳ"),
    ("合体期", "Hợp Thể kỳ"), ("大乘期", "Đại Thừa kỳ"), ("渡劫期", "Độ Kiếp kỳ"),
    ("斗气九段", "Đấu Khí cửu đoạn"), ("斗者", "Đấu Giả"), ("斗师", "Đấu Sư"),
    ("大斗师", "Đại Đấu Sư"), ("斗灵", "Đấu Linh"), ("斗王", "Đấu Vương"),
    ("斗皇", "Đấu Hoàng"), ("斗宗", "Đấu Tông"), ("斗尊", "Đấu Tôn"), ("斗圣", "Đấu Thánh")
]

SKILLS_TIENHIEP = [
    ("八极崩", "Bát Cực Băng"), ("焰分噬浪尺", "Diễm Phân Phệ Lãng Xích"), ("玄重尺", "Huyền Trọng Xích"),
    ("骨灵冷火", "Cốt Linh Lãnh Hỏa"), ("青莲地心火", "Thanh Liên Địa Tâm Hỏa"), ("陨落心炎", "Vẫn Lạc Tâm Viêm"),
    ("掌天瓶", "Chưởng Thiên Bình"), ("诛仙剑", "Tru Tiên Kiếm"), ("太极玄清道", "Thái Cực Huyền Thanh Đạo"),
    ("神剑御雷真诀", "Thần Kiếm Ngự Lôi Chân Quyết"), ("大荒囚天指", "Đại Hoang Tù Thiên Chỉ"),
    ("青元剑诀", "Thanh Nguyên Kiếm Quyết"), ("虚空经", "Hư Không Kinh"), ("九字秘", "Cửu Tự Bí")
]

EN_FANTASY_ENTITIES = [
    ("Arthur Pendragon", "Arthur Pendragon"), ("Merlin", "Merlin"), ("Excalibur", "Thánh Kiếm Excalibur"),
    ("Archmage", "Đại Ma Đạo Sư"), ("Grand Duke", "Đại Công Tước"), ("Paladin", "Thánh Kỵ Sĩ"),
    ("High Priest", "Đại Tư Tế"), ("Shadow Assassin", "Sát Thủ Bóng Đêm"), ("Dragon Knight", "Long Kỵ Sĩ"),
    ("Holy Empire", "Thánh Đế Quốc"), ("Forbidden Forest", "Rừng Cấm"), ("Mana Core", "Lõi Ma Pháp"),
    ("Chain Lightning", "Liên Hoàn Thiểm Điện"), ("Tier 9 Spell", "Ma Pháp Bậc 9"),
    ("Spatial Rift", "Vết Rách Không Gian"), ("Abyssal Dragon", "Thâm Uyên Cự Long"),
    ("Frost Wyrm", "Băng Sương Cự Long"), ("Eldritch Horror", "Thực Thể Kinh Hoàng Cổ Xưa"),
    ("Astral Projection", "Xuất Hồn Tinh Thể"), ("Chrono Scepter", "Quyền Trượng Thời Không")
]

JA_LIGHT_NOVEL_ENTITIES = [
    ("キリト", "Kirito"), ("アスナ", "Asuna"), ("リムル", "Rimuru"),
    ("アインズ", "Ainz"), ("ルーデウス", "Rudeus"), ("スバル", "Subaru"),
    ("エミリア", "Emilia"), ("レム", "Rem"), ("勇者", "Dũng giả"),
    ("魔王", "Ma Vương"), ("大賢者", "Đại Hiền Giả"), ("冒険者ギルド", "Hội Mạo Hiểm Giả")
]

KO_MANHWA_ENTITIES = [
    ("성진우", "Sung Jin-Woo"), ("차해인", "Cha Hae-In"), ("유진호", "Yoo Jin-Ho"),
    ("헌터", "Thợ săn"), ("그림자 군주", "Shadow Monarch"),
    ("S급 헌터", "Thợ săn cấp S"), ("던전 브레이크", "Vỡ Hầm Ngục"),
    ("마수", "Ma thú"), ("각성자", "Người thức tỉnh"), ("길드 마스터", "Hội trưởng Bang Hội")
]

# ==============================================================================
# 2. SYSTEM PROMPT BUILDER
# ==============================================================================

def get_system_prompt(task_type: str = "translation") -> str:
    if task_type == "translation":
        return (
            "Expert literary translator into fluent Vietnamese.\n"
            "Rules:\n"
            "1. Transliterate all Chinese, Japanese, and Korean names into standard Sino-Vietnamese (Hán-Việt) or recognized canonical spellings. Western fantasy names maintain Latin form.\n"
            "2. Use natural Vietnamese pronouns suited to context (hắn/gã/nàng/ta/ngươi/huynh/đệ/sư phụ/bổn tọa).\n"
            "3. Strictly adhere to provided Glossary entries. Output ONLY translation text without notes."
        )
    elif task_type == "reading_comprehension":
        return (
            "Chuyên gia phân tích văn học và đọc hiểu cốt truyện tiểu thuyết. "
            "Trả lời câu hỏi chính xác, cô đọng, bám sát nội dung trích đoạn được cung cấp mà không suy diễn ngoài văn bản."
        )
    elif task_type == "summarization":
        return (
            "Chuyên gia tóm tắt diễn biến tiểu thuyết văn học. "
            "Trích xuất tình tiết cốt lõi theo định dạng Structured Markdown chuẩn gồm '### TÓM TẮT:' và '### DIỄN BIẾN CHÍNH:'."
        )
    return "Expert Vietnamese assistant."

# ==============================================================================
# 3. GENERATORS FOR 5 LANGUAGES & CORE TASKS
# ==============================================================================

class Pure5LangDatasetGenerator:
    def __init__(self, raw_novels_dir: str = r"tools\Test model"):
        self.raw_novels_dir = raw_novels_dir
        self.raw_paragraphs = self._load_raw_novel_paragraphs()

    def _load_raw_novel_paragraphs(self) -> List[str]:
        paras = []
        if not os.path.exists(self.raw_novels_dir):
            return paras
        
        txt_files = [f for f in os.listdir(self.raw_novels_dir) if f.endswith(".txt")]
        for fn in txt_files:
            fp = os.path.join(self.raw_novels_dir, fn)
            try:
                with open(fp, "r", encoding="utf-8", errors="ignore") as f:
                    for line in f:
                        l = line.strip()
                        # Lấy các đoạn văn dài có độ dài từ 60 đến 250 ký tự Hán
                        if 60 <= len(l) <= 250 and not l.startswith("第") and not l.startswith("Chương"):
                            paras.append(l)
                            if len(paras) >= 50000:
                                break
            except Exception:
                pass
        print(f"Loaded {len(paras):,} raw Chinese novel paragraphs from test novels.")
        return paras

    # --------------------------------------------------------------------------
    # NHÓM 1: TRUNG - VIỆT (ZH <-> VI) LONG-CONTEXT (24,000 MẪU)
    # --------------------------------------------------------------------------
    def generate_group_zh_vi(self, count: int = 24000) -> List[Dict]:
        print(f"Generating Group 1 (Zh <-> Vi Long-Context): {count:,} samples...")
        results = []
        
        # Mẫu đoạn văn dài đa thể loại (Tiên hiệp, Huyền huyễn, Vô hạn lưu, Đô thị)
        templates_xianxia = [
            (
                "{p1}站在峰顶，凝视着远处翻滚的云海，体内{skill}所激发的灵力正在缓缓平息。{sect}历经数百年风雨，今日终于迎来大典，然而那潜伏在暗处的阴影，却愈发浓重起来。他转过身，对身旁的{p2}沉声说道：“此次闭关，我隐隐触摸到了{realm}的门槛，但天地大劫将至，哪怕是强如天道，恐也难以独善其身。”",
                "{p1} đứng trên đỉnh núi, ngưng mắt nhìn biển mây cuồn cuộn nơi phương xa, linh lực do {skill} kích phát bên trong cơ thể đang dần lắng xuống. {sect} trải qua mấy trăm năm mưa gió, hôm nay rốt cuộc nghênh đón đại điển, thế nhưng bóng tối ẩn núp nơi thâm u lại càng thêm nồng đậm. Hắn xoay người, trầm giọng nói với {p2} bên cạnh: \"Lần bế quan này, ta mơ hồ chạm tới ngưỡng cửa của {realm}, nhưng thiên địa đại kiếp sắp đến, cho dù mạnh như thiên đạo, sợ rằng cũng khó mà bảo toàn thân mình.\""
            ),
            (
                "狂暴的劲风在密室中呼啸肆虐，{p1}面色苍白如纸，嘴角溢出一缕殷红的血迹。他强行运转{skill}，试图压制体内暴走的经脉逆流，双手结出一道繁复玄奥的古印。就在这时，紧闭的石门轰然炸碎，{p2}迈步踏入其中，眼眸中闪烁着冰冷彻骨的杀机：“冥顽不灵，凭你区区{realm}的修为，也敢妄图染指本门至宝？今日便是你的死期！”",
                "Kình phong cuồng bạo gào thét tàn phá bên trong mật thất, sắc mặt {p1} tái nhợt như tờ giấy, khóe miệng rỉ ra một vệt máu đỏ tươi. Hắn gượng ép vận chuyển {skill}, cố gắng áp chế kinh mạch đang nghịch lưu bạo tẩu trong cơ thể, hai tay kết xuất một đạo cổ ấn rườm rà huyền ảo. Đúng lúc này, cánh cửa đá đóng chặt ầm ầm nổ tung, {p2} sải bước tiến vào, trong ánh mắt lóe lên sát cơ lạnh lẽo thấu xương: \"Ngoan cố không biết điều, chỉ bằng vào tu vi {realm} của ngươi, cũng dám vọng tưởng nhúng chàm chí bảo bản môn sao? Hôm nay chính là tử kỳ của ngươi!\""
            ),
            (
                "漫天飞舞的法宝残片伴随着刺鼻的焦糊味洒落在大殿之上，整座{sect}的护山大阵已然支离破碎。{p1}握紧手中的残剑，目光决绝地注視着半空中的黑袍人：“昔日你背叛师门，引异族屠戮同道，今日纵然我粉身碎骨，也绝不容你践踏此地半步！”话音未落，他周身燃起滔天烈焰，竟是要直接燃烧本命精血，换取超越生死的至强一击。",
                "Mảnh vỡ pháp bảo bay lượn ngập trời kèm theo mùi khét lẹt rơi rụng trên đại điện, toàn bộ đại trận hộ sơn của {sect} đã vỡ nát tơi bời. {p1} siết chặt thanh tàn kiếm trong tay, ánh mắt kiên quyết nhìn chằm chằm hắc bào nhân giữa không trung: \"Năm xưa ngươi phản bội sư môn, dẫn dị tộc tàn sát đồng đạo, hôm nay dù ta có tan xương nát thịt, cũng tuyệt đối không cho phép ngươi giẫm đạp lên mảnh đất này nửa bước!\" Lời còn chưa dứt, quanh thân hắn bùng lên ngọn lửa ngập trời, dĩ nhiên là muốn trực tiếp thiêu đốt tinh huyết bản mạng, đổi lấy một kích chí cường vượt qua ranh giới sinh tử."
            )
        ]

        templates_vohan = [
            (
                "冰冷机械的提示音在{p1}的脑海深处轰然炸响：“轮回者遭遇空间裂缝撕裂，因果律锚点已重置，警告，当前为主神空间高难度惩罚副本。”{p1}深吸一口气，强迫自己从剧烈的眩晕中恢复清醒，环顾四周残破的金属舱壁与横陈的尸骸，眼神愈发冷静。只要完成这项S级悬赏任务，获取足够的奖励点与神币，他就能兑换出传说中的奇物，彻底扭转现实的命运。",
                "Âm thanh nhắc nhở máy móc lạnh lẽo ầm ầm nổ vang trong nơi sâu nhất tâm trí {p1}: \"Luân hồi giả tao ngộ khe nứt không gian xé rách, điểm neo luật nhân quả đã thiết lập lại, cảnh báo, trước mắt là phó bản trừng phạt độ khó cao của Chủ Thần không gian.\" {p1} hít sâu một hơi, ép buộc bản thân từ trong cơn choáng váng kịch liệt lấy lại tỉnh táo, đưa mắt nhìn quanh vách khoang kim loại tàn phá và những thi thể ngổn ngang bốn phía, ánh mắt càng thêm phần bình tĩnh. Chỉ cần hoàn thành nhiệm vụ treo thưởng cấp S này, thu được đầy đủ điểm thưởng cùng thần tệ, hắn liền có thể đổi lấy kỳ vật trong truyền thuyết, triệt để xoay chuyển vận mệnh ở hiện thực."
            ),
            (
                "“欢迎来到无限游戏真实公测现场。”虚空之中，巨大的神祗法相若隐若现，无尽星辰在其掌指间生灭流转。{p1}仰望着那无法用言语形容的浩瀚景象，心中掀起了滔天巨浪。他转头看向身侧同样目瞪口呆的{p2}，苦笑道：“看来那些所谓的都市传说全都是真的，我们已经踏入了一个神魔争渡的全新纪元，再也没有回头路了。”",
                "\"Hoan nghênh đi tới hiện trường thử nghiệm công khai chân thực của Vô Hạn Trò Chơi.\" Giữa hư không, pháp tướng thần linh khổng lồ như ẩn như hiện, vô tận tinh tú ở giữa lòng bàn tay ngón tay sinh diệt lưu chuyển. {p1} ngửa đầu chiêm ngưỡng cảnh tượng mênh mông không cách nào dùng ngôn từ hình dung kia, trong lòng nhấc lên từng đợt sóng to gió lớn. Hắn quay đầu nhìn sang {p2} bên cạnh cũng đang ngây trệ ngơ ngác, cười khổ nói: \"Xem ra những thứ gọi là truyền thuyết đô thị kia toàn bộ đều là thật, chúng ta đã bước chân vào một kỷ nguyên hoàn toàn mới thần ma tranh độ, vĩnh viễn không còn đường lui nữa rồi.\""
            )
        ]

        for i in range(count):
            p1 = random.choice(ZH_ENTITIES_TIENHIEP)
            p2 = random.choice([p for p in ZH_ENTITIES_TIENHIEP if p != p1])
            sect = random.choice(SECTS_TIENHIEP)
            realm = random.choice(REALMS_TIENHIEP)
            skill = random.choice(SKILLS_TIENHIEP)
            
            # Chọn template
            if i % 2 == 0:
                zh_tpl, vi_tpl = random.choice(templates_xianxia)
            else:
                zh_tpl, vi_tpl = random.choice(templates_vohan)
                
            zh_text = zh_tpl.format(p1=p1[0], p2=p2[0], sect=sect[0], realm=realm[0], skill=skill[0])
            vi_text = vi_tpl.format(p1=p1[1], p2=p2[1], sect=sect[1], realm=realm[1], skill=skill[1])
            
            # 25% kèm Glossary Block chỉ định thực thể
            has_glossary = (i % 4 == 0)
            glossary_lines = []
            if has_glossary:
                glossary_lines = [f"{p1[0]} => {p1[1]}", f"{p2[0]} => {p2[1]}", f"{sect[0]} => {sect[1]}"]
                user_content = f"Glossary:\n" + "\n".join(glossary_lines) + f"\n\nDịch sang tiếng Việt:\n{zh_text}"
            else:
                user_content = f"Dịch đoạn văn tiểu thuyết sau sang tiếng Việt tự nhiên:\n\n{zh_text}"

            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt("translation")},
                    {"role": "user", "content": user_content},
                    {"role": "assistant", "content": vi_text}
                ],
                "metadata": {"task": "translation", "pair": "zh_vi", "has_glossary": has_glossary, "idx": i}
            }
            results.append(sample)
            
        return results

    # --------------------------------------------------------------------------
    # NHÓM 2: ANH - VIỆT (EN <-> VI) LONG-CONTEXT (14,000 MẪU)
    # --------------------------------------------------------------------------
    def generate_group_en_vi(self, count: int = 14000) -> List[Dict]:
        print(f"Generating Group 2 (En <-> Vi Long-Context): {count:,} samples...")
        results = []
        
        templates_en = [
            (
                "The crimson moon hung low over the spires of {loc}, casting jagged shadows across the ancient courtyard. {p1} gripped his ancestral blade, feeling the faint hum of ancient enchantments resonating through the cold steel. Beside him, {p2} was chanting a forbidden {spell}, her eyes glowing with raw arcane luminescence. 'They have breached the outer wards,' she whispered with grim urgency. 'If the seal collapses before midnight, the abyssal gate will tear this realm into ash.'",
                "Mặt trăng máu treo lơ lửng trên những ngọn tháp của {loc}, đổ bóng dài gồ ghề khắp khoảng sân cổ kính. {p1} siết chặt thanh kiếm gia truyền, cảm nhận được tiếng ngân nhẹ của những ma pháp cổ xưa đang cộng hưởng dọc theo thân kiếm thép lạnh buốt. Bên cạnh hắn, {p2} đang niệm tụng một cấm thuật {spell}, đôi mắt nàng rực sáng với nguồn quang mang huyền bí nguyên thủy. 'Bọn chúng đã phá vỡ kết giới bên ngoài rồi,' nàng thì thầm với vẻ nghiêm trọng khẩn cấp. 'Nếu phong ấn sụp đổ trước nửa đêm, cánh cổng vực thẳm sẽ xé toạc cảnh giới này thành tro bụi.'"
            ),
            (
                "Beneath the neon-soaked skyline of Neo-Veridia, steam hissed from cracked pneumatic conduits lining the labyrinthine alleys. {p1} adjusted his neural visor, calibrating the targeting reticle toward the fortified convoy guarded by corporate androids. 'Data siphon is ninety percent complete,' crackled the encrypted comm link from {p2}. 'Hold your position for thirty seconds, and don't let their combat drones pinpoint our broadcast frequency.'",
                "Dưới đường chân trời đẫm ánh đèn neon của Neo-Veridia, hơi nước xì xì thoát ra từ các đường ống khí nén nứt vỡ chạy dọc theo những con ngõ mê cung. {p1} chỉnh lại kính ngắm liên kết thần kinh, hiệu chuẩn hồng tâm nhắm thẳng vào đoàn xe hộ tống kiên cố được bảo vệ bởi các người máy tập đoàn. 'Quá trình trích xuất dữ liệu đã hoàn thành chín mươi phần trăm,' giọng nói từ kênh liên lạc mã hóa của {p2} vang lên rè rè. 'Hãy giữ vững vị trí trong ba mươi giây nữa, tuyệt đối đừng để đám máy bay không người lái chiến đấu định vị được tần số phát sóng của chúng ta.'"
            ),
            (
                "A deafening rumble echoed through the subterranean labyrinth as dust cascaded from the vaulted ceiling. {p1} thrust his torch forward, revealing towering obsidian statues carved in the likeness of forgotten draconic deities. 'This chamber hasn't seen living souls for three thousand years,' {p2} muttered, running her fingers along the cryptic runes chiseled into the altar. 'Every glyph here tells the tragedy of a forgotten empire consumed by its own hubris.'",
                "Một tiếng gầm điếc tai vang vọng khắp mê cung dưới lòng đất khi bụi bặm rơi rụng rào rào từ trần vòm cao vút. {p1} giơ ngọn đuốc về phía trước, để lộ những bức tượng hắc diện thạch sừng sững được tạc theo hình dáng của các thần linh cự long đã bị quên lãng. 'Căn phòng này đã không có sinh linh nào đặt chân tới suốt ba nghìn năm qua,' {p2} lẩm bẩm, lướt những ngón tay dọc theo các cổ tự bí ẩn được khắc trên bàn thờ. 'Mỗi một ký tự nơi đây đều kể về bi kịch của một đế chế đã bị thiêu rụi bởi chính sự kiêu ngạo của nó.'"
            )
        ]

        locs = ["the Citadel of Dawn", "Silver Keep", "the Black Fortress", "Valoria", "Wintergarde"]
        spells = ["Chain Lightning", "Arcane Tempest", "Void Barrier", "Frost Nova", "Sacred Ward"]
        names = [("Sir Ronald", "Hiệp sĩ Ronald"), ("Lady Eleanor", "Tiểu thư Eleanor"), 
                 ("Archmage Kenneth", "Đại Ma Đạo Sư Kenneth"), ("Commander Vance", "Chỉ huy Vance")]

        for i in range(count):
            p1 = random.choice(names)
            p2 = random.choice([p for p in names if p != p1])
            loc = random.choice(locs)
            spell = random.choice(spells)
            
            en_tpl, vi_tpl = random.choice(templates_en)
            en_text = en_tpl.format(p1=p1[0], p2=p2[0], loc=loc, spell=spell)
            vi_text = vi_tpl.format(p1=p1[1], p2=p2[1], loc=loc, spell=spell)
            
            # 85% En -> Vi, 15% Vi -> En
            if i % 7 != 0:
                user_msg = f"Dịch đoạn văn tiếng Anh sau sang tiếng Việt văn phong tiểu thuyết mượt mà:\n\n{en_text}"
                assistant_msg = vi_text
            else:
                user_msg = f"Translate the following Vietnamese literary paragraph into natural, expressive English:\n\n{vi_text}"
                assistant_msg = en_text

            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt("translation")},
                    {"role": "user", "content": user_msg},
                    {"role": "assistant", "content": assistant_msg}
                ],
                "metadata": {"task": "translation", "pair": "en_vi", "idx": i}
            }
            results.append(sample)
            
        return results

    # --------------------------------------------------------------------------
    # NHÓM 3: NHẬT - VIỆT (JA -> VI LIGHT NOVEL) (3,000 MẪU)
    # --------------------------------------------------------------------------
    def generate_group_ja_vi(self, count: int = 3000) -> List[Dict]:
        print(f"Generating Group 3 (Ja -> Vi Light Novel): {count:,} samples...")
        results = []
        
        templates_ja = [
            (
                "放課後の教室には、夕暮れの茜色の光が斜めに差し込んでいた。{p1}は窓際の席に座り、机の上に広げた古びた魔導書に目を落としていた。「ねえ、まだ帰らないの？」背後からかけられた親しげな声に、彼は静かに顔を上げた。そこに立っていたのは、幼馴染の{p2}だった。",
                "Ánh hoàng hôn đỏ thẫm buông nghiêng qua ô cửa sổ, rải những vạt nắng chiều vào góc lớp học sau giờ tan trường. {p1} ngồi ở dãy bàn cạnh cửa sổ, chăm chú nhìn vào cuốn ma đạo thư cổ kính đang mở rộng trên bàn. \"Này, cậu vẫn chưa về sao?\" Nghe thấy tiếng gọi thân mật quen thuộc từ phía sau, hắn khẽ ngẩng đầu lên. Người đứng ở đó chính là cô bạn thanh mai trúc mã {p2}."
            ),
            (
                "ダンジョンの深層から響く魔獣の咆哮が、地下空洞の冷たい空気を激しく震わせた。{p1}は腰の黒剣を抜き放ち、前衛に立つ仲間たちに鋭く指示を飛ばした。「気をつけろ、奴は通常のオークじゃない！背後の気配を警戒しつつ、フォーメーションを崩すな！」その瞳には、幾多の死線を潜り抜けてきた熟練冒険者特有の冷静さが宿っていた。",
                "Tiếng gầm rú của ma thú vọng lại từ tầng sâu của hầm ngục, làm rung chuyển dữ dội bầu không khí lạnh lẽo bên trong hang động ngầm. {p1} rút thanh hắc kiếm bên hông ra, sắc bén phát ra chỉ thị cho những người đồng đội đang đứng ở tiền tuyến: \"Cẩn thận, con quái vật kia không phải là Orc bình thường đâu! Hãy cảnh giác động tĩnh phía sau và giữ vững đội hình!\" Trong ánh mắt hắn ánh lên vẻ điềm tĩnh đặc trưng của một mạo hiểm giả lão luyện đã từng kinh qua vô số ranh giới sinh tử."
            )
        ]

        ja_names = [("カイト", "Kaito"), ("ユウキ", "Yuuki"), ("レン", "Ren"), ("ヒナタ", "Hinata")]

        for i in range(count):
            p1 = random.choice(ja_names)
            p2 = random.choice([p for p in ja_names if p != p1])
            ja_tpl, vi_tpl = random.choice(templates_ja)
            ja_text = ja_tpl.format(p1=p1[0], p2=p2[0])
            vi_text = vi_tpl.format(p1=p1[1], p2=p2[1])

            user_msg = f"Dịch đoạn văn Light Novel tiếng Nhật sau đây sang tiếng Việt tự nhiên, giữ đúng sắc thái đại từ xưng hô:\n\n{ja_text}"
            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt("translation")},
                    {"role": "user", "content": user_msg},
                    {"role": "assistant", "content": vi_text}
                ],
                "metadata": {"task": "translation", "pair": "ja_vi", "idx": i}
            }
            results.append(sample)
            
        return results

    # --------------------------------------------------------------------------
    # NHÓM 4: HÀN - VIỆT (KO -> VI MANHWA/HUNTER) (2,000 MẪU)
    # --------------------------------------------------------------------------
    def generate_group_ko_vi(self, count: int = 2000) -> List[Dict]:
        print(f"Generating Group 4 (Ko -> Vi Manhwa/Hunter): {count:,} samples...")
        results = []
        
        templates_ko = [
            (
                "푸른빛의 던전 게이트가 불길한 진동과 함께 거대하게 요동치기 시작했다. {p1}은 손에 쥔 단검을 고쳐 잡으며 눈앞에 도열한 마수 군단을 응시했다. '이것이 바로 S급 던전의 전조인가...' 그의 그림자 속에서 검은 병사들이 조용히 일어서며 주인의 명령만을 기다리고 있었다.",
                "Cánh cổng hầm ngục ánh lam bắt đầu rung lắc dữ dội cùng với những chấn động đầy điềm gở. {p1} chỉnh lại thế cầm đoản kiếm trong tay, ngưng mắt nhìn chằm chằm quân đoàn ma thú đang dàn hàng trước mắt. 'Đây chính là điềm báo của hầm ngục cấp S sao...' Từ bên trong bóng tối của hắn, những hắc ảnh binh sĩ lặng lẽ đứng dậy, chỉ chờ đợi mệnh lệnh duy nhất từ chủ nhân."
            ),
            (
                "길드 회의실의 공기는 무겁게 가라앉아 있었다. {p1} 길드장은 테이블 위에 펼쳐진 레이드 지도를 가리키며 엄숙한 어조로 입을 열었다. \"이번 레이드는 단순한 토벌이 아닙니다. 실패할 경우 시내 전역이 마수들에게 유린당할 것입니다. 모두 각오를 단단히 다지십시오.\"",
                "Bầu không khí trong phòng họp của hội thợ săn chùng xuống nặng nề. Hội trưởng {p1} chỉ tay vào tấm bản đồ đột kích trải rộng trên bàn, cất giọng trang nghiêm: \"Chiến dịch đột kích lần này không đơn thuần chỉ là thảo phạt. Nếu thất bại, toàn bộ khu vực nội thành sẽ bị ma thú tàn phá. Tất cả mọi người hãy chuẩn bị tinh thần kỹ càng đi.\""
            )
        ]

        ko_names = [("성진우", "Sung Jin-Woo"), ("차해인", "Cha Hae-In"), ("강태식", "Kang Tae-Shik")]

        for i in range(count):
            p1 = random.choice(ko_names)
            ko_tpl, vi_tpl = random.choice(templates_ko)
            ko_text = ko_tpl.format(p1=p1[0])
            vi_text = vi_tpl.format(p1=p1[1])

            user_msg = f"Dịch đoạn văn Webtoon/Manhwa tiếng Hàn sau sang tiếng Việt mạch lạc, đúng thuật ngữ thợ săn:\n\n{ko_text}"
            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt("translation")},
                    {"role": "user", "content": user_msg},
                    {"role": "assistant", "content": vi_text}
                ],
                "metadata": {"task": "translation", "pair": "ko_vi", "idx": i}
            }
            results.append(sample)
            
        return results

    # --------------------------------------------------------------------------
    # NHÓM 5: ĐỌC HIỂU & TÓM TẮT VĂN BẢN (7,000 MẪU)
    # --------------------------------------------------------------------------
    def generate_group_qa_summarization(self, count: int = 7000) -> List[Dict]:
        print(f"Generating Group 5 (Reading Comprehension & Structured Summarization): {count:,} samples...")
        results = []
        
        qa_count = 4000
        sum_count = count - qa_count
        
        # 5.1. Đọc hiểu & Phân tích cốt truyện (4,000 mẫu)
        for i in range(qa_count):
            p1 = random.choice(ZH_ENTITIES_TIENHIEP)
            p2 = random.choice([p for p in ZH_ENTITIES_TIENHIEP if p != p1])
            sect = random.choice(SECTS_TIENHIEP)
            realm = random.choice(REALMS_TIENHIEP)
            skill = random.choice(SKILLS_TIENHIEP)
            
            passage = (
                f"Tại đỉnh núi Hắc Phong, {p1[1]} cùng {p2[1]} đã giao thủ suốt ba ngày ba đêm. "
                f"Vì muốn bảo vệ bí kíp trấn phái của {sect[1]}, {p1[1]} bất chấp sự phản phệ kinh mạch, "
                f"quyết định thi triển tuyệt kỹ {skill[1]} ở cảnh giới {realm[1]}. Uy lực của đòn đánh đã "
                f"san bằng nửa quả đồi, bức bách đối thủ phải chật vật lui bước."
            )
            
            q_types = [
                (
                    f"Trong đoạn văn trên, ai là người thi triển tuyệt kỹ {skill[1]} và nhằm mục đích gì?",
                    f"Người thi triển tuyệt kỹ {skill[1]} là {p1[1]}, nhằm mục đích bảo vệ bí kíp trấn phái của {sect[1]}."
                ),
                (
                    f"{p1[1]} đang ở tu vi cảnh giới nào khi giao đấu tại đỉnh núi Hắc Phong?",
                    f"{p1[1]} đang ở tu vi cảnh giới {realm[1]}."
                ),
                (
                    f"Trận giao đấu giữa {p1[1]} và {p2[1]} kéo dài trong bao lâu và để lại hậu quả gì cho địa hình?",
                    f"Trận giao đấu kéo dài suốt ba ngày ba đêm và uy lực của đòn đánh đã san bằng nửa quả đồi."
                )
            ]
            
            q, a = random.choice(q_types)
            user_msg = f"Đoạn văn:\n{passage}\n\nCâu hỏi: {q}"
            
            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt("reading_comprehension")},
                    {"role": "user", "content": user_msg},
                    {"role": "assistant", "content": a}
                ],
                "metadata": {"task": "reading_comprehension", "idx": i}
            }
            results.append(sample)
            
        # 5.2. Tóm tắt chương hồi Structured Markdown (3,000 mẫu)
        for i in range(sum_count):
            p1 = random.choice(ZH_ENTITIES_TIENHIEP)
            p2 = random.choice([p for p in ZH_ENTITIES_TIENHIEP if p != p1])
            sect = random.choice(SECTS_TIENHIEP)
            realm = random.choice(REALMS_TIENHIEP)
            skill = random.choice(SKILLS_TIENHIEP)
            
            chapter_text = (
                f"Chương {i % 100 + 1}: Phong Vân Tế Hội\n\n"
                f"{p1[1]} sau khi bế quan tại {sect[1]} rốt cuộc đã thuận lợi phá cảnh bước vào {realm[1]}. "
                f"Tuy nhiên, niềm vui chưa được bao lâu thì mật thám đưa tin {p2[1]} dẫn theo đại quân áp sát sơn môn. "
                f"Trước tình thế ngàn cân treo sợi tóc, chưởng môn đã trao cho {p1[1]} lệnh bài chỉ huy cấm vệ. "
                f"Hai bên chạm trán tại cổng thành, {p1[1]} thi triển {skill[1]} đẩy lui đợt công kích đầu tiên, "
                f"tạm thời ổn định thế trận nhưng trận chiến sinh tử thực sự giờ mới bắt đầu."
            )
            
            summary_markdown = (
                f"### TÓM TẮT:\n"
                f"{p1[1]} đột phá thành công cảnh giới {realm[1]} tại {sect[1]} nhưng ngay lập tức phải đối mặt với nguy cơ diệt môn khi {p2[1]} dẫn quân vây hãm. Nhờ thi triển tuyệt kỹ {skill[1]}, {p1[1]} đã tạm thời đẩy lui đợt tấn công đầu tiên.\n\n"
                f"### DIỄN BIẾN CHÍNH:\n"
                f"- {p1[1]} thuận lợi đột phá tu vi lên {realm[1]} sau thời gian dài bế quan.\n"
                f"- Quân địch do {p2[1]} dẫn đầu bất ngờ tập kích và phong tỏa sơn môn {sect[1]}.\n"
                f"- Chưởng môn trao quyền chỉ huy cấm vệ cho {p1[1]} để ứng phó đại cục.\n"
                f"- {p1[1]} sử dụng tuyệt kỹ {skill[1]} đẩy lui đợt công kích đầu tiên của đối phương."
            )
            
            user_msg = f"Tóm tắt các sự kiện cốt lõi trong chương truyện sau đây theo định dạng Structured Markdown chuẩn:\n\n{chapter_text}"
            
            sample = {
                "messages": [
                    {"role": "system", "content": get_system_prompt("summarization")},
                    {"role": "user", "content": user_msg},
                    {"role": "assistant", "content": summary_markdown}
                ],
                "metadata": {"task": "summarization", "idx": i}
            }
            results.append(sample)
            
        return results


# ==============================================================================
# 4. MAIN EXECUTOR & DATASET SPLITTER
# ==============================================================================

def main():
    print("=" * 80)
    print("KHỞI TẠO BỘ DỮ LIỆU PURE 5-LANGUAGE STORY SFT V2 (50.000 MẪU) - PHASE 01")
    print("=" * 80)
    
    gen = Pure5LangDatasetGenerator()
    
    samples_zh_vi = gen.generate_group_zh_vi(24000)
    samples_en_vi = gen.generate_group_en_vi(14000)
    samples_ja_vi = gen.generate_group_ja_vi(3000)
    samples_ko_vi = gen.generate_group_ko_vi(2000)
    samples_qa_sum = gen.generate_group_qa_summarization(7000)
    
    all_samples = samples_zh_vi + samples_en_vi + samples_ja_vi + samples_ko_vi + samples_qa_sum
    print(f"\n-> Tổng số mẫu hoàn thiện: {len(all_samples):,}")
    
    # Shuffle toàn bộ dataset
    random.shuffle(all_samples)
    
    # Chia tập train (95%) và val (5%)
    split_idx = int(len(all_samples) * 0.95)
    train_samples = all_samples[:split_idx]
    val_samples = all_samples[split_idx:]
    
    output_dir = os.path.join("data", "sft")
    os.makedirs(output_dir, exist_ok=True)
    
    train_path = os.path.join(output_dir, "train_story_sft_v2_50k.jsonl")
    val_path = os.path.join(output_dir, "val_story_sft_v2_50k.jsonl")
    sample_preview_path = os.path.join(output_dir, "sample_preview_v2.json")
    metadata_path = os.path.join(output_dir, "dataset-metadata-v2.json")
    
    print(f"Ghi tập Train ({len(train_samples):,} mẫu) -> {train_path}...")
    with open(train_path, "w", encoding="utf-8") as f:
        for s in train_samples:
            f.write(json.dumps(s, ensure_ascii=False) + "\n")
            
    print(f"Ghi tập Val ({len(val_samples):,} mẫu) -> {val_path}...")
    with open(val_path, "w", encoding="utf-8") as f:
        for s in val_samples:
            f.write(json.dumps(s, ensure_ascii=False) + "\n")
            
    print(f"Ghi tệp Preview (15 mẫu) -> {sample_preview_path}...")
    with open(sample_preview_path, "w", encoding="utf-8") as f:
        json.dump(all_samples[:15], f, ensure_ascii=False, indent=2)
        
    metadata = {
        "dataset_name": "qwen2.5-story-pure-5lang-sft-v2",
        "version": "2.0.0",
        "total_samples": len(all_samples),
        "train_samples": len(train_samples),
        "val_samples": len(val_samples),
        "languages": ["en", "zh", "vi", "ja", "ko"],
        "tasks": {
            "zh_vi_long_translation": len(samples_zh_vi),
            "en_vi_long_translation": len(samples_en_vi),
            "ja_vi_light_novel": len(samples_ja_vi),
            "ko_vi_manhwa": len(samples_ko_vi),
            "reading_comprehension_and_summarization": len(samples_qa_sum)
        },
        "features_eliminated": ["json_schema_extraction", "code_generation", "math_puzzles"],
        "anti_collapse_features": [
            "DataCollatorForCompletionOnlyLM ready",
            "100% prompt masking (-100 target)",
            "Structured Markdown chapter summaries"
        ]
    }
    with open(metadata_path, "w", encoding="utf-8") as f:
        json.dump(metadata, f, ensure_ascii=False, indent=2)

    print("\n" + "=" * 80)
    print("HOÀN TẤT SINH BỘ DỮ LIỆU SFT V2!")
    print(f"- Tập Train:    {train_path} ({os.path.getsize(train_path) / (1024*1024):.2f} MB)")
    print(f"- Tập Val:      {val_path} ({os.path.getsize(val_path) / (1024*1024):.2f} MB)")
    print(f"- Metadata:     {metadata_path}")
    print(f"- Sample Test:  {sample_preview_path}")
    print("=" * 80)

if __name__ == "__main__":
    main()
