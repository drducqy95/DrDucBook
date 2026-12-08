# -*- coding: utf-8 -*-
"""
Multi-Genre Synthetic Silver-Label Pipeline v2 for DrDucBook MiniRBT NER.
Genres:
  1. ANCIENT (Xianxia, Wuxia, Imperial Court, Sects)
  2. MODERN (Urban, Corporate, Sci-Fi, Medical, Academic)
  3. WESTERN (Nobility, Magic, Church, Knights, Cthulhu)
  4. JAPANESE (Anime, Ninja, Tokyo Urban, Onmyoji, Samurai)
Total generated: 42,000 samples with strict character offsets & balanced labels.
"""

import os
import json
import random
from typing import List, Dict, Any, Tuple

# --- 1. COMPREHENSIVE MULTI-GENRE DICTIONARIES ---

SURNAMES_CN = [
    "李", "王", "张", "刘", "陈", "杨", "赵", "黄", "周", "吴",
    "徐", "孙", "胡", "朱", "高", "林", "何", "郭", "马", "罗",
    "梁", "宋", "郑", "谢", "韩", "唐", "冯", "于", "董", "萧",
    "程", "曹", "袁", "邓", "许", "傅", "沈", "曾", "彭", "吕",
    "苏", "卢", "蒋", "蔡", "贾", "丁", "魏", "薛", "叶", "阎",
    "秦", "崔", "黎", "陆", "顾", "白", "石", "楚", "方", "段"
]

GIVEN_CHARS_CN = [
    "铭", "辰", "泽", "贺", "龙", "清", "婉", "柔", "易", "平",
    "安", "风", "云", "天", "傲", "雪", "寒", "玄", "羽", "青",
    "雷", "峰", "海", "渊", "绝", "影", "道", "真", "尘", "宇",
    "轩", "浩", "博", "瀚", "宏", "昌", "盛", "豪", "杰", "霸",
    "逸", "飞", "翔", "扬", "凡", "空", "虚", "无", "恒", "通"
]

JAPANESE_NAMES = [
    "宇智波佐助", "漩涡鸣人", "五条悟", "灶门炭治郎", "黑崎一护", "旗木卡卡西",
    "桐谷和人", "结城明日奈", "坂田银时", "工藤新一", "伏黑惠", "虎杖悠仁",
    "钉崎野蔷薇", "富冈义勇", "蝴蝶忍", "朽木白哉", "碇真嗣", "绫波零",
    "宫本武藏", "安倍晴明", "夏油杰", "炼狱杏寿郎", "土方十四郎", "冲田总悟",
    "日向雏田", "日向宁次", "目暮十三", "佐藤美和子", "高木涉", "毛利兰",
    "毛利小五郎", "灰原哀", "阿笠博士", "怪盗基德", "自来也", "纲手",
    "大蛇丸", "宇智波鼬", "宇智波斑", "千手柱间", "我爱罗", "波风水门",
    "朽木露琪亚", "井上织姬", "石田雨龙", "更木剑八", "市丸银", "蓝染惣右介",
    "灶门祢豆子", "我妻善逸", "嘴平伊之助", "栗花落香奈乎", "猗窝座", "鬼舞辻无惨",
    "乙骨忧太", "禅院真希", "狗卷棘", "七海建人", "真人", "宿傩"
]

WESTERN_NAMES = [
    "亚瑟", "罗兰", "爱丽丝", "克莱恩", "奥黛丽", "维克托", "安东尼", "贝拉",
    "卢卡斯", "索菲亚", "爱德华", "梅林", "德古拉", "萨鲁曼", "汉斯", "塞巴斯蒂安",
    "夏尔", "索林", "甘道夫", "贞德", "范海辛", "凯尔", "布鲁斯", "齐格飞",
    "阿尔弗雷德", "温蒂", "布伦希尔德", "马修", "艾琳", "布洛克", "卡特",
    "阿勒苏霍德", "达克", "加文", "查尔斯", "亨利", "威廉", "理查德", "路易",
    "伊丽莎白", "凯瑟琳", "维多利亚", "玛丽", "海伦", "娜塔莎", "莫里亚蒂", "福尔摩斯"
]

# FACTIONS (FAC)
FACTIONS_ANCIENT = [
    "青云门", "赤霞派", "玄天宗", "天魔教", "黑水帮", "城主府", "镇国公府",
    "天策府", "钦天监", "六扇门", "大理寺", "蜀山剑派", "纯阳宫", "药王谷",
    "万花谷", "幽冥教", "少林寺", "武当派", "昆仑派", "峨眉派", "日月神教",
    "魔刀门", "铸剑山庄", "锦衣卫", "太医署", "崔家", "王家", "谢家"
]
FACTIONS_MODERN = [
    "腾达集团", "龙腾科技", "第一人民医院", "国家科学院", "华夏战区", "特警总队",
    "蓝天律师事务所", "海纳百川创投", "异能调查局", "天启组织", "超能特警队", "雷火重工",
    "江北大学", "清华大学微电子所", "协和医院", "阿里健康", "华为海思", "中芯国际"
]
FACTIONS_WESTERN = [
    "光明教廷", "圣殿骑士团", "霍格魔法学院", "黑夜裁判所", "冒险者公会", "郁金香公国",
    "蒸汽教会", "黑夜教会", "风暴教会", "密斯卡托尼克大学", "深海教团", "黑暗议会",
    "白银之手骑士团", "肯瑞托议会", "刺客兄弟会", "圣殿十字军", "皇家魔法协会"
]
FACTIONS_JAPANESE = [
    "木叶隐村", "砂隐村", "云隐村", "雾隐村", "岩隐村", "晓组织", "暗部",
    "咒术高专", "鬼杀队", "护廷十三队", "真选组", "警视厅", "毛利侦探事务所",
    "万事屋", "阴阳寮", "山口组", "黑衣组织", "血盟骑士团"
]

# LOCATIONS (LOC)
LOCATIONS_ANCIENT = [
    "赤霞城", "双树村", "金銮殿", "大炎帝都", "江宁府", "醉仙楼", "未央宫",
    "通天殿", "黑风山脉", "锁妖塔", "落凤坡", "雁门关", "极北冰原", "楚州",
    "蓬莱仙岛", "东海", "武当山", "凌霄峰", "终南山", "活死人墓", "黑木崖",
    "金陵城", "绝情谷", "畅春园", "断桥", "太湖", "神农架", "赤霞峰", "火泉"
]
LOCATIONS_MODERN = [
    "上海环球金融中心", "深圳湾一号", "朱日和训练基地", "青岛造船厂", "东京都港区",
    "九龙城寨", "新东京", "维多利亚港", "金融街", "中关村", "陆家嘴", "华尔街",
    "硅谷", "五道口", "虹桥机场", "天府软件园", "深圳南山科技园"
]
LOCATIONS_WESTERN = [
    "卡美洛", "叹息壁垒", "翡翠宫", "圣彼得大教堂", "贝克兰德", "查尼斯门",
    "迷雾森林", "黑石城堡", "红土平原", "孤山", "圣保罗大教堂", "雪峰要塞",
    "韦恩庄园", "迷雾山脉", "瓦尔哈拉", "阿卡姆镇", "拉莱耶", "奥尔良城",
    "幽暗地域", "巴黎圣母院", "黑石灯塔", "黄金之城埃尔拉多"
]
LOCATIONS_JAPANESE = [
    "涩谷", "吉原游郭", "双殛之丘", "瀞灵廷", "终结之谷", "蜘蛛山", "米花町",
    "艾恩葛朗特", "歌舞伎町", "平安京", "朱雀门", "严流岛", "新宿", "江户城",
    "第三新东京市", "秋叶原", "富士山", "浅草寺", "横滨", "大阪城", "京都"
]

# WEAPON / ARTIFACT (ART)
WEAPONS_ANCIENT = [
    "青虹剑", "八荒锁魔镜", "太阳石", "乌金锤", "斩妖刀", "辟邪玉佩", "嗜血魔刀",
    "玄铁重剑", "紫郢剑", "摄魂铃", "寒玉床", "白玉美人", "玄冰尺", "龙泉剑",
    "太阿剑", "倚天剑", "屠龙刀", "打狗棒", "金蛇剑", "金刚杵", "七星幡"
]
WEAPONS_MODERN = [
    "高斯防暴电枪", "纳米作战服", "等离子光刃", "动力装甲", "高斯狙击枪",
    "电磁手枪", "追踪无人机", "防暴电枪", "电磁轨道炮", "单兵核火箭筒", "隐形战衣"
]
WEAPONS_WESTERN = [
    "誓约胜利之剑", "神圣权杖", "占卜银币", "秘银短刃", "风暴之弓", "火神巨锤",
    "龙鳞重盾", "死灵之书", "凤凰木魔杖", "符文巨盾", "霜之哀伤", "守护秘银甲",
    "烈焰法杖", "朗基努斯之枪"
]
WEAPONS_JAPANESE = [
    "草薙剑", "日轮刀", "斩月", "洞爷湖木刀", "村正", "初号机", "千本樱",
    "天从云剑", "鬼彻", "鲛肌", "十拳剑", "八咫镜", "雷切", "布都御魂"
]

# ITEMS / RESOURCES (ITM)
ITEMS_ANCIENT = [
    "洗髓丹", "紫阳果", "太阳石", "万年玄冰髓", "九叶灵芝", "百草丹", "天一真水",
    "七星草", "雪莲花", "天外陨铁", "筑基丹", "凝血草", "龙涎清心丸", "生生造化丹",
    "千年人参", "朱果", "玄晶", "紫金石", "菩提子"
]
ITEMS_MODERN = [
    "量子芯片", "超导纳米材料", "抗生素", "基因强化药剂", "神经抑制剂",
    "纳米血清", "钛合金板", "高能营养剂", "辐射解毒剂", "便携式核电池"
]
ITEMS_WESTERN = [
    "魔晶核心", "圣树灵药", "魔力药水", "圣水", "龙血合剂", "秘银矿石",
    "治愈卷轴", "贤者之石", "精灵泉水", "深渊魔核", "光辉符文石"
]
ITEMS_JAPANESE = [
    "兵粮丸", "仙豆", "灵力符咒", "式神符纸", "四魂之玉碎片", "查克拉试纸",
    "解毒药剂", "圣杯之水", "生命结晶", "咒物假面"
]

# SKILLS / TECHNIQUES (SKI)
SKILLS_ANCIENT = [
    "天光劲", "奔雷掌", "九霄龙吟剑", "青莲剑歌", "易筋经", "太极拳", "逍遥游",
    "玉女心经", "吸星大法", "凌波微步", "降龙十八掌", "独孤九剑", "北冥神功",
    "六脉神剑", "九阳真经", "太阴真经", "大衍决"
]
SKILLS_MODERN = [
    "狂化", "电磁掌控", "精神念力", "空间跃迁", "机械改装", "极速重击",
    "神经突触过载", "声波震荡", "红外热感透视", "生物电释放"
]
SKILLS_WESTERN = [
    "陨石天降", "龙息术", "圣光治愈术", "影遁", "禁咒·绝对零度", "空间传送",
    "烈焰风暴", "闪电链", "寒冰护甲", "灵魂抽取", "神圣护盾"
]
SKILLS_JAPANESE = [
    "写轮眼", "无量空处", "水之呼吸", "二天一流", "炎之呼吸", "白眼", "螺旋丸",
    "千鸟", "月读", "天照", "卍解", "虚化", "雷之呼吸", "领域展开"
]

# REALMS (RLM)
REALMS_ALL = [
    "新生", "破虚", "筑基", "金丹", "元婴", "化神", "大乘", "渡劫", "飞升",
    "一阶", "二阶", "三阶", "四阶", "特级", "圣阶", "传奇", "半神", "神灵"
]

def make_cn_name() -> str:
    s = random.choice(SURNAMES_CN)
    g_len = random.choice([1, 2])
    g = "".join(random.sample(GIVEN_CHARS_CN, g_len))
    return s + g

# --- 2. TEMPLATE BUILDERS FOR 4 GENRES ---

def generate_ancient_sample() -> Tuple[str, List[Dict[str, Any]]]:
    p1 = make_cn_name()
    p2 = make_cn_name()
    fac = random.choice(FACTIONS_ANCIENT)
    loc = random.choice(LOCATIONS_ANCIENT)
    art = random.choice(WEAPONS_ANCIENT)
    itm = random.choice(ITEMS_ANCIENT)
    ski = random.choice(SKILLS_ANCIENT)
    rlm = random.choice(REALMS_ALL)

    templates = [
        ("{p1}手握{art}，在{fac}的演武场上施展出{ski}，声震四野。",
         [(p1, "PER"), (art, "ART"), (fac, "FAC"), (ski, "SKI")]),
        ("{p1}站在{loc}之巅，将一枚珍贵的{itm}递给了同门师弟{p2}。",
         [(p1, "PER"), (loc, "LOC"), (itm, "ITM"), (p2, "PER")]),
        ("{p1}服下这枚{itm}之后，周身真气激荡，终于突破到了{rlm}境界。",
         [(p1, "PER"), (itm, "ITM"), (rlm, "RLM")]),
        ("{fac}的大长老在{loc}祭出绝世至宝{art}，试图镇压强敌{p1}。",
         [(fac, "FAC"), (loc, "LOC"), (art, "ART"), (p1, "PER")]),
        ("{p1}运转{ski}，身法如鬼魅般穿过{loc}，直取{fac}门下弟子。",
         [(p1, "PER"), (ski, "SKI"), (loc, "LOC"), (fac, "FAC")]),
        ("{p1}躬身行礼：“师尊在上，弟子已在{loc}寻得这株万年罕见的{itm}。”",
         [(p1, "PER"), (loc, "LOC"), (itm, "ITM")]),
        ("{p1}冷冷拔出{art}：“{p2}老贼，今日你我便在{loc}决一死战！”",
         [(p1, "PER"), (art, "ART"), (p2, "PER"), (loc, "LOC")]),
        ("{fac}广发英雄帖，召集各路豪杰在{loc}共商抵御魔教之策。",
         [(fac, "FAC"), (loc, "LOC")]),
    ]
    t, entities = random.choice(templates)
    formatted_text = t.format(p1=p1, p2=p2, fac=fac, loc=loc, art=art, itm=itm, ski=ski, rlm=rlm)
    return build_verified_sample(formatted_text, entities)

def generate_modern_sample() -> Tuple[str, List[Dict[str, Any]]]:
    p1 = make_cn_name()
    p2 = make_cn_name()
    fac = random.choice(FACTIONS_MODERN)
    loc = random.choice(LOCATIONS_MODERN)
    art = random.choice(WEAPONS_MODERN)
    itm = random.choice(ITEMS_MODERN)
    ski = random.choice(SKILLS_MODERN)

    templates = [
        ("{fac}总裁{p1}在{loc}召开了紧急新闻发布会，宣布启动新项目。",
         [(fac, "FAC"), (p1, "PER"), (loc, "LOC")]),
        ("{p1}首席工程师成功在实验室内研制出全新一代{itm}，引发学术界轰动。",
         [(p1, "PER"), (itm, "ITM")]),
        ("{p1}注射了军方特供的{itm}，肌肉力量暴涨，瞬间爆发出一阶{ski}。",
         [(p1, "PER"), (itm, "ITM"), (ski, "SKI")]),
        ("特警队长{p1}手持{art}，率领小队在{loc}将歹徒彻底包围。",
         [(p1, "PER"), (art, "ART"), (loc, "LOC")]),
        ("{fac}的资深律师{p1}受{p2}的委托，正式向法院提起了诉讼。",
         [(fac, "FAC"), (p1, "PER"), (p2, "PER")]),
        ("{p1}推开总裁办公室大门：“陆总，{fac}送来的财务审计报告已经盖章了。”",
         [(p1, "PER"), (fac, "FAC")]),
        ("机甲驾驶员{p1}操控着重装{art}，在{loc}外围拦截失控的变异生物。",
         [(p1, "PER"), (art, "ART"), (loc, "LOC")]),
        ("{p1}催动体内的{ski}，方圆百米内的电子设备在一瞬间全部陷入瘫痪。",
         [(p1, "PER"), (ski, "SKI")]),
    ]
    t, entities = random.choice(templates)
    formatted_text = t.format(p1=p1, p2=p2, fac=fac, loc=loc, art=art, itm=itm, ski=ski)
    return build_verified_sample(formatted_text, entities)

def generate_western_sample() -> Tuple[str, List[Dict[str, Any]]]:
    p1 = random.choice(WESTERN_NAMES)
    p2 = random.choice(WESTERN_NAMES)
    while p2 == p1:
        p2 = random.choice(WESTERN_NAMES)
    fac = random.choice(FACTIONS_WESTERN)
    loc = random.choice(LOCATIONS_WESTERN)
    art = random.choice(WEAPONS_WESTERN)
    itm = random.choice(ITEMS_WESTERN)
    ski = random.choice(SKILLS_WESTERN)

    templates = [
        ("{p1}拔出石坛上的{art}，在{loc}获得了全体贵族领主的效忠。",
         [(p1, "FOR"), (art, "ART"), (loc, "LOC")]),
        ("{p1}骑士长率领{fac}的军团，在{loc}筑起了一道钢铁防线。",
         [(p1, "FOR"), (fac, "FAC"), (loc, "LOC")]),
        ("大法师{p1}高举手中的{art}，口中吟唱咒语，在半空中唤出毁灭性的{ski}。",
         [(p1, "FOR"), (art, "ART"), (ski, "SKI")]),
        ("炼金术士{p1}将珍贵的{itm}投入坩埚，成功提炼出了纯净的生命源泉。",
         [(p1, "FOR"), (itm, "ITM")]),
        ("{p1}小姐在{fac}的图书室内翻阅古老的典籍，探寻失落神殿的下落。",
         [(p1, "FOR"), (fac, "FAC")]),
        ("{p1}手抚胸口躬身行礼：“公爵阁下，{p2}大人的信使已经抵达城堡外厅。”",
         [(p1, "FOR"), (p2, "FOR")]),
        ("{p1}与同伴在深邃的{loc}遭遇了潜伏已久的血族刺客，险象环生。",
         [(p1, "FOR"), (loc, "LOC")]),
        ("{fac}的红衣大主教{p1}手捧圣典，在{loc}为前线归来的士兵们举行洗礼。",
         [(fac, "FAC"), (p1, "FOR"), (loc, "LOC")]),
    ]
    t, entities = random.choice(templates)
    formatted_text = t.format(p1=p1, p2=p2, fac=fac, loc=loc, art=art, itm=itm, ski=ski)
    return build_verified_sample(formatted_text, entities)

def generate_japanese_sample() -> Tuple[str, List[Dict[str, Any]]]:
    p1 = random.choice(JAPANESE_NAMES)
    p2 = random.choice(JAPANESE_NAMES)
    while p2 == p1:
        p2 = random.choice(JAPANESE_NAMES)
    fac = random.choice(FACTIONS_JAPANESE)
    loc = random.choice(LOCATIONS_JAPANESE)
    art = random.choice(WEAPONS_JAPANESE)
    itm = random.choice(ITEMS_JAPANESE)
    ski = random.choice(SKILLS_JAPANESE)

    templates = [
        ("{p1}拔出腰间的{art}，在{loc}迎击来犯的强敌，眼神无比冷冽。",
         [(p1, "FOR"), (art, "ART"), (loc, "LOC")]),
        ("{fac}的精锐队长{p1}果断下令，命令全员在{loc}构筑结界封印恶灵。",
         [(fac, "FAC"), (p1, "FOR"), (loc, "LOC")]),
        ("{p1}在激战中爆发出强大的灵力，施展出惊天动地的{ski}粉碎了结界。",
         [(p1, "FOR"), (ski, "SKI")]),
        ("{p1}服下了一枚特制的{itm}，迅速恢复了体内耗尽的查克拉与体力。",
         [(p1, "FOR"), (itm, "ITM")]),
        ("{p1}转过身对身旁的{p2}说道：“这一战我们必须并肩作战，绝不能退缩！”",
         [(p1, "FOR"), (p2, "FOR")]),
        ("警视厅警部{p1}带队封锁了{loc}附近的街道，严防犯罪嫌疑人潜逃。",
         [(p1, "FOR"), (loc, "LOC")]),
        ("{fac}的一年级生{p1}在实战训练场上初次展现出惊人的潜能。",
         [(fac, "FAC"), (p1, "FOR")]),
        ("{p1}紧握着名刀{art}，周身缠绕着凌厉的气流，施展出绝技{ski}。",
         [(p1, "FOR"), (art, "ART"), (ski, "SKI")]),
    ]
    t, entities = random.choice(templates)
    formatted_text = t.format(p1=p1, p2=p2, fac=fac, loc=loc, art=art, itm=itm, ski=ski)
    return build_verified_sample(formatted_text, entities)

def generate_negative_sample() -> Tuple[str, List[Dict[str, Any]]]:
    negatives = [
        "群山连绵起伏，苍翠的松柏在悬崖峭壁之上傲然挺立，云雾在山间缓缓流淌。",
        "细雨如丝如缕，轻轻敲打着青石板路，水洼中倒映出灰蒙蒙的天空与昏黄街灯。",
        "车流在高架桥上汇聚成一条长长的光龙，喇叭声在潮湿的夜色中显得格外沉闷。",
        "微风拂过湖面，荡起层层细碎的涟漪，几只水鸟掠过水面飞向遥远的天际线。",
        "落叶在秋风中旋转着飘落，厚厚地铺满了整座庭院，空气中弥漫着泥土的微湿气息。",
        "图书馆里非常安静，只有翻动书页的声音和窗外偶尔传来的清脆鸟鸣声。",
        "海浪不知疲倦地拍打着金色的沙滩，贝壳在退潮后的湿润泥沙中反射出斑斓光晕。",
        "冬日的暖阳透过树梢的缝隙洒在雪地上，折射出耀眼而纯净的晶莹光芒。",
        "荒野上的篝火噼啪作响，金黄色的火星随着热气升入浩瀚而深邃的墨色夜空。",
        "古旧的时钟在走廊尽头发出沉稳的滴答声，一下一下地记录着流逝的漫长光阴。"
    ]
    text = random.choice(negatives)
    return text, []

def build_verified_sample(text: str, entities: List[Tuple[str, str]]) -> Tuple[str, List[Dict[str, Any]]]:
    # Ensure entities don't overlap and exact match exists
    spans = []
    # Sort entities by length desc to avoid substring issues
    sorted_ents = sorted(entities, key=lambda x: len(x[0]), reverse=True)
    occupied = set()

    for ent_text, label in sorted_ents:
        start = text.find(ent_text)
        if start != -1:
            end = start + len(ent_text)
            if not any(i in occupied for i in range(start, end)):
                for i in range(start, end):
                    occupied.add(i)
                spans.append({
                    "start": start,
                    "end": end,
                    "text": ent_text,
                    "label": label
                })
    spans.sort(key=lambda x: x["start"])
    return text, spans

def generate_dataset_v2(total_count=42000):
    print(f"Generating {total_count} Multi-Genre Samples (Ancient, Modern, Western, Japanese + Negatives)...")
    
    # Proportions:
    # 28% Ancient, 25% Modern, 25% Western, 12% Japanese, 10% Negative
    count_anc = int(total_count * 0.28)
    count_mod = int(total_count * 0.25)
    count_wes = int(total_count * 0.25)
    count_jap = int(total_count * 0.12)
    count_neg = total_count - (count_anc + count_mod + count_wes + count_jap)

    samples = []
    
    # 1. Ancient
    for i in range(count_anc):
        text, spans = generate_ancient_sample()
        samples.append({"genre": "ANCIENT", "text": text, "spans": spans})

    # 2. Modern
    for i in range(count_mod):
        text, spans = generate_modern_sample()
        samples.append({"genre": "MODERN", "text": text, "spans": spans})

    # 3. Western
    for i in range(count_wes):
        text, spans = generate_western_sample()
        samples.append({"genre": "WESTERN", "text": text, "spans": spans})

    # 4. Japanese
    for i in range(count_jap):
        text, spans = generate_japanese_sample()
        samples.append({"genre": "JAPANESE", "text": text, "spans": spans})

    # 5. Negatives
    for i in range(count_neg):
        text, spans = generate_negative_sample()
        samples.append({"genre": "NEGATIVE", "text": text, "spans": spans})

    random.shuffle(samples)

    out_file = "data/ner/synthetic_drduc_ner_v2.jsonl"
    with open(out_file, "w", encoding="utf-8") as f:
        for s in samples:
            f.write(json.dumps(s, ensure_ascii=False) + "\n")

    print(f"Successfully wrote {len(samples)} samples to {out_file}.")
    print(f"  - Ancient: {count_anc}")
    print(f"  - Modern: {count_mod}")
    print(f"  - Western: {count_wes}")
    print(f"  - Japanese: {count_jap}")
    print(f"  - Negatives: {count_neg}")

if __name__ == "__main__":
    generate_dataset_v2(42000)
