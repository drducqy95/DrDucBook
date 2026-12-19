//! LuatNhan template compiler/matcher, POS inference, structured matchers (dates/times/numbers/headings),
//! and deterministic Vietnamese grammar matchers (attributive 的/之, place hierarchy, 把/将, plural, etc.).

use regex::Regex;
use std::collections::HashMap;
use std::sync::OnceLock;

pub use crate::qt2025_runtime::Qt2025Runtime;

use crate::lexical_dp::RuntimeMatchIndex;
use crate::normalize::parse_chinese_numeral;
use crate::types::{
    append_word, decode_u16_slice, is_better_term_match, is_cjk, is_punctuation_or_break_u16,
    lowercase_u16, phrase_length_score, quick_dictionary_target_score, LeadingSlotTemplateIndex,
    QuickDictType, SourceTemplate, TemplatePart, TemplateSet, TermMatch, TermPos, TermSourceQuality,
    Utf16Text, MAX_GRAMMAR_SLOT_CHARS, MAX_SLOT_CANDIDATES, STRUCTURED_CONTIGUOUS_SCORE_FACTOR,
    SYNTHETIC_GRAMMAR_SOURCE_PRIORITY, TEMPLATE_CONTIGUOUS_SCORE_FACTOR, TRUSTED_GRAMMAR_PRIORITY,
};

const ATTRIBUTIVE_DE_PATTERN: &str = "{0}的{1}";
const ATTRIBUTIVE_ZHI_PATTERN: &str = "{0}之{1}";
const PLURAL_SUFFIX: &str = "们";

const MAX_PLACE_HIERARCHY_SEGMENTS: usize = 8;
const MIN_SINGLE_PLACE_HIERARCHY_CHARS: usize = 3;

#[derive(Debug, Clone)]
pub struct StructuredMatch {
    pub end_exclusive: usize,
    pub translation: String,
    pub priority: i32,
    pub is_person: bool,
}

impl StructuredMatch {
    #[inline]
    pub fn score_from(&self, offset: usize, bonus: i64) -> i64 {
        let len = (self.end_exclusive - offset) as i64;
        phrase_length_score(self.end_exclusive - offset)
            + self.priority as i64 * 10
            + bonus
            + len * len * STRUCTURED_CONTIGUOUS_SCORE_FACTOR
    }
}

#[derive(Debug, Clone)]
pub struct TemplateMatch {
    pub end_exclusive: usize,
    pub translation: String,
    pub priority: i32,
    pub contiguous_score: bool,
}

impl TemplateMatch {
    #[inline]
    pub fn score_from(&self, offset: usize, bonus: i64) -> i64 {
        let len = self.end_exclusive - offset;
        let len_i64 = len as i64;
        let cont = if self.contiguous_score {
            len_i64 * len_i64 * TEMPLATE_CONTIGUOUS_SCORE_FACTOR
        } else {
            0
        };
        phrase_length_score(len) + self.priority as i64 * 10 + bonus + cont
    }
}

pub fn compile_template(
    source: &str,
    replacement: &str,
    priority: i32,
    category: &str,
    contiguous_score: bool,
) -> Option<SourceTemplate> {
    if source.trim().is_empty()
        || source.encode_utf16().count() > 160
        || replacement.encode_utf16().count() > 320
    {
        return None;
    }
    static PLACEHOLDER_RE: OnceLock<Regex> = OnceLock::new();
    let placeholder_re =
        PLACEHOLDER_RE.get_or_init(|| Regex::new(r"\{([0-2])(?::([A-Za-z_|,&-]+))?\}").unwrap());

    let matches: Vec<regex::Captures> = placeholder_re.captures_iter(source).collect();
    if !(1..=3).contains(&matches.len()) {
        return None;
    }
    for (idx, caps) in matches.iter().enumerate() {
        let slot_num: usize = caps[1].parse().ok()?;
        if slot_num != idx {
            return None;
        }
    }

    let mut parts = Vec::with_capacity(matches.len() * 2 + 1);
    let mut cursor = 0;
    let mut has_non_empty_literal = false;

    for caps in &matches {
        let m0 = caps.get(0).unwrap();
        let lit = &source[cursor..m0.start()];
        if !lit.is_empty() {
            has_non_empty_literal = true;
        }
        parts.push(TemplatePart::Literal(lit.to_string()));
        let idx: usize = caps[1].parse().ok()?;
        let constraint = caps.get(2).map(|m| m.as_str()).unwrap_or("");
        parts.push(TemplatePart::Slot {
            index: idx,
            accepted_pos_mask: parse_slot_pos_constraint(constraint),
        });
        cursor = m0.end();
    }
    let tail_lit = &source[cursor..];
    if !tail_lit.is_empty() {
        has_non_empty_literal = true;
    }
    parts.push(TemplatePart::Literal(tail_lit.to_string()));

    if !has_non_empty_literal {
        return None;
    }

    let first_slot = parts.iter().position(|p| matches!(p, TemplatePart::Slot { .. }));
    let next_literal_after_first_slot = first_slot.and_then(|fs| {
        parts[fs + 1..]
            .iter()
            .take_while(|p| !matches!(p, TemplatePart::Slot { .. }))
            .find_map(|p| match p {
                TemplatePart::Literal(s) if !s.is_empty() => Some(s.clone()),
                _ => None,
            })
    });

    Some(SourceTemplate {
        source_pattern: source.to_string(),
        parts,
        replacement: replacement.to_string(),
        priority,
        category: category.to_string(),
        contiguous_score,
        next_literal_after_first_slot,
    })
}

fn parse_slot_pos_constraint(value: &str) -> u16 {
    if value.trim().is_empty() {
        return 0;
    }
    let mut mask = 0u16;
    for part in value.split(['|', ',', '&']) {
        if let Some(pos) = TermPos::from_constraint(part) {
            mask |= pos.mask();
        }
    }
    mask
}

pub fn build_template_set(templates: Vec<SourceTemplate>) -> TemplateSet {
    let mut by_first_char: HashMap<u16, Vec<SourceTemplate>> = HashMap::new();
    let mut by_next_literal_char: HashMap<u16, Vec<SourceTemplate>> = HashMap::new();
    let mut unindexed = Vec::new();

    for tpl in templates {
        let first_lit_cu = match tpl.parts.first() {
            Some(TemplatePart::Literal(s)) if !s.is_empty() => s.encode_utf16().next(),
            _ => None,
        };
        if let Some(cu) = first_lit_cu {
            by_first_char.entry(cu).or_default().push(tpl);
        } else {
            // Leading-slot template
            let next_cu = tpl
                .next_literal_after_first_slot
                .as_deref()
                .and_then(|s| s.encode_utf16().next());
            if let Some(cu) = next_cu {
                by_next_literal_char.entry(cu).or_default().push(tpl);
            } else {
                unindexed.push(tpl);
            }
        }
    }

    TemplateSet {
        templates: Vec::new(),
        by_first_char,
        leading_slot_index: LeadingSlotTemplateIndex {
            by_next_literal_char,
            unindexed,
        },
    }
}

pub fn join_by_word<'a, I>(parts: I) -> String
where
    I: IntoIterator<Item = &'a str>,
{
    let mut out = String::new();
    for part in parts {
        append_word(&mut out, part);
    }
    out
}

// ---------- POS & Linguistic Heuristics ----------

const PERSON_HEAD_SUFFIXES: &[&str] = &[
    "调查员", "侦探", "警察", "警员", "官", "员", "者", "人", "男子", "女子", "男人", "女人",
    "青年", "少年", "少女", "老人", "公子", "小姐", "先生", "女士", "帝", "皇", "王", "后",
    "妃", "主", "将", "相", "帅", "君", "爷", "父", "母", "兄", "弟", "姐", "妹", "儿", "女",
];

const PERSON_HEAD_TARGETS: &[&str] = &[
    "người", "điều tra viên", "thám tử", "cảnh sát", "nam", "nữ", "đàn ông", "phụ nữ",
    "thiếu niên", "thiếu nữ", "công tử", "tiểu thư", "hoàng đế", "vương gia", "tướng quân",
    "đại nhân",
];

const POSSESSIVE_OWNER_SOURCES: &[&str] = &[
    "我", "你", "妳", "他", "她", "它", "咱", "俺", "我们", "咱们", "你们", "妳们", "他们",
    "她们", "它们", "本人", "自己", "大家", "众人", "人们", "对方", "别人", "旁人", "弟子",
    "门徒", "徒弟", "师傅", "师父", "长老", "宗主", "门人", "修士", "道友", "兄台", "阁下",
    "前辈", "后辈", "晚辈", "皇帝", "皇上", "陛下", "殿下", "王爷", "王妃", "太后", "皇后",
    "将军", "主公", "家主", "族长", "父亲", "母亲", "爹", "娘", "爷爷", "奶奶", "兄弟",
    "姐妹", "姐姐", "妹妹", "哥哥", "弟弟", "儿子", "女儿", "孩子", "大人", "属下", "手下",
    "部下", "敌人", "对手", "同伴", "朋友",
];

const POSSESSIVE_OWNER_TARGETS: &[&str] = &[
    "tôi", "ta", "mình", "ngươi", "anh", "cô", "hắn", "nàng", "ông", "bà", "người",
    "điều tra viên", "công tử", "tiểu thư", "đệ tử", "sư phụ", "trưởng lão", "môn nhân",
    "hoàng đế", "bệ hạ", "điện hạ", "vương gia", "hoàng hậu", "tướng quân", "chủ công",
    "gia chủ", "tộc trưởng", "phụ thân", "mẫu thân", "cha", "mẹ", "huynh đệ", "tỷ muội",
    "tỷ", "muội", "huynh", "đệ", "con trai", "con gái", "đại nhân", "thuộc hạ", "thủ hạ",
    "bộ hạ", "kẻ thù", "đối thủ", "bạn bè",
];

const LOCATION_MODIFIER_SUFFIXES: &[&str] = &[
    "嘴角", "眼角", "门口", "窗口", "身边", "身上", "脸上", "心里", "脑海", "头顶", "背后",
    "面前", "左边", "右边", "旁边", "腰间", "胸口", "手中", "脚下", "里面", "外面", "其中",
    "角", "边", "旁", "侧", "上", "下", "里", "中", "内", "外", "前", "后",
];

const LOCATION_ENTITY_SUFFIXES: &[&str] = &[
    "城", "镇", "村", "山", "峰", "谷", "宗", "门", "派", "宫", "殿", "府", "院", "楼", "阁",
    "街", "路", "巷", "店", "馆", "房", "间", "室", "厅", "堂", "岛", "海", "湖", "河", "江",
    "域", "界",
];

const DESCRIPTIVE_MODIFIER_SOURCES: &[&str] = &[
    "年轻", "年老", "浓郁", "漂亮", "美丽", "精致", "瘦削", "纤细", "鼓胀", "高大", "娇小",
    "玲珑", "细长", "修长", "乌黑", "雪白", "漆黑", "巨大", "古怪", "奇怪", "特殊", "普通",
    "平静", "冰冷", "温柔", "灿烂", "明亮", "清澈", "深邃", "灵动", "寻常", "更多", "更少",
    "很大", "微小", "极多", "极少", "一模一样", "唯我独尊", "不可思议", "肉身成圣", "生不如死",
    "生生", "生生的", "庞大庄严", "庄严", "未知", "神秘", "具体", "无力", "单纯", "完整",
    "基本", "实打实", "珍稀", "稀有", "珍贵", "纯净", "雄厚", "狂暴", "浩瀚", "宏大", "相同",
    "不同", "奇特", "微弱", "强烈", "绝对", "相对", "无穷", "无限", "对面", "旁边", "附近",
    "周围", "上方", "下方", "前边", "后边", "左边", "右边", "外边", "里边",
];

const DESCRIPTIVE_MODIFIER_CHARS: &[char] = &[
    '大', '小', '高', '低', '长', '短', '黑', '白', '红', '青', '蓝', '绿', '紫', '黄', '灰',
    '瘦', '胖', '细', '粗', '新', '旧', '冷', '热', '美', '丑', '浓', '淡', '深', '浅', '柔',
    '硬', '精', '灵', '多', '少', '窄', '宽', '慢', '快', '样', '同', '异', '殊', '常', '特',
    '奇', '妙', '绝', '纯', '杂', '真', '假', '虚', '实', '强', '弱', '烈', '暴', '狂', '静',
    '平', '稳', '乱', '危', '险', '安', '全', '整', '完', '缺', '准', '确', '明', '暗', '清',
    '浊', '显', '隐', '微', '圣', '神', '秘', '凡', '尊', '极', '严', '庞', '重', '轻', '急',
    '缓', '软', '空', '无', '未', '知', '基', '本', '单', '巨', '广', '宏',
];

const DESCRIPTIVE_MODIFIER_TARGET_PREFIXES: &[&str] = &[
    "mệt", "nhanh", "rất", "cao", "trẻ", "già", "đậm", "nồng", "đẹp", "tinh", "gầy", "thon",
    "mảnh", "nhỏ", "dài", "đen", "trắng", "đỏ", "xanh", "tím", "vàng", "xám", "lớn", "kỳ",
    "đặc", "bình", "lạnh", "ấm", "dịu", "sáng", "trong", "sâu", "linh", "hẹp", "rộng", "chậm",
    "nhiều", "ít", "tối thiểu", "tối đa", "đầy", "vô số", "đối diện", "bên cạnh", "gần đây",
    "xung quanh", "phía trên", "phía dưới", "phía trước", "phía sau", "bên trái", "bên phải",
    "bên ngoài", "bên trong", "giống", "như", "khác", "thần bí", "huyền bí", "bất lực",
    "đơn thuần", "đơn giản", "quý hiếm", "hiếm", "to lớn", "uy nghiêm", "thánh", "chưa biết",
    "cụ thể", "hoàn chỉnh", "toàn bộ", "mạnh", "yếu", "sạch", "thuần khiết", "hùng hậu",
    "tự do", "vô thượng", "tuyệt đối", "tương tự", "thực sự", "đặc biệt", "nguy hiểm",
    "chân chính", "thực thụ", "không thể tưởng tượng", "duy ngã độc tôn", "nhục thân thành thánh",
    "sống sờ sờ", "tinh hoa", "cần thiết", "dự trữ", "đo lường", "khai mở",
];

const ABSTRACT_CONCEPT_TARGETS: &[&str] = &[
    "cảnh giới", "ý cảnh", "thần lực", "khí thế", "bối cảnh", "pháp bào", "quy luật", "tham số",
    "nội dung", "sự tình", "biến cố", "thuộc tính", "cơ thể", "bản chất", "thể hiện", "võ học",
    "công pháp", "pháp môn", "thức mở đầu", "tướng", "ấn", "chi bảo", "lực lượng", "sức mạnh",
    "âm thanh", "tiếng", "ký ức", "linh dược", "nghề nghiệp", "chức nghiệp", "huyệt khiếu",
    "phương pháp", "tinh hoa", "dự trữ", "biểu hiện", "bảo vật",
];

const NON_PERSON_SOURCE_CHARS: &[char] = &[
    '经', '典', '法', '印', '拳', '寺', '界', '域', '门', '派', '宗', '神', '仙', '圣', '道',
    '体', '术', '功', '境', '式', '相', '国', '城', '阵', '殿', '阁', '峰', '谷',
];

const NON_PERSON_TARGET_WORDS: &[&str] = &[
    "kinh", "điển", "pháp", "ấn", "quyền", "tự", "giới", "vực", "thần", "tiên", "thánh", "đạo",
    "thể", "thuật", "công", "cảnh", "tướng", "chức nghiệp", "nghề nghiệp", "quốc", "thành trì",
    "thành thánh", "trận", "điện", "các", "phong", "cốc", "bảo", "bí bản", "quy luật", "tham số",
    "bối cảnh",
];

const ADVERBIAL_SOURCES: &[&str] = &[
    "突然", "忽然", "立刻", "马上", "缓缓", "慢慢", "轻轻", "狠狠", "直接", "再次", "终于",
    "依旧", "仍然", "已经", "正在",
];

const VERB_SOURCE_PREFIXES: &[&str] = &[
    "装", "吹", "拿", "带", "穿", "戴", "持", "坐", "站", "看", "望", "听", "散发", "包含",
    "拥有", "充满", "具有", "流淌", "飞", "落", "升", "降", "开", "关", "进", "出", "来", "去",
    "走", "跑", "跳", "打", "杀", "斩", "破", "灭", "动",
];

const VERB_SOURCE_SUFFIXES: &[&str] = &[
    "系", "端", "握", "敲打", "呼喊", "装", "骂", "骂道", "打开", "跑", "回家", "停工", "继续",
    "说", "道", "问", "答", "喊", "叫", "看", "望", "想", "觉得", "认为", "发现", "听", "走",
    "来", "去", "进入", "离开", "拿", "放", "打", "杀", "攻", "守", "笑", "哭", "坐", "站",
    "躺", "懂得", "明白", "理解", "解释",
];

const VERB_TARGET_PREFIXES: &[&str] = &[
    "đeo", "bưng", "cầm", "gõ", "gọi", "nhồi", "mắng", "ngồi", "sút", "đá", "mở", "chạy", "về",
    "nghỉ", "tiếp tục", "nói", "hỏi", "đáp", "nhìn", "nghĩ", "cảm thấy", "cho rằng", "phát hiện",
    "nghe", "đi", "đến", "vào", "rời", "lấy", "đặt", "đánh", "giết", "tấn công", "bảo vệ", "cười",
    "khóc", "đứng", "nằm", "hiểu", "giải thích", "mang", "đem", "chứa", "đựng", "thổi", "mặc",
    "khoác", "nắm", "phát", "tràn", "chảy", "bay", "rơi", "lên", "xuống", "đóng", "bước", "chém",
    "phá", "diệt", "chìm", "nổi", "tỏa",
];

const NOUN_SOURCE_SUFFIXES: &[&str] = &[
    "刀", "剑", "枪", "弓", "箭", "书", "信", "纸", "笔", "灯", "门", "窗", "桌", "椅", "床",
    "车", "船", "药", "丹", "符", "阵", "法", "术", "功", "拳", "掌", "指", "腿", "脚", "手",
    "眼", "脸", "头", "心", "魂", "力", "气", "血", "骨", "肉", "房间", "笑容", "声音", "气息",
    "目光", "身体", "衣服", "长刀",
];

const ACTION_ATTRIBUTIVE_MARKERS: &[&str] = &[
    "着", "地", "正", "系", "端", "握", "敲打", "呼喊", "装", "骂", "过", "了", "曾", "曾经",
    "被", "把",
];

const GRAMMAR_NOUN_PHRASE_STOPS: &[&str] = &[
    "乔装打扮", "穿着", "套着", "戴着", "拿着", "手持", "手拄", "留着", "梳着", "走", "站",
    "坐", "有", "是", "把", "被", "将", "正", "正在", "在", "对", "向", "朝", "和", "与", "跟",
    "给", "为", "从", "由", "说", "说道", "问", "回答", "看", "望",
];

pub fn pos_of(m: &TermMatch<'_>) -> TermPos {
    if let Some(rp) = m.runtime_pos {
        return rp;
    }
    let src = m.source.as_ref();
    match m.dict_type {
        QuickDictType::Name => {
            if is_location_source(src) {
                TermPos::Location
            } else if is_person_head(m) {
                TermPos::Person
            } else {
                TermPos::Name
            }
        }
        QuickDictType::Pronoun => TermPos::Pronoun,
        QuickDictType::Ignore => TermPos::Function,
        QuickDictType::Phonetic | QuickDictType::LuatNhan => TermPos::Unknown,
        QuickDictType::Term | QuickDictType::VietPhrase => infer_lexical_pos(m),
    }
}

fn infer_lexical_pos(m: &TermMatch<'_>) -> TermPos {
    let src = m.source.as_ref();
    let tgt = m.target.as_ref();
    if is_location_modifier(m) || is_location_source(src) {
        TermPos::Location
    } else if is_person_head(m) {
        TermPos::Person
    } else if tgt.chars().any(|c| c.is_uppercase()) {
        TermPos::Name
    } else if is_possessive_owner(m) {
        TermPos::Pronoun
    } else if src.ends_with('地') || ADVERBIAL_SOURCES.iter().any(|s| src.contains(s)) {
        TermPos::Adverb
    } else if is_noun_source(src) {
        TermPos::Noun
    } else if is_descriptive_modifier(m) {
        TermPos::Adjective
    } else if is_verb_source(src, tgt) {
        TermPos::Verb
    } else if m.project_owned {
        TermPos::Noun
    } else {
        TermPos::Unknown
    }
}

#[inline]
fn is_location_source(source: &str) -> bool {
    LOCATION_MODIFIER_SUFFIXES.iter().any(|s| source.ends_with(s))
        || LOCATION_ENTITY_SUFFIXES.iter().any(|s| source.ends_with(s))
}

#[inline]
fn is_location_modifier(m: &TermMatch<'_>) -> bool {
    let source = m.source.as_ref();
    LOCATION_MODIFIER_SUFFIXES.iter().any(|s| source.ends_with(s))
}

#[inline]
fn is_noun_source(source: &str) -> bool {
    NOUN_SOURCE_SUFFIXES.iter().any(|s| source.ends_with(s))
}

#[inline]
fn is_verb_source(source: &str, target: &str) -> bool {
    if VERB_SOURCE_SUFFIXES.iter().any(|s| source.ends_with(s))
        || VERB_SOURCE_PREFIXES.iter().any(|s| source.starts_with(s))
    {
        return true;
    }
    let lower = target.to_lowercase();
    VERB_TARGET_PREFIXES.iter().any(|p| lower.starts_with(p))
}

#[inline]
fn is_verb_or_action(m: &TermMatch<'_>, target: &str) -> bool {
    if pos_of(m) == TermPos::Verb {
        return true;
    }
    is_verb_source(m.source.as_ref(), target)
}

#[inline]
fn is_action_attributive_modifier(m: &TermMatch<'_>, target: &str) -> bool {
    let p = pos_of(m);
    if p == TermPos::Verb || p == TermPos::Adverb {
        return true;
    }
    let src = m.source.as_ref();
    if ACTION_ATTRIBUTIVE_MARKERS.iter().any(|a| src.contains(a)) {
        return true;
    }
    is_verb_source(src, target)
}

#[inline]
fn is_descriptive_modifier(m: &TermMatch<'_>) -> bool {
    let source = m.source.as_ref();
    if DESCRIPTIVE_MODIFIER_SOURCES.contains(&source) {
        return true;
    }
    if source.chars().any(|c| DESCRIPTIVE_MODIFIER_CHARS.contains(&c)) {
        return true;
    }
    let lower = m.target.to_lowercase();
    DESCRIPTIVE_MODIFIER_TARGET_PREFIXES
        .iter()
        .any(|p| lower.starts_with(p))
}

fn is_person_head(m: &TermMatch<'_>) -> bool {
    let source = m.source.as_ref();
    if PERSON_HEAD_SUFFIXES.iter().any(|s| source.ends_with(s)) {
        return true;
    }
    let target = m.target.to_lowercase();
    let words: Vec<&str> = target.split_whitespace().collect();
    PERSON_HEAD_TARGETS.iter().any(|pt| {
        if pt.contains(' ') {
            target == *pt || target.contains(pt)
        } else {
            words.contains(pt)
        }
    })
}

fn is_possessive_owner(m: &TermMatch<'_>) -> bool {
    let source = m.source.as_ref();
    if POSSESSIVE_OWNER_SOURCES.contains(&source) {
        return true;
    }
    if m.dict_type == QuickDictType::Name || is_person_head(m) {
        return true;
    }
    let target = m.target.as_ref();
    if target.chars().any(|c| c.is_uppercase()) && is_likely_person_name(target, source) {
        return true;
    }
    let normalized = target.to_lowercase();
    let words: Vec<&str> = normalized.split_whitespace().collect();
    if POSSESSIVE_OWNER_TARGETS.iter().any(|to| {
        if to.contains(' ') {
            normalized == *to || normalized.contains(to)
        } else {
            words.contains(to)
        }
    }) {
        return true;
    }
    false
}

fn is_likely_person_name(target: &str, source: &str) -> bool {
    if source.chars().any(|c| NON_PERSON_SOURCE_CHARS.contains(&c)) {
        return false;
    }
    if NON_PERSON_SOURCE_CHARS
        .iter()
        .any(|c| source.ends_with(*c))
    {
        return false;
    }
    let words: Vec<&str> = target.split_whitespace().collect();
    if !(2..=4).contains(&words.len()) {
        return false;
    }
    if !words
        .iter()
        .all(|w| w.chars().next().is_some_and(|c| c.is_uppercase()))
    {
        return false;
    }
    let lower = target.to_lowercase();
    !NON_PERSON_TARGET_WORDS.iter().any(|w| lower.contains(w))
}

fn is_age_modifier(m: &TermMatch<'_>) -> bool {
    let source = m.source.as_ref();
    if source.encode_utf16().count() >= 2 && source.ends_with('岁') {
        let num_part = &source[..source.len() - '岁'.len_utf8()];
        if num_part.chars().all(|c| digit_value(c).is_some() || c == '十' || c == '百') {
            return true;
        }
    }
    let target = m.target.trim().to_lowercase();
    if let Some(prefix) = target.strip_suffix("tuổi") {
        let trimmed = prefix.trim();
        return !trimmed.is_empty() && trimmed.chars().all(|c| c.is_ascii_digit() || c.is_whitespace());
    }
    false
}

#[inline]
fn accepts_compatible_pos(accepted_mask: u16, actual: TermPos) -> bool {
    if accepted_mask == 0 || (accepted_mask & actual.mask()) != 0 {
        return true;
    }
    if (accepted_mask & TermPos::Noun.mask()) != 0
        && matches!(
            actual,
            TermPos::Noun | TermPos::Person | TermPos::Name | TermPos::Location
        )
    {
        return true;
    }
    if (accepted_mask & TermPos::Person.mask()) != 0 && actual == TermPos::Name {
        return true;
    }
    false
}

fn render_person_modifier(m: &TermMatch<'_>) -> Option<String> {
    let source = m.source.as_ref();
    if source.ends_with('衣') {
        if let Some(first) = source.chars().next() {
            let color = match first {
                '黑' => Some("đen"),
                '白' => Some("trắng"),
                '红' => Some("đỏ"),
                '青' => Some("xanh"),
                '蓝' => Some("xanh lam"),
                '绿' => Some("xanh lá"),
                '紫' => Some("tím"),
                '黄' => Some("vàng"),
                '灰' => Some("xám"),
                _ => None,
            };
            if let Some(c) = color {
                return Some(format!("áo {c}"));
            }
        }
    }
    let lower = m.target.to_lowercase();
    if lower.starts_with("áo ") {
        Some(m.target.to_string())
    } else if lower.starts_with("trang phục màu ") {
        let prefix_len = "trang phục màu ".len();
        if m.target.len() >= prefix_len {
            Some(format!("áo {}", m.target[prefix_len..].trim()))
        } else {
            None
        }
    } else {
        None
    }
}

#[inline]
fn is_noun_compatible_pos(pos: TermPos) -> bool {
    matches!(
        pos,
        TermPos::Noun | TermPos::Person | TermPos::Name | TermPos::Location
    )
}

#[inline]
fn is_grammar_break_pos(pos: TermPos) -> bool {
    matches!(pos, TermPos::Verb | TermPos::Adverb | TermPos::Function)
}

// ---------- Structured Number & Date/Time Matchers ----------

pub fn may_start_structured(text: &Utf16Text<'_>, offset: usize) -> bool {
    if offset >= text.u16_len() {
        return false;
    }
    let cu = text.u16s[offset];
    if let Some(ch) = char::from_u32(cu as u32) {
        if chapter_heading_starts_with(ch) || matches!(ch, '正' | '上' | '中' | '下' | '序' | '楔' | '引' | '终' | '終' | '尾' | '后' | '後' | '番' | '外') {
            return true;
        }
        return ch.is_ascii_digit()
            || ('０'..='９').contains(&ch)
            || digit_value(ch).is_some()
            || is_chinese_multiplier_or_section(ch)
            || matches!(
                ch,
                '第' | '上'
                    | '下'
                    | '前'
                    | '后'
                    | '後'
                    | '周'
                    | '週'
                    | '星'
                    | '礼'
                    | '禮'
                    | '早'
                    | '晚'
                    | '傍'
                    | '深'
                    | '凌'
                    | '半'
                    | '百'
                    | '点'
                    | '點'
                    | '.'
                    | '．'
            );
    }
    false
}

#[inline]
fn chapter_heading_starts_with(ch: char) -> bool {
    matches!(
        ch,
        '第' | '章' | '回' | '节' | '節' | '卷' | '部' | '篇' | '集' | '幕' | '季'
    )
}

#[inline]
fn is_chinese_multiplier_or_section(ch: char) -> bool {
    matches!(
        ch,
        '十' | '拾' | '百' | '佰' | '千' | '仟' | '万' | '萬' | '亿' | '億' | '兆'
    )
}

#[inline]
fn digit_value(ch: char) -> Option<i64> {
    if ch.is_ascii_digit() {
        return Some((ch as u8 - b'0') as i64);
    }
    if ('０'..='９').contains(&ch) {
        return Some((ch as u32 - '０' as u32) as i64);
    }
    match ch {
        '零' | '〇' => Some(0),
        '一' | '壹' => Some(1),
        '二' | '贰' | '貳' | '两' | '兩' => Some(2),
        '三' | '叁' | '參' => Some(3),
        '四' | '肆' => Some(4),
        '五' | '伍' => Some(5),
        '六' | '陆' | '陸' => Some(6),
        '七' | '柒' => Some(7),
        '八' | '捌' => Some(8),
        '九' | '玖' => Some(9),
        _ => None,
    }
}

fn parse_quick_number(value: &str) -> Option<String> {
    let mut normalized = String::with_capacity(value.len());
    for ch in value.trim().chars() {
        if ('０'..='９').contains(&ch) {
            normalized.push((b'0' + (ch as u32 - '０' as u32) as u8) as char);
        } else if ch == '．' {
            normalized.push('.');
        } else {
            normalized.push(ch);
        }
    }
    if normalized.trim().is_empty() {
        return None;
    }
    if normalized.chars().all(|c| c.is_ascii_digit() || c == '.') {
        return Some(normalized.trim_end_matches('.').to_string());
    }
    if let Some(p_idx) = normalized.find(['点', '點', '.']) {
        let integer = parse_qt_chinese_integer(&normalized[..p_idx])?;
        let sep_len = normalized[p_idx..].chars().next()?.len_utf8();
        let dec: String = normalized[p_idx + sep_len..]
            .chars()
            .filter_map(digit_value)
            .map(|d| d.to_string())
            .collect();
        return if dec.is_empty() {
            Some(integer.to_string())
        } else {
            Some(format!("{integer}.{dec}"))
        };
    }
    parse_qt_chinese_integer(&normalized).map(|n| n.to_string())
}

fn parse_qt_chinese_integer(value: &str) -> Option<i64> {
    if value.trim().is_empty() {
        return Some(0);
    }
    if value.chars().all(|c| c.is_ascii_digit()) {
        return value.parse::<i64>().ok();
    }
    let mut remaining = value;
    let mut total = 0i64;
    for (sec, sec_val) in [
        ('兆', 1_000_000_000_000i64),
        ('亿', 100_000_000i64),
        ('億', 100_000_000i64),
        ('万', 10_000i64),
        ('萬', 10_000i64),
    ] {
        if let Some(idx) = remaining.find(sec) {
            let lhs = &remaining[..idx];
            let section_val = parse_chinese_under_ten_thousand(lhs)
                .filter(|&v| v > 0)
                .unwrap_or(1);
            total += section_val * sec_val;
            remaining = &remaining[idx + sec.len_utf8()..];
        }
    }
    Some(total + parse_chinese_under_ten_thousand(remaining)?)
}

fn parse_chinese_under_ten_thousand(value: &str) -> Option<i64> {
    if value.trim().is_empty() {
        return Some(0);
    }
    if value.chars().all(|c| digit_value(c).is_some()) {
        let mut s = String::new();
        for ch in value.chars() {
            s.push_str(&digit_value(ch)?.to_string());
        }
        return s.parse::<i64>().ok();
    }
    let mut result = 0i64;
    let mut number: Option<i64> = None;
    for ch in value.chars() {
        if let Some(d) = digit_value(ch) {
            number = Some(d);
            continue;
        }
        let mult = match ch {
            '十' | '拾' => 10i64,
            '百' | '佰' => 100i64,
            '千' | '仟' => 1000i64,
            _ => return None,
        };
        result += number.unwrap_or(1) * mult;
        number = None;
    }
    Some(result + number.unwrap_or(0))
}

struct StructuredRegexes {
    special_chapter: Regex,
    chapter_prefix: Regex,
    chapter_suffix: Regex,
    ordinal_noun: Regex,
    ordinal_place: Regex,
    full_date: Regex,
    year_month: Regex,
    month_day: Regex,
    weekday: Regex,
    digital_time: Regex,
    time_min_sec: Regex,
    time_half: Regex,
    time_quarter: Regex,
    time_min: Regex,
    time_hour: Regex,
    percent_prefix: Regex,
    percent_suffix: Regex,
    number_unit: Regex,
    decimal_number: Regex,
}

static STRUCTURED_RES: OnceLock<StructuredRegexes> = OnceLock::new();

fn s_regexes() -> &'static StructuredRegexes {
    STRUCTURED_RES.get_or_init(|| {
        let num_chars = r"0-9０-９零〇一壹二贰貳两兩三叁參四肆五伍六陆陸七柒八捌九玖十拾百佰千仟万萬亿億兆点點.．";
        let date_chars = r"0-9０-９零〇一壹二贰貳两兩三叁參四肆五伍六陆陸七柒八捌九玖十拾百佰千仟";
        let dec_digits = r"0-9０-９零〇一壹二贰貳两兩三叁參四肆五伍六陆陸七柒八捌九玖";
        let time_prefix = "(早晨|早上|上午|中午|下午|傍晚|晚上|深夜|凌晨|半夜)?";
        let chapter_labels = "章节|章節|章|回|节|節|卷|部|篇|集|幕|季";

        let special = Regex::new(
            r"^(?:正文部分|番外篇|番外章|番外卷|正文卷|上卷|中卷|下卷|序章|序幕|楔子|引子|终章|終章|尾声|尾聲|后记|後記|番外|外传|外傳)",
        ).unwrap();

        let unit_keys_sorted: Vec<&str> = NUMBER_UNIT_TEMPLATES.iter().map(|(k, _)| *k).collect();
        let units_alt = unit_keys_sorted
            .into_iter()
            .map(regex::escape)
            .collect::<Vec<_>>()
            .join("|");

        StructuredRegexes {
            special_chapter: special,
            chapter_prefix: Regex::new(&format!(r"^(?:第\s*)+([{num_chars}]+)\s*({chapter_labels})")).unwrap(),
            chapter_suffix: Regex::new(&format!(r"^({chapter_labels})\s*([{num_chars}]+)")).unwrap(),
            ordinal_noun: Regex::new(&format!(r"^第\s*([{num_chars}]+)\s*(条命|條命)")).unwrap(),
            ordinal_place: Regex::new(&format!(r"^第\s*([{num_chars}]+)\s*([层層楼樓区區号號位次])")).unwrap(),
            full_date: Regex::new(&format!(r"^([{date_chars}]+)\s*年\s*([{date_chars}]+)\s*月\s*([{date_chars}]+)\s*(?:日|号|號)")).unwrap(),
            year_month: Regex::new(&format!(r"^([{date_chars}]+)\s*年\s*([{date_chars}]+)\s*月")).unwrap(),
            month_day: Regex::new(&format!(r"^([{date_chars}]+)\s*月\s*([{date_chars}]+)\s*(?:日|号|號)")).unwrap(),
            weekday: Regex::new(r"^(?:星期|周|週|礼拜|禮拜)([一二三四五六日天])").unwrap(),
            digital_time: Regex::new(r"^(\d{1,2})\s*[:：]\s*(\d{1,2})(?:\s*[:：]\s*(\d{1,2}))?").unwrap(),
            time_min_sec: Regex::new(&format!(r"^{time_prefix}\s*([{date_chars}]+)\s*(?:点|點|时|時)\s*([{date_chars}]+)\s*分\s*([{date_chars}]+)\s*秒")).unwrap(),
            time_half: Regex::new(&format!(r"^{time_prefix}\s*([{date_chars}]+)\s*(?:点|點|时|時)\s*半")).unwrap(),
            time_quarter: Regex::new(&format!(r"^{time_prefix}\s*([{date_chars}]+)\s*(?:点|點|时|時)\s*(一刻|三刻|刻)")).unwrap(),
            time_min: Regex::new(&format!(r"^{time_prefix}\s*([{date_chars}]+)\s*(?:点|點|时|時)\s*([{date_chars}]+)\s*分")).unwrap(),
            time_hour: Regex::new(&format!(r"^{time_prefix}\s*([{date_chars}]+)\s*(?:点|點|时|時)")).unwrap(),
            percent_prefix: Regex::new(&format!(r"^百分之\s*([{num_chars}]+)")).unwrap(),
            percent_suffix: Regex::new(&format!(r"^([{num_chars}]+)\s*(?:%|％)")).unwrap(),
            number_unit: Regex::new(&format!(
                r"^([{num_chars}]+)\s*({units_alt})(左右|来|來|多|余|餘|以上|以下|以内|內|内|以外|外|之前|前|之后|後|后)?"
            )).unwrap(),
            decimal_number: Regex::new(&format!(r"^([{dec_digits}]*[点點.．][{dec_digits}]+)")).unwrap(),
        }
    })
}

const NUMBER_UNIT_TEMPLATES: &[(&str, &str)] = &[
    ("立方米", "{n} m³"),
    ("平方公里", "{n} km²"),
    ("个孩子", "{n} đứa trẻ"),
    ("個孩子", "{n} đứa trẻ"),
    ("个小孩", "{n} đứa trẻ"),
    ("個小孩", "{n} đứa trẻ"),
    ("个男孩", "{n} bé trai"),
    ("個男孩", "{n} bé trai"),
    ("个女孩", "{n} bé gái"),
    ("個女孩", "{n} bé gái"),
    ("个男娃", "{n} bé trai"),
    ("個男娃", "{n} bé trai"),
    ("个女娃", "{n} bé gái"),
    ("個女娃", "{n} bé gái"),
    ("个儿子", "{n} con trai"),
    ("個兒子", "{n} con trai"),
    ("个女儿", "{n} con gái"),
    ("個女兒", "{n} con gái"),
    ("个大人", "{n} người lớn"),
    ("個大人", "{n} người lớn"),
    ("个外孙", "{n} cháu ngoại"),
    ("個外孫", "{n} cháu ngoại"),
    ("千万美元", "{n} chục triệu đô la Mỹ"),
    ("元人民币", "{n} nhân dân tệ"),
    ("人民币", "{n} nhân dân tệ"),
    ("越南盾", "{n} đồng Việt Nam"),
    ("个人", "{n} người"),
    ("個人", "{n} người"),
    ("万美元", "{n} vạn đô la Mỹ"),
    ("千万元", "{n} chục triệu tệ"),
    ("两银子", "{n} lượng bạc"),
    ("两黄金", "{n} lượng vàng"),
    ("个小时", "{n} giờ"),
    ("平方米", "{n} m²"),
    ("美金", "{n} đô la Mỹ"),
    ("欧元", "{n} euro"),
    ("歐元", "{n} euro"),
    ("日元", "{n} yên"),
    ("港币", "{n} đô la Hồng Kông"),
    ("英镑", "{n} bảng Anh"),
    ("毫升", "{n} ml"),
    ("公顷", "{n} hecta"),
    ("毫克", "{n} mg"),
    ("条命", "{n} cuộc đời"),
    ("條命", "{n} cuộc đời"),
    ("美元", "{n} đô la Mỹ"),
    ("万元", "{n} vạn tệ"),
    ("块钱", "{n} tệ"),
    ("分钱", "{n} xu"),
    ("文钱", "{n} đồng"),
    ("金币", "{n} kim tệ"),
    ("银币", "{n} ngân tệ"),
    ("铜币", "{n} đồng tệ"),
    ("灵石", "{n} linh thạch"),
    ("个月", "{n} tháng"),
    ("星期", "{n} tuần"),
    ("小时", "{n} giờ"),
    ("分钟", "{n} phút"),
    ("秒钟", "{n} giây"),
    ("公里", "{n} km"),
    ("千米", "{n} km"),
    ("平米", "{n} m²"),
    ("厘米", "{n} cm"),
    ("公分", "{n} cm"),
    ("毫米", "{n} mm"),
    ("公斤", "{n} kg"),
    ("千克", "{n} kg"),
    ("万人", "{n} vạn người"),
    ("升", "{n} lít"),
    ("亩", "{n} mẫu"),
    ("克", "{n} g"),
    ("名", "{n} người"),
    ("位", "{n} người"),
    ("条", "{n} con"),
    ("双", "{n} đôi"),
    ("套", "{n} bộ"),
    ("元", "{n} tệ"),
    ("块", "{n} tệ"),
    ("角", "{n} hào"),
    ("毛", "{n} hào"),
    ("文", "{n} đồng"),
    ("年", "{n} năm"),
    ("月", "{n} tháng"),
    ("天", "{n} ngày"),
    ("日", "{n} ngày"),
    ("号", "số {n}"),
    ("分", "{n} phút"),
    ("秒", "{n} giây"),
    ("刻", "{n} khắc"),
    ("米", "{n} mét"),
    ("里", "{n} dặm"),
    ("丈", "{n} trượng"),
    ("尺", "{n} thước"),
    ("寸", "{n} tấc"),
    ("斤", "{n} cân"),
    ("吨", "{n} tấn"),
    ("岁", "{n} tuổi"),
    ("层", "{n} tầng"),
    ("層", "{n} tầng"),
    ("楼", "{n} lầu"),
    ("樓", "{n} lầu"),
    ("区", "khu {n}"),
    ("區", "khu {n}"),
    ("级", "cấp {n}"),
    ("倍", "{n} lần"),
    ("人", "{n} người"),
    ("个", "{n} cái"),
    ("只", "{n} con"),
    ("头", "{n} con"),
    ("匹", "{n} con"),
    ("本", "{n} quyển"),
    ("张", "{n} tấm"),
    ("枚", "{n} viên"),
    ("颗", "{n} viên"),
    ("辆", "{n} chiếc"),
    ("座", "{n} tòa"),
    ("件", "{n} món"),
    ("道", "{n} đạo"),
    ("门", "{n} môn"),
    ("次", "{n} lần"),
    ("遍", "{n} lượt"),
    ("种", "{n} loại"),
];

pub fn best_structured_match(text: &Utf16Text<'_>, offset: usize) -> Option<StructuredMatch> {
    if offset >= text.u16_len() {
        return None;
    }
    let byte_off = text.byte_of_u16(offset);
    let tail = &text.utf8[byte_off..];
    let first_char = tail.chars().next()?;

    let mut best: Option<StructuredMatch> = None;
    let mut consider = |cand: Option<StructuredMatch>| {
        let Some(c) = cand else {
            return;
        };
        let replace = match &best {
            None => true,
            Some(cur) => {
                c.end_exclusive > cur.end_exclusive
                    || (c.end_exclusive == cur.end_exclusive && c.priority > cur.priority)
            }
        };
        if replace {
            best = Some(c);
        }
    };

    if first_char == '第' {
        consider(match_chapter_heading(text, offset, byte_off, tail));
        consider(match_ordinal_noun(text, offset, byte_off, tail));
        consider(match_ordinal_place(text, offset, byte_off, tail));
    } else if chapter_heading_starts_with(first_char)
        || matches!(first_char, '正' | '上' | '中' | '下' | '序' | '楔' | '引' | '终' | '終' | '尾' | '后' | '後' | '番' | '外')
    {
        consider(match_chapter_heading(text, offset, byte_off, tail));
    }

    if matches!(first_char, '星' | '周' | '週' | '礼' | '禮') {
        consider(match_weekday_full_date(text, offset, byte_off, tail));
        consider(match_weekday(text, offset, byte_off, tail));
    }

    if matches!(first_char, '早' | '上' | '中' | '下' | '傍' | '晚' | '深' | '凌' | '半') {
        consider(match_chinese_time(text, offset, byte_off, tail));
    }

    if first_char.is_ascii_digit()
        || ('０'..='９').contains(&first_char)
        || digit_value(first_char).is_some()
        || is_chinese_multiplier_or_section(first_char)
        || matches!(first_char, '点' | '點' | '.' | '．')
    {
        consider(match_full_date(text, offset, byte_off, tail));
        consider(match_year_month(text, offset, byte_off, tail));
        consider(match_month_day(text, offset, byte_off, tail));
        consider(match_digital_time(text, offset, byte_off, tail));
        consider(match_chinese_time(text, offset, byte_off, tail));
        consider(match_percent(text, offset, byte_off, tail));
        consider(match_number_unit(text, offset, byte_off, tail));
        consider(match_decimal_number(text, offset, byte_off, tail));
    }

    best
}

fn match_chapter_heading(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let re = s_regexes();
    if let Some(m) = re.special_chapter.find(tail) {
        let tr = match m.as_str() {
            "正文卷" => "Chính văn",
            "正文部分" => "Phần chính văn",
            "上卷" => "Quyển thượng",
            "中卷" => "Quyển trung",
            "下卷" => "Quyển hạ",
            "序章" => "Chương mở đầu",
            "序幕" => "Màn mở đầu",
            "楔子" | "引子" => "Dẫn nhập",
            "终章" | "終章" => "Chương cuối",
            "尾声" | "尾聲" => "Vĩ thanh",
            "后记" | "後記" => "Hậu ký",
            "番外卷" => "Quyển ngoại truyện",
            "番外篇" | "番外章" | "番外" | "外传" | "外傳" => "Ngoại truyện",
            _ => return None,
        };
        return Some(StructuredMatch {
            end_exclusive: text.u16_of_byte(byte_off + m.end()),
            translation: tr.to_string(),
            priority: TRUSTED_GRAMMAR_PRIORITY + 80,
            is_person: false,
        });
    }
    if let Some(caps) = re.chapter_prefix.captures(tail) {
        let num = parse_chapter_number(&caps[1])?;
        let label = chapter_label(&caps[2])?;
        let end_u16 = text.u16_of_byte(byte_off + caps.get(0).unwrap().end());
        return Some(StructuredMatch {
            end_exclusive: end_u16,
            translation: format!("{label} {num}"),
            priority: TRUSTED_GRAMMAR_PRIORITY + 70,
            is_person: false,
        });
    }
    if let Some(caps) = re.chapter_suffix.captures(tail) {
        let label = chapter_label(&caps[1])?;
        let num = parse_chapter_number(&caps[2])?;
        let end_u16 = text.u16_of_byte(byte_off + caps.get(0).unwrap().end());
        return Some(StructuredMatch {
            end_exclusive: end_u16,
            translation: format!("{label} {num}"),
            priority: TRUSTED_GRAMMAR_PRIORITY + 60,
            is_person: false,
        });
    }
    None
}

#[inline]
fn chapter_label(raw: &str) -> Option<&'static str> {
    match raw {
        "章节" | "章節" | "章" => Some("Chương"),
        "回" => Some("Hồi"),
        "节" | "節" => Some("Tiết"),
        "卷" => Some("Quyển"),
        "部" => Some("Phần"),
        "篇" => Some("Thiên"),
        "集" => Some("Tập"),
        "幕" => Some("Màn"),
        "季" => Some("Mùa"),
        _ => None,
    }
}

fn parse_chapter_number(value: &str) -> Option<String> {
    if let Some(n) = parse_chinese_numeral(value) {
        return Some(n.to_string());
    }
    let num = parse_quick_number(value)?;
    if num.contains('.') {
        Some(num)
    } else {
        let trimmed = num.trim_start_matches('0');
        Some(if trimmed.is_empty() {
            "0".to_string()
        } else {
            trimmed.to_string()
        })
    }
}

fn match_ordinal_noun(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let caps = s_regexes().ordinal_noun.captures(tail)?;
    let num = parse_quick_number(&caps[1])?;
    let unit = &caps[2];
    if unit != "条命" && unit != "條命" {
        return None;
    }
    Some(StructuredMatch {
        end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
        translation: format!("cuộc đời thứ {num}"),
        priority: TRUSTED_GRAMMAR_PRIORITY + 330,
        is_person: false,
    })
}

fn match_ordinal_place(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let caps = s_regexes().ordinal_place.captures(tail)?;
    let num = parse_quick_number(&caps[1])?;
    let tr = match &caps[2] {
        "层" | "層" => format!("tầng {num}"),
        "楼" | "樓" => format!("lầu {num}"),
        "区" | "區" => format!("khu {num}"),
        "号" | "號" => format!("số {num}"),
        "位" => format!("vị thứ {num}"),
        "次" => format!("lần thứ {num}"),
        _ => return None,
    };
    Some(StructuredMatch {
        end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
        translation: tr,
        priority: 82,
        is_person: false,
    })
}

fn weekday_translation(d: &str) -> Option<&'static str> {
    match d {
        "一" => Some("thứ hai"),
        "二" => Some("thứ ba"),
        "三" => Some("thứ tư"),
        "四" => Some("thứ năm"),
        "五" => Some("thứ sáu"),
        "六" => Some("thứ bảy"),
        "日" | "天" => Some("chủ nhật"),
        _ => None,
    }
}

fn match_weekday(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let caps = s_regexes().weekday.captures(tail)?;
    let w = weekday_translation(&caps[1])?;
    Some(StructuredMatch {
        end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
        translation: w.to_string(),
        priority: TRUSTED_GRAMMAR_PRIORITY + 220,
        is_person: false,
    })
}

fn match_weekday_full_date(
    text: &Utf16Text<'_>,
    offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let wk = match_weekday(text, offset, byte_off, tail)?;
    let wk_end_byte = text.byte_of_u16(wk.end_exclusive);
    let date_caps = s_regexes().full_date.captures(&text.utf8[wk_end_byte..])?;
    let y = parse_quick_number(&date_caps[1])?;
    let m = parse_quick_number(&date_caps[2])?;
    let d = parse_quick_number(&date_caps[3])?;
    let end_u16 = text.u16_of_byte(wk_end_byte + date_caps.get(0).unwrap().end());
    Some(StructuredMatch {
        end_exclusive: end_u16,
        translation: format!("{}, ngày {d} tháng {m} năm {y}", wk.translation),
        priority: TRUSTED_GRAMMAR_PRIORITY + 300,
        is_person: false,
    })
}

fn match_full_date(
    text: &Utf16Text<'_>,
    offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let caps = s_regexes().full_date.captures(tail)?;
    let y = parse_quick_number(&caps[1])?;
    let m = parse_quick_number(&caps[2])?;
    let d = parse_quick_number(&caps[3])?;
    let rendered = format!("ngày {d} tháng {m} năm {y}");
    let date_end_byte = byte_off + caps.get(0).unwrap().end();
    let date_end_u16 = text.u16_of_byte(date_end_byte);
    if let Some(wk) = match_weekday(text, offset, date_end_byte, &text.utf8[date_end_byte..]) {
        Some(StructuredMatch {
            end_exclusive: wk.end_exclusive,
            translation: format!("{rendered}, {}", wk.translation),
            priority: TRUSTED_GRAMMAR_PRIORITY + 300,
            is_person: false,
        })
    } else {
        Some(StructuredMatch {
            end_exclusive: date_end_u16,
            translation: rendered,
            priority: TRUSTED_GRAMMAR_PRIORITY + 300,
            is_person: false,
        })
    }
}

fn match_year_month(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let caps = s_regexes().year_month.captures(tail)?;
    let y = parse_quick_number(&caps[1])?;
    let m = parse_quick_number(&caps[2])?;
    Some(StructuredMatch {
        end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
        translation: format!("tháng {m} năm {y}"),
        priority: TRUSTED_GRAMMAR_PRIORITY + 260,
        is_person: false,
    })
}

fn match_month_day(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let caps = s_regexes().month_day.captures(tail)?;
    let m = parse_quick_number(&caps[1])?;
    let d = parse_quick_number(&caps[2])?;
    Some(StructuredMatch {
        end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
        translation: format!("ngày {d} tháng {m}"),
        priority: TRUSTED_GRAMMAR_PRIORITY + 260,
        is_person: false,
    })
}

fn match_digital_time(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let caps = s_regexes().digital_time.captures(tail)?;
    let mut tr = format!("{} giờ {} phút", &caps[1], &caps[2]);
    if let Some(sec) = caps.get(3) {
        if !sec.as_str().is_empty() {
            tr.push_str(&format!(" {} giây", sec.as_str()));
        }
    }
    Some(StructuredMatch {
        end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
        translation: tr,
        priority: TRUSTED_GRAMMAR_PRIORITY + 300,
        is_person: false,
    })
}

#[inline]
fn time_prefix_vi(raw: &str) -> &'static str {
    match raw {
        "早晨" | "早上" | "上午" => "sáng",
        "中午" => "trưa",
        "下午" => "chiều",
        "傍晚" => "chiều tối",
        "晚上" => "tối",
        "深夜" => "đêm",
        "凌晨" => "sáng sớm",
        "半夜" => "nửa đêm",
        _ => "",
    }
}

fn match_chinese_time(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let re = s_regexes();
    if let Some(caps) = re.time_min_sec.captures(tail) {
        let period = time_prefix_vi(caps.get(1).map(|m| m.as_str()).unwrap_or(""));
        let h = parse_quick_number(&caps[2])?;
        let m = parse_quick_number(&caps[3])?;
        let s = parse_quick_number(&caps[4])?;
        let mut tr = format!("{h} giờ {m} phút {s} giây");
        if !period.is_empty() {
            tr.push(' ');
            tr.push_str(period);
        }
        return Some(StructuredMatch {
            end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
            translation: tr,
            priority: TRUSTED_GRAMMAR_PRIORITY + 320,
            is_person: false,
        });
    }
    if let Some(caps) = re.time_half.captures(tail) {
        let period = time_prefix_vi(caps.get(1).map(|m| m.as_str()).unwrap_or(""));
        let h = parse_quick_number(&caps[2])?;
        let mut tr = format!("{h} giờ rưỡi");
        if !period.is_empty() {
            tr.push(' ');
            tr.push_str(period);
        }
        return Some(StructuredMatch {
            end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
            translation: tr,
            priority: TRUSTED_GRAMMAR_PRIORITY + 300,
            is_person: false,
        });
    }
    if let Some(caps) = re.time_quarter.captures(tail) {
        let period = time_prefix_vi(caps.get(1).map(|m| m.as_str()).unwrap_or(""));
        let h = parse_quick_number(&caps[2])?;
        let min = if &caps[3] == "三刻" { "45" } else { "15" };
        let mut tr = format!("{h} giờ {min} phút");
        if !period.is_empty() {
            tr.push(' ');
            tr.push_str(period);
        }
        return Some(StructuredMatch {
            end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
            translation: tr,
            priority: TRUSTED_GRAMMAR_PRIORITY + 300,
            is_person: false,
        });
    }
    if let Some(caps) = re.time_min.captures(tail) {
        let period = time_prefix_vi(caps.get(1).map(|m| m.as_str()).unwrap_or(""));
        let h = parse_quick_number(&caps[2])?;
        let m = parse_quick_number(&caps[3])?;
        let mut tr = format!("{h} giờ {m} phút");
        if !period.is_empty() {
            tr.push(' ');
            tr.push_str(period);
        }
        return Some(StructuredMatch {
            end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
            translation: tr,
            priority: TRUSTED_GRAMMAR_PRIORITY + 300,
            is_person: false,
        });
    }
    if let Some(caps) = re.time_hour.captures(tail) {
        let period = time_prefix_vi(caps.get(1).map(|m| m.as_str()).unwrap_or(""));
        let h = parse_quick_number(&caps[2])?;
        let matched = caps.get(0).unwrap().as_str();
        let unit = if !period.is_empty()
            || matched.ends_with('时')
            || matched.ends_with('時')
            || matched.contains('整')
            || matched.contains("左右")
        {
            "giờ"
        } else {
            "điểm"
        };
        let mut tr = format!("{h} {unit}");
        if !period.is_empty() {
            tr.push(' ');
            tr.push_str(period);
        }
        return Some(StructuredMatch {
            end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
            translation: tr,
            priority: TRUSTED_GRAMMAR_PRIORITY + 260,
            is_person: false,
        });
    }
    None
}

fn match_percent(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let re = s_regexes();
    if let Some(caps) = re.percent_prefix.captures(tail) {
        let n = parse_quick_number(&caps[1])?;
        return Some(StructuredMatch {
            end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
            translation: format!("{n}%"),
            priority: TRUSTED_GRAMMAR_PRIORITY + 10,
            is_person: false,
        });
    }
    if let Some(caps) = re.percent_suffix.captures(tail) {
        let n = parse_quick_number(&caps[1])?;
        return Some(StructuredMatch {
            end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
            translation: format!("{n}%"),
            priority: TRUSTED_GRAMMAR_PRIORITY + 10,
            is_person: false,
        });
    }
    None
}

fn match_number_unit(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let caps = s_regexes().number_unit.captures(tail)?;
    let n = parse_quick_number(&caps[1])?;
    let unit = &caps[2];
    let tpl = NUMBER_UNIT_TEMPLATES
        .iter()
        .find(|&&(k, _)| k == unit)
        .map(|&(_, v)| v)?;
    let base = tpl.replace("{n}", &n);
    let mod_str = caps.get(3).map(|m| m.as_str()).unwrap_or("");
    let rendered = match mod_str {
        "左右" | "来" | "來" => format!("khoảng {base}"),
        "多" | "余" | "餘" => format!("hơn {base}"),
        "以上" => format!("trên {base}"),
        "以下" => format!("dưới {base}"),
        "以内" | "內" | "内" => format!("trong vòng {base}"),
        "以外" | "外" => format!("ngoài {base}"),
        "之前" | "前" => format!("{base} trước"),
        "之后" | "後" | "后" => format!("sau {base}"),
        _ => base,
    };
    Some(StructuredMatch {
        end_exclusive: text.u16_of_byte(byte_off + caps.get(0).unwrap().end()),
        translation: rendered,
        priority: TRUSTED_GRAMMAR_PRIORITY + 320,
        is_person: false,
    })
}

fn match_decimal_number(
    text: &Utf16Text<'_>,
    _offset: usize,
    byte_off: usize,
    tail: &str,
) -> Option<StructuredMatch> {
    let caps = s_regexes().decimal_number.captures(tail)?;
    let end_byte = byte_off + caps.get(0).unwrap().end();
    if let Some(next_ch) = text.utf8[end_byte..].chars().next() {
        if matches!(
            next_ch,
            '十' | '拾' | '百' | '佰' | '千' | '仟' | '万' | '萬' | '亿' | '億' | '兆' | '分' | '秒'
        ) {
            return None;
        }
    }
    let num = parse_quick_number(&caps[1])?;
    if !num.contains('.') {
        return None;
    }
    Some(StructuredMatch {
        end_exclusive: text.u16_of_byte(end_byte),
        translation: num,
        priority: TRUSTED_GRAMMAR_PRIORITY + 320,
        is_person: false,
    })
}

// ---------- Grammar Matchers & Template Matching ----------

pub fn best_grammar_match<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &mut RuntimeMatchIndex<'a>,
) -> Option<StructuredMatch> {
    if offset >= text.u16_len() || is_punctuation_or_break_u16(text.u16s[offset]) {
        return None;
    }
    let first_cu = text.u16s[offset];
    let has_terms = !matches.terms_at(offset).is_empty();
    let mut best: Option<StructuredMatch> = None;

    let mut consider = |cand: Option<StructuredMatch>| {
        let Some(c) = cand else {
            return;
        };
        let replace = match &best {
            None => true,
            Some(cur) => {
                c.priority > cur.priority
                    || (c.priority == cur.priority && c.end_exclusive > cur.end_exclusive)
            }
        };
        if replace {
            best = Some(c);
        }
    };

    if has_terms {
        consider(match_place_hierarchy(text, offset, matches));
        consider(match_dynamic_attributive_de(text, offset, matches));
        consider(match_plural_suffix(text, offset, matches));
        consider(match_modifier_head_phrase(offset, matches));
        consider(match_possessive_ordinal_noun(text, offset, matches));
    }
    if first_cu == '为' as u16 {
        consider(match_leading_head_phrase(text, offset, matches));
    }
    if first_cu == '将' as u16 || first_cu == '將' as u16 {
        consider(match_disposal_particle(text, offset, matches));
    }
    if matches!(
        char::from_u32(first_cu as u32),
        Some('有' | '会' | '是' | '能' | '可')
    ) {
        consider(match_interrogative_pattern(text, offset, matches));
    }
    best
}

fn match_place_hierarchy<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<StructuredMatch> {
    let mut cursor = offset;
    let mut pieces: Vec<String> = Vec::new();
    let mut labeled_segments = 0usize;

    if let Some(country) = matches.terms_at(cursor).iter().find(|m| {
        !m.target.trim().is_empty()
            && (matches!(m.source.as_ref(), "中国" | "中國") || m.target.as_ref() == "Trung Quốc")
    }) {
        if best_place_hierarchy_segment_at(text, country.end_exclusive, matches).is_some() {
            pieces.push(country.target.to_string());
            cursor = country.end_exclusive;
        }
    }

    while labeled_segments < MAX_PLACE_HIERARCHY_SEGMENTS {
        let Some((seg_end, seg_tr)) = best_place_hierarchy_segment_at(text, cursor, matches) else {
            break;
        };
        pieces.push(seg_tr);
        cursor = seg_end;
        labeled_segments += 1;
    }

    if labeled_segments == 0 {
        return None;
    }
    if pieces.len() == 1 && cursor - offset < MIN_SINGLE_PLACE_HIERARCHY_CHARS {
        return None;
    }
    Some(StructuredMatch {
        end_exclusive: cursor,
        translation: pieces.join(", "),
        priority: TRUSTED_GRAMMAR_PRIORITY + 40,
        is_person: false,
    })
}

const PLACE_SUFFIXES: &[(&str, &str)] = &[
    ("特别行政区", "đặc khu hành chính"),
    ("自治区", "khu tự trị"),
    ("自治州", "châu tự trị"),
    ("自治县", "huyện tự trị"),
    ("新区", "khu mới"),
    ("街道", "phường"),
    ("大道", "đại lộ"),
    ("省", "tỉnh"),
    ("市", "thành phố"),
    ("县", "huyện"),
    ("區", "quận"),
    ("区", "quận"),
    ("镇", "thị trấn"),
    ("乡", "hương"),
    ("村", "thôn"),
    ("街", "phố"),
    ("路", "đường"),
    ("巷", "ngõ"),
];

fn best_place_hierarchy_segment_at<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<(usize, String)> {
    let mut best: Option<(usize, String)> = None;
    for name in matches
        .terms_at(offset)
        .iter()
        .filter(|m| !m.target.trim().is_empty())
        .take(MAX_SLOT_CANDIDATES)
    {
        if name.end_exclusive >= text.u16_len() {
            continue;
        }
        let byte_after = text.byte_of_u16(name.end_exclusive);
        let tail = &text.utf8[byte_after..];
        for &(suffix, label) in PLACE_SUFFIXES {
            if !tail.starts_with(suffix) {
                continue;
            }
            let suffix_u16 = suffix.encode_utf16().count();
            let cand_end = name.end_exclusive + suffix_u16;
            let norm = name.target.to_lowercase();
            let tr = if norm.starts_with(&format!("{label} ")) {
                name.target.to_string()
            } else {
                format!("{label} {}", name.target)
            };
            let replace = match &best {
                None => true,
                Some((cur_end, cur_tr)) => {
                    cand_end > *cur_end || (cand_end == *cur_end && tr.len() < cur_tr.len())
                }
            };
            if replace {
                best = Some((cand_end, tr));
            }
        }
    }
    best
}

fn match_dynamic_attributive_de<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<StructuredMatch> {
    let de_u16 = '的' as u16;
    let search_limit = (offset + 17).min(text.u16_len());
    let has_de = text.u16s[offset + 1..search_limit].contains(&de_u16);
    if !has_de {
        return None;
    }

    let mut best: Option<StructuredMatch> = None;
    for left in matches
        .terms_at(offset)
        .iter()
        .filter(|m| !m.target.trim().is_empty())
        .take(MAX_SLOT_CANDIDATES)
    {
        let particle_start = left.end_exclusive;
        if text.u16s.get(particle_start) != Some(&de_u16) {
            continue;
        }
        let right_start = particle_start + 1;
        for right in matches
            .terms_at(right_start)
            .iter()
            .filter(|m| !m.target.trim().is_empty())
            .take(MAX_SLOT_CANDIDATES)
        {
            if let Some(tr) =
                render_attributive_de(left, right, left.target.as_ref(), right.target.as_ref(), false)
            {
                let cand = StructuredMatch {
                    end_exclusive: right.end_exclusive,
                    translation: tr,
                    priority: TRUSTED_GRAMMAR_PRIORITY + 20,
                    is_person: false,
                };
                if best
                    .as_ref()
                    .is_none_or(|cur| cand.end_exclusive > cur.end_exclusive)
                {
                    best = Some(cand);
                }
            }
        }
    }
    // Also match V + Obj + 的 + Head (e.g. 装有衣冠的棺椁 -> quan quách chứa y quan)
    for verb in matches
        .terms_at(offset)
        .iter()
        .filter(|m| !m.target.trim().is_empty() && is_verb_or_action(m, m.target.as_ref()))
        .take(MAX_SLOT_CANDIDATES)
    {
        if verb.end_exclusive >= search_limit || text.u16s.get(verb.end_exclusive) == Some(&de_u16) {
            continue;
        }
        for obj in matches
            .terms_at(verb.end_exclusive)
            .iter()
            .filter(|m| {
                !m.target.trim().is_empty()
                    && !matches.splits_project_term(m.start, m.end_exclusive)
                    && is_noun_compatible_pos(pos_of(m))
                    && !is_verb_or_action(m, m.target.as_ref())
            })
            .take(MAX_SLOT_CANDIDATES)
        {
            let particle_start = obj.end_exclusive;
            if text.u16s.get(particle_start) != Some(&de_u16) {
                continue;
            }
            let head_start = particle_start + 1;
            for head in matches
                .terms_at(head_start)
                .iter()
                .filter(|m| {
                    !m.target.trim().is_empty()
                        && (is_noun_compatible_pos(pos_of(m)) || is_person_head(m))
                        && !is_verb_or_action(m, m.target.as_ref())
                        && !matches!(
                            m.source.as_ref(),
                            "同时"
                                | "时候"
                                | "之际"
                                | "之中"
                                | "之内"
                                | "之间"
                                | "之一"
                                | "之上"
                                | "之下"
                                | "之外"
                        )
                })
                .take(MAX_SLOT_CANDIDATES)
            {
                let tr = join_by_word([
                    head.target.as_ref(),
                    verb.target.as_ref(),
                    obj.target.as_ref(),
                ]);
                let cand = StructuredMatch {
                    end_exclusive: head.end_exclusive,
                    translation: tr,
                    priority: TRUSTED_GRAMMAR_PRIORITY + 25,
                    is_person: false,
                };
                if best.as_ref().is_none_or(|cur| {
                    cand.end_exclusive > cur.end_exclusive
                        || (cand.end_exclusive == cur.end_exclusive && cand.priority > cur.priority)
                }) {
                    best = Some(cand);
                }
            }
        }
    }
    best
}

pub fn render_attributive_de(
    left: &TermMatch<'_>,
    right: &TermMatch<'_>,
    left_target: &str,
    right_target: &str,
    is_zhi: bool,
) -> Option<String> {
    let right_source = right.source.as_ref();
    let lower_right = right_target.to_lowercase();

    match right_source {
        "同时" => return Some(format!("đồng thời khi {left_target}")),
        "时候" => return Some(format!("khi {left_target}")),
        "之际" => return Some(format!("lúc {left_target}")),
        "之中" | "之内" => return Some(format!("trong {left_target}")),
        "之间" => return Some(format!("giữa {left_target}")),
        "之一" => return Some(format!("một trong {left_target}")),
        "之上" => return Some(format!("trên {left_target}")),
        "之下" => return Some(format!("dưới {left_target}")),
        "之外" => return Some(format!("ngoài {left_target}")),
        _ => {}
    }
    if lower_right == "đồng thời" {
        return Some(format!("đồng thời khi {left_target}"));
    }
    if lower_right == "thời điểm" || lower_right == "lúc" {
        return Some(format!("khi {left_target}"));
    }

    if is_verb_or_action(right, right_target) {
        if is_zhi {
            let chi = if matches!(pos_of(left), TermPos::Person | TermPos::Name) || is_person_head(left) {
                "Chi"
            } else {
                "chi"
            };
            return Some(format!("{left_target} {chi} {right_target}"));
        }
        return Some(join_by_word([left_target, right_target]));
    }
    if is_person_head(right) && is_action_attributive_modifier(left, left_target) {
        return Some(join_by_word([right_target, left_target]));
    }
    if is_possessive_owner(left) {
        let rp = pos_of(right);
        if is_noun_compatible_pos(rp)
            || is_noun_source(right_source)
            || !is_verb_or_action(right, right_target)
        {
            return Some(join_by_word([right_target, "của", left_target]));
        }
        return None;
    }
    if matches!(pos_of(right), TermPos::Person | TermPos::Name | TermPos::Noun)
        && is_action_attributive_modifier(left, left_target)
    {
        return Some(join_by_word([right_target, left_target]));
    }
    if ABSTRACT_CONCEPT_TARGETS
        .iter()
        .any(|c| lower_right.contains(c))
        && (pos_of(left) == TermPos::Adjective
            || is_descriptive_modifier(left)
            || is_action_attributive_modifier(left, left_target))
    {
        return Some(join_by_word([right_target, left_target]));
    }
    if (is_noun_compatible_pos(pos_of(right)) || is_noun_source(right_source))
        && (matches!(pos_of(left), TermPos::Verb | TermPos::Adverb | TermPos::Adjective)
            || is_descriptive_modifier(left)
            || is_action_attributive_modifier(left, left_target))
    {
        return Some(join_by_word([right_target, left_target]));
    }

    match pos_of(left) {
        TermPos::Location => {
            let lower_left = left_target.to_lowercase();
            if lower_left.starts_with("trong")
                || lower_left.starts_with("ở")
                || lower_left.starts_with("tại")
            {
                Some(join_by_word([right_target, left_target]))
            } else {
                Some(join_by_word([right_target, "ở", left_target]))
            }
        }
        TermPos::Adjective | TermPos::Verb | TermPos::Adverb => {
            Some(join_by_word([right_target, left_target]))
        }
        TermPos::Person | TermPos::Name => {
            if is_possessive_owner(left) {
                Some(join_by_word([right_target, "của", left_target]))
            } else {
                Some(join_by_word([right_target, left_target]))
            }
        }
        _ => {
            if is_age_modifier(left) {
                Some(join_by_word([right_target, "lúc", left_target]))
            } else if is_location_modifier(left) || is_location_source(left.source.as_ref()) {
                let lower_left = left_target.to_lowercase();
                if lower_left.starts_with("trong")
                    || lower_left.starts_with("ở")
                    || lower_left.starts_with("tại")
                {
                    Some(join_by_word([right_target, left_target]))
                } else {
                    Some(join_by_word([right_target, "ở", left_target]))
                }
            } else if is_descriptive_modifier(left)
                || is_action_attributive_modifier(left, left_target)
            {
                Some(join_by_word([right_target, left_target]))
            } else if is_possessive_owner(left) {
                Some(join_by_word([right_target, "của", left_target]))
            } else {
                Some(join_by_word([right_target, left_target]))
            }
        }
    }
}

fn match_plural_suffix<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<StructuredMatch> {
    let men_u16 = '们' as u16;
    let limit = (offset + 17).min(text.u16_len());
    if !text.u16s[offset + 1..limit].contains(&men_u16) {
        return None;
    }
    if matches
        .terms_at(offset)
        .iter()
        .any(|m| m.source.ends_with(PLURAL_SUFFIX))
    {
        return None;
    }
    let mut best: Option<StructuredMatch> = None;
    for base in matches
        .terms_at(offset)
        .iter()
        .filter(|m| {
            !m.target.trim().is_empty()
                && !m.source.ends_with(PLURAL_SUFFIX)
                && text.u16s.get(m.end_exclusive) == Some(&men_u16)
                && matches!(
                    pos_of(m),
                    TermPos::Noun | TermPos::Person | TermPos::Name
                )
        })
        .take(MAX_SLOT_CANDIDATES)
    {
        let norm = base.target.trim().to_lowercase();
        let tr = if ["các", "những", "bọn", "tụi"]
            .iter()
            .any(|p| norm.starts_with(&format!("{p} ")))
        {
            base.target.to_string()
        } else {
            join_by_word(["các", base.target.as_ref()])
        };
        let cand = StructuredMatch {
            end_exclusive: base.end_exclusive + 1,
            translation: tr,
            priority: 130,
            is_person: false,
        };
        let replace = match &best {
            None => true,
            Some(cur) => {
                cand.end_exclusive > cur.end_exclusive
                    || (cand.end_exclusive == cur.end_exclusive
                        && cand.translation.len() < cur.translation.len())
            }
        };
        if replace {
            best = Some(cand);
        }
    }
    best
}

fn match_modifier_head_phrase<'a>(
    offset: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<StructuredMatch> {
    let terms = matches.terms_at(offset);
    if !terms
        .iter()
        .any(|m| !m.target.trim().is_empty() && (render_person_modifier(m).is_some() || pos_of(m) == TermPos::Adjective))
    {
        return None;
    }
    let mut best: Option<StructuredMatch> = None;
    for modifier in terms
        .iter()
        .filter(|m| !m.target.trim().is_empty())
        .filter_map(|m| {
            render_person_modifier(m)
                .or_else(|| (pos_of(m) == TermPos::Adjective).then(|| m.target.to_string()))
                .map(|r| (m, r))
        })
        .take(MAX_SLOT_CANDIDATES)
    {
        for head in matches
            .terms_at(modifier.0.end_exclusive)
            .iter()
            .filter(|h| !h.target.trim().is_empty())
            .filter(|h| matches!(pos_of(h), TermPos::Person | TermPos::Noun | TermPos::Name))
            .take(MAX_SLOT_CANDIDATES)
        {
            let rendered = join_by_word([head.target.as_ref(), modifier.1.as_str()]);
            let is_person =
                render_person_modifier(modifier.0).is_some() || pos_of(head) == TermPos::Person;
            let cand = StructuredMatch {
                end_exclusive: head.end_exclusive,
                translation: rendered,
                priority: 118,
                is_person,
            };
            if best
                .as_ref()
                .is_none_or(|cur| cand.end_exclusive > cur.end_exclusive)
            {
                best = Some(cand);
            }
        }
    }
    best
}

fn match_possessive_ordinal_noun<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<StructuredMatch> {
    let de_u16 = '的' as u16;
    let limit = (offset + 17).min(text.u16_len());
    if !text.u16s[offset + 1..limit].contains(&de_u16) {
        return None;
    }
    let mut best: Option<StructuredMatch> = None;
    for owner in matches.terms_at(offset).iter().filter(|m| is_possessive_owner(m)) {
        if text.u16s.get(owner.end_exclusive) != Some(&de_u16) {
            continue;
        }
        let ord_off = owner.end_exclusive + 1;
        let ord_byte = text.byte_of_u16(ord_off);
        let Some(ord) = match_ordinal_noun(text, ord_off, ord_byte, &text.utf8[ord_byte..]) else {
            continue;
        };
        let cand = StructuredMatch {
            end_exclusive: ord.end_exclusive,
            translation: join_by_word([ord.translation.as_str(), "của", owner.target.as_ref()]),
            priority: ord.priority + 10,
            is_person: false,
        };
        if best
            .as_ref()
            .is_none_or(|cur| cand.end_exclusive > cur.end_exclusive)
        {
            best = Some(cand);
        }
    }
    best
}

fn collect_grammar_noun_phrase_parts<'a>(
    text: &Utf16Text<'_>,
    start: usize,
    end: Option<usize>,
    matches: &RuntimeMatchIndex<'a>,
    max_chars: usize,
) -> Vec<TermMatch<'a>> {
    let mut cursor = start;
    let mut consumed_chars = 0usize;
    let mut best_parts: Vec<TermMatch<'a>> = Vec::new();
    let mut parts: Vec<TermMatch<'a>> = Vec::new();
    let limit = end.unwrap_or_else(|| text.u16_len());

    while cursor < limit && consumed_chars < max_chars {
        if cursor > start {
            let tail = &text.utf8[text.byte_of_u16(cursor)..];
            if GRAMMAR_NOUN_PHRASE_STOPS.iter().any(|s| tail.starts_with(s)) {
                break;
            }
        }
        let (cp, _) = crate::types::code_point_at_u16(&text.u16s, cursor);
        if !is_cjk(cp) {
            break;
        }
        let Some(matched) = best_grammar_noun_part_at(cursor, limit, matches) else {
            break;
        };
        let pos = pos_of(&matched);
        if !parts.is_empty() && is_grammar_break_pos(pos) {
            break;
        }
        cursor = matched.end_exclusive;
        parts.push(matched);
        consumed_chars = text.slice_u16(start, cursor).chars().count();
        if parts
            .last()
            .is_some_and(|p| is_noun_compatible_pos(pos_of(p)))
        {
            best_parts = parts.clone();
        }
    }
    best_parts
}

fn best_grammar_noun_part_at<'a>(
    cursor: usize,
    limit: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<TermMatch<'a>> {
    let mut best: Option<(&TermMatch<'a>, i64)> = None;
    for m in matches.terms_at(cursor) {
        if m.target.trim().is_empty() || m.end_exclusive > limit {
            continue;
        }
        if matches.splits_project_term(cursor, m.end_exclusive) {
            continue;
        }
        let pos = pos_of(m);
        if is_grammar_break_pos(pos) && render_person_modifier(m).is_none() {
            continue;
        }
        let len = (m.end_exclusive - m.start) as i64;
        let pos_score = match pos {
            TermPos::Person => 900i64,
            TermPos::Name => 750,
            TermPos::Noun => 650,
            TermPos::Location => 500,
            TermPos::Adjective => 420,
            _ => 0,
        };
        let mod_score = if render_person_modifier(m).is_some() { 1_100i64 } else { 0 };
        let proj_score = if m.project_owned { 700i64 } else { 0 };
        let score = len * 80
            + m.dict_type.rank() as i64 * 40
            + m.target_score as i64 * 8
            + pos_score
            + mod_score
            + proj_score
            - m.source_priority.min(500) as i64;

        let replace = match best {
            None => true,
            Some((cur, cur_score)) => {
                score > cur_score || (score == cur_score && is_better_term_match(m, cur))
            }
        };
        if replace {
            best = Some((m, score));
        }
    }
    best.map(|(m, _)| m.clone())
}

fn render_grammar_noun_phrase(parts: &[TermMatch<'_>]) -> String {
    if parts.is_empty() {
        return String::new();
    }
    if parts.len() >= 2 && is_person_head(&parts[parts.len() - 1]) {
        let head = &parts[parts.len() - 1];
        let mut mods = Vec::with_capacity(parts.len() - 1);
        let mut ok = true;
        for p in &parts[..parts.len() - 1] {
            if let Some(rm) = render_person_modifier(p) {
                mods.push(rm);
            } else {
                ok = false;
                break;
            }
        }
        if ok && !mods.is_empty() {
            let mut out = String::new();
            append_word(&mut out, head.target.as_ref());
            for m in &mods {
                append_word(&mut out, m);
            }
            return out;
        }
    }
    join_by_word(parts.iter().map(|p| p.target.as_ref()))
}

pub fn grammar_phrase_candidate_at<'a>(
    text: &Utf16Text<'_>,
    start: usize,
    accepted_pos_mask: u16,
    matches: &mut RuntimeMatchIndex<'a>,
) -> Option<TermMatch<'a>> {
    if start >= text.u16_len() {
        return None;
    }
    let cached = if let Some(entry) = matches.grammar_phrase_cached(start) {
        entry.clone()
    } else {
        let computed = compute_grammar_phrase(text, start, matches);
        matches.store_grammar_phrase(start, computed.clone());
        computed
    };
    let candidate = cached?;
    let phrase_pos = candidate.runtime_pos.unwrap_or(TermPos::Unknown);
    if !accepts_compatible_pos(accepted_pos_mask, phrase_pos) {
        return None;
    }
    Some(candidate)
}

fn compute_grammar_phrase<'a>(
    text: &Utf16Text<'_>,
    start: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<TermMatch<'a>> {
    let parts = collect_grammar_noun_phrase_parts(text, start, None, matches, MAX_GRAMMAR_SLOT_CHARS);
    if parts.len() < 2 {
        return None;
    }
    let phrase_pos = parts.last().map(pos_of).unwrap_or(TermPos::Unknown);
    if phrase_pos == TermPos::Unknown
        || parts
            .iter()
            .any(|p| !p.project_owned && pos_of(p) == TermPos::Unknown)
    {
        return None;
    }
    let translation = render_grammar_noun_phrase(&parts);
    if translation.trim().is_empty() {
        return None;
    }
    let end = parts.last()?.end_exclusive;
    let project_owned = parts.iter().any(|p| p.project_owned);
    let source = decode_u16_slice(&text.u16s[start..end]);
    let target_score = quick_dictionary_target_score(&translation);
    Some(TermMatch {
        start,
        end_exclusive: end,
        source: std::borrow::Cow::Owned(source),
        target: std::borrow::Cow::Owned(translation),
        dict_type: QuickDictType::Term,
        source_priority: SYNTHETIC_GRAMMAR_SOURCE_PRIORITY,
        project_owned,
        runtime_pos: Some(phrase_pos),
        source_quality: TermSourceQuality::Synthetic,
        target_score,
        is_def_like: false,
    })
}

fn match_leading_head_phrase<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<StructuredMatch> {
    let byte_off = text.byte_of_u16(offset);
    let tail = &text.utf8[byte_off..];
    let prefix = ["为首的", "为首"]
        .iter()
        .copied()
        .find(|p| tail.starts_with(p))?;
    let phrase_start = offset + prefix.encode_utf16().count();
    let parts = collect_grammar_noun_phrase_parts(text, phrase_start, None, matches, 12);
    let phrase_end = parts.last()?.end_exclusive;
    if phrase_end <= phrase_start {
        return None;
    }
    let phrase = render_grammar_noun_phrase(&parts);
    if phrase.trim().is_empty() {
        return None;
    }
    Some(StructuredMatch {
        end_exclusive: phrase_end,
        translation: format!("{phrase} dẫn đầu"),
        priority: TRUSTED_GRAMMAR_PRIORITY,
        is_person: false,
    })
}

fn match_disposal_particle<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &RuntimeMatchIndex<'a>,
) -> Option<StructuredMatch> {
    if matches
        .terms_at(offset)
        .iter()
        .any(|m| m.end_exclusive - m.start > 1)
    {
        return None;
    }
    let next_offset = offset + 1;
    if next_offset >= text.u16_len() {
        return None;
    }
    let next_ch = char::from_u32(text.u16s[next_offset] as u32)?;
    if matches!(
        next_ch,
        '军' | '領'
            | '领'
            | '官'
            | '士'
            | '帥'
            | '帅'
            | '相'
            | '星'
            | '才'
            | '門'
            | '门'
            | '要'
            | '來'
            | '来'
            | '近'
            | '至'
            | '必'
            | '后'
            | '後'
    ) {
        return None;
    }
    let has_object = matches.terms_at(next_offset).iter().any(|tm| {
        let p = pos_of(tm);
        is_noun_compatible_pos(p)
            || p == TermPos::Pronoun
            || tm.dict_type == QuickDictType::Pronoun
            || matches!(
                tm.source.as_ref(),
                "自身" | "自己"
                    | "我"
                    | "我们"
                    | "你"
                    | "你们"
                    | "他"
                    | "他们"
                    | "她"
                    | "她们"
                    | "它"
                    | "它们"
                    | "其"
                    | "这"
                    | "这个"
                    | "这些"
                    | "那"
                    | "那个"
                    | "那些"
                    | "此"
            )
            || is_noun_source(tm.source.as_ref())
    }) || matches!(
        next_ch,
        '自' | '他'
            | '她'
            | '你'
            | '我'
            | '它'
            | '其'
            | '这'
            | '這'
            | '那'
            | '此'
            | '一'
            | '两'
            | '兩'
            | '三'
            | '四'
            | '五'
            | '六'
            | '七'
            | '八'
            | '九'
            | '十'
            | '全'
            | '整'
            | '所'
            | '诸'
            | '諸'
            | '众'
            | '眾'
            | '各'
            | '本'
    );
    if has_object {
        Some(StructuredMatch {
            end_exclusive: next_offset,
            translation: "đem".to_string(),
            priority: TRUSTED_GRAMMAR_PRIORITY + 5,
            is_person: false,
        })
    } else {
        None
    }
}

fn match_interrogative_pattern<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &mut RuntimeMatchIndex<'a>,
) -> Option<StructuredMatch> {
    let tail = &text.utf8[text.byte_of_u16(offset)..];
    const PATTERNS: &[(&str, usize, &str)] = &[
        ("有没有", 3, "có"),
        ("会不会", 3, "có"),
        ("是不是", 3, "có phải là"),
        ("能不能", 3, "có thể"),
        ("可不可以", 4, "có thể"),
    ];
    for &(pat, u16_len, prefix) in PATTERNS {
        if !tail.starts_with(pat) {
            continue;
        }
        let verb_start = offset + u16_len;
        let phrase = grammar_phrase_candidate_at(text, verb_start, 0, matches);
        let picked = phrase.or_else(|| {
            matches
                .terms_at(verb_start)
                .iter()
                .find(|m| !m.target.trim().is_empty())
                .cloned()
        });
        let Some(verb) = picked else {
            continue;
        };
        return Some(StructuredMatch {
            end_exclusive: verb.end_exclusive,
            translation: format!("{prefix} {} hay không", verb.target),
            priority: TRUSTED_GRAMMAR_PRIORITY + 30,
            is_person: false,
        });
    }
    None
}

// ---------- LuatNhan Slot Template Matching ----------

pub fn indexed_templates_at<'t>(set: &'t TemplateSet, cu: u16) -> &'t [SourceTemplate] {
    if let Some(v) = set.by_first_char.get(&cu) {
        return v.as_slice();
    }
    let lower = lowercase_u16(cu);
    if lower != cu {
        if let Some(v) = set.by_first_char.get(&lower) {
            return v.as_slice();
        }
    }
    &[]
}

pub fn leading_slot_templates_at<'a, 't>(
    text: &Utf16Text<'_>,
    offset: usize,
    matches: &mut RuntimeMatchIndex<'a>,
    project_idx: &'t LeadingSlotTemplateIndex,
    pack_idx: &'t LeadingSlotTemplateIndex,
) -> Vec<&'t SourceTemplate> {
    if (project_idx.is_empty() && pack_idx.is_empty())
        || offset >= text.u16_len()
        || is_punctuation_or_break_u16(text.u16s[offset])
    {
        return Vec::new();
    }
    let term_count = matches.terms_at(offset).len().min(MAX_SLOT_CANDIDATES);
    if term_count == 0 {
        return Vec::new();
    }
    let mut term_ends = Vec::with_capacity(term_count + 1);
    for m in &matches.terms_at(offset)[..term_count] {
        if !term_ends.contains(&m.end_exclusive) {
            term_ends.push(m.end_exclusive);
        }
    }
    if let Some(gp) = grammar_phrase_candidate_at(text, offset, 0, matches) {
        if !term_ends.contains(&gp.end_exclusive) {
            term_ends.push(gp.end_exclusive);
        }
    }

    let mut out = Vec::new();
    let collect_index = |idx: &'t LeadingSlotTemplateIndex, dst: &mut Vec<&'t SourceTemplate>| {
        for t in &idx.unindexed {
            dst.push(t);
        }
        for &end in &term_ends {
            let Some(&ch) = text.u16s.get(end) else {
                continue;
            };
            let tail = &text.utf8[text.byte_of_u16(end)..];
            if let Some(list) = idx.by_next_literal_char.get(&ch) {
                for t in list {
                    if t.next_literal_after_first_slot
                        .as_deref()
                        .is_none_or(|lit| tail.starts_with(lit))
                    {
                        dst.push(t);
                    }
                }
            }
            let lower = lowercase_u16(ch);
            if lower != ch {
                if let Some(list) = idx.by_next_literal_char.get(&lower) {
                    for t in list {
                        if t.next_literal_after_first_slot
                            .as_deref()
                            .is_none_or(|lit| tail.starts_with(lit))
                        {
                            dst.push(t);
                        }
                    }
                }
            }
        }
    };
    collect_index(project_idx, &mut out);
    collect_index(pack_idx, &mut out);
    out
}

pub fn best_template_match<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    indexed_project: &[SourceTemplate],
    indexed_pack: &[SourceTemplate],
    leading_templates: &[&SourceTemplate],
    matches: &mut RuntimeMatchIndex<'a>,
) -> Option<TemplateMatch> {
    if indexed_project.is_empty() && indexed_pack.is_empty() && leading_templates.is_empty() {
        return None;
    }
    let mut best: Option<TemplateMatch> = None;
    let consider = |tpl: &SourceTemplate, best: &mut Option<TemplateMatch>, matches: &mut RuntimeMatchIndex<'a>| {
        let Some(cand) = match_template(text, offset, tpl, matches) else {
            return;
        };
        let replace = match best {
            None => true,
            Some(cur) => {
                cand.priority > cur.priority
                    || (cand.priority == cur.priority && cand.end_exclusive > cur.end_exclusive)
            }
        };
        if replace {
            *best = Some(cand);
        }
    };

    for t in indexed_project {
        consider(t, &mut best, matches);
    }
    for t in indexed_pack {
        consider(t, &mut best, matches);
    }
    for &t in leading_templates {
        consider(t, &mut best, matches);
    }
    best
}

fn match_template<'a>(
    text: &Utf16Text<'_>,
    start: usize,
    template: &SourceTemplate,
    matches: &mut RuntimeMatchIndex<'a>,
) -> Option<TemplateMatch> {
    let mut best: Option<TemplateMatch> = None;
    let mut captures: [Option<TermMatch<'a>>; 3] = [None, None, None];
    collect_template(
        text,
        start,
        template,
        0,
        start,
        &mut captures,
        matches,
        &mut best,
    );
    best
}

fn collect_template<'a>(
    text: &Utf16Text<'_>,
    start: usize,
    template: &SourceTemplate,
    part_index: usize,
    cursor: usize,
    captures: &mut [Option<TermMatch<'a>>; 3],
    matches: &mut RuntimeMatchIndex<'a>,
    best: &mut Option<TemplateMatch>,
) {
    if part_index >= template.parts.len() {
        if cursor <= start {
            return;
        }
        let replacement = render_template_replacement(template, captures);
        let cand = TemplateMatch {
            end_exclusive: cursor,
            translation: replacement,
            priority: template.priority,
            contiguous_score: template.contiguous_score,
        };
        let replace = match best {
            None => true,
            Some(cur) => {
                cand.priority > cur.priority
                    || (cand.priority == cur.priority && cand.end_exclusive > cur.end_exclusive)
            }
        };
        if replace {
            *best = Some(cand);
        }
        return;
    }

    match &template.parts[part_index] {
        TemplatePart::Literal(lit) => {
            let lit_u16_len = lit.encode_utf16().count();
            if cursor + lit_u16_len > text.u16_len() {
                return;
            }
            if !lit.is_empty() && !text.utf8[text.byte_of_u16(cursor)..].starts_with(lit.as_str()) {
                return;
            }
            collect_template(
                text,
                start,
                template,
                part_index + 1,
                cursor + lit_u16_len,
                captures,
                matches,
                best,
            );
        }
        TemplatePart::Slot {
            index,
            accepted_pos_mask,
        } => {
            let slots = slot_matches_at(text, cursor, *accepted_pos_mask, matches);
            for slot_match in slots.into_iter().take(MAX_SLOT_CANDIDATES) {
                let next_cursor = slot_match.end_exclusive;
                let prev = captures[*index].take();
                captures[*index] = Some(slot_match);
                collect_template(
                    text,
                    start,
                    template,
                    part_index + 1,
                    next_cursor,
                    captures,
                    matches,
                    best,
                );
                captures[*index] = prev;
            }
        }
    }
}

fn slot_matches_at<'a>(
    text: &Utf16Text<'_>,
    cursor: usize,
    accepted_pos_mask: u16,
    matches: &mut RuntimeMatchIndex<'a>,
) -> Vec<TermMatch<'a>> {
    if cursor >= text.u16_len() {
        return Vec::new();
    }
    if let Some(cached) = matches.slot_cached(cursor, accepted_pos_mask) {
        return cached.clone();
    }

    let mut dedup: HashMap<(String, usize), TermMatch<'a>> = HashMap::new();
    let mut try_add = |m: TermMatch<'a>| {
        if m.target.trim().is_empty()
            || m.source
                .chars()
                .any(|c| c.is_whitespace() || is_punctuation_or_break_u16(c as u16))
        {
            return;
        }
        if !accepts_compatible_pos(accepted_pos_mask, pos_of(&m)) {
            return;
        }
        let key = (m.source.trim().to_lowercase(), m.end_exclusive);
        match dedup.get(&key) {
            Some(cur) if !is_better_term_match(&m, cur) => {}
            _ => {
                dedup.insert(key, m);
            }
        }
    };

    for m in matches.terms_at(cursor) {
        try_add(m.clone());
    }
    if let Some(gp) = grammar_phrase_candidate_at(text, cursor, accepted_pos_mask, matches) {
        try_add(gp);
    }

    let mut result: Vec<TermMatch<'a>> = dedup.into_values().collect();
    result.sort_by(|a, b| {
        if is_better_term_match(a, b) {
            std::cmp::Ordering::Less
        } else if is_better_term_match(b, a) {
            std::cmp::Ordering::Greater
        } else {
            std::cmp::Ordering::Equal
        }
    });
    matches.store_slot_cache(cursor, accepted_pos_mask, result.clone());
    result
}

fn render_template_replacement(
    template: &SourceTemplate,
    captures: &[Option<TermMatch<'_>>; 3],
) -> String {
    if template.source_pattern == ATTRIBUTIVE_DE_PATTERN
        || template.source_pattern == ATTRIBUTIVE_ZHI_PATTERN
    {
        if let (Some(left), Some(right)) = (&captures[0], &captures[1]) {
            if !left.target.trim().is_empty() && !right.target.trim().is_empty() {
                let is_zhi = template.source_pattern == ATTRIBUTIVE_ZHI_PATTERN;
                if let Some(rendered) =
                    render_attributive_de(left, right, left.target.as_ref(), right.target.as_ref(), is_zhi)
                {
                    return rendered;
                }
            }
        }
    }
    let mut out = template.replacement.clone();
    for (idx, cap) in captures.iter().enumerate() {
        if let Some(c) = cap {
            let ph = format!("{{{idx}}}");
            out = out.replace(&ph, c.target.as_ref());
        }
    }
    out
}
