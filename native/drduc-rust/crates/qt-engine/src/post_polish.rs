//! Linear-time DFA Vietnamese translation post-processor (`QuickTranslationGrammarPolish`
//! and `QuickTranslationTextPostProcessor`) plus remaining-CJK phonetic cleanup.

use regex::{Regex, RegexSet};
use std::borrow::Cow;
use std::sync::OnceLock;

use crate::overlay_trie::{ProjectOverlay, QtPack};
use crate::types::{
    append_word, has_any_cjk_str, is_cjk, is_sentence_terminator,
};

const PROTECTED_TOKEN_START: char = '\u{E600}';
const PROTECTED_TOKEN_END: char = '\u{E601}';

struct PolishRule {
    pattern: Regex,
    replacement: &'static str,
    use_cap1: bool,
    only_cap1: bool,
}

struct PolishEngine {
    prefilter: RegexSet,
    rules: Vec<PolishRule>,
}

static POLISH_ENGINE: OnceLock<PolishEngine> = OnceLock::new();

fn polish_engine() -> &'static PolishEngine {
    POLISH_ENGINE.get_or_init(|| {
        let defs: &[(&str, &str, bool, bool)] = &[
            (r"(?iu)ngồi dậy của phí sức", "phí sức ngồi dậy", false, false),
            (r"(?iu)đã cừu nhân của say rượu", "cừu nhân đã say rượu", false, false),
            (r"(?iu)vì ngươi mở", "mở ra cho ngươi", false, false),
            (r"(?iu)vì bạn mở", "mở ra cho ngươi", false, false),
            (r"(?iu)vận chuyển ống giảm thanh giới", "gắn ống giảm thanh", false, false),
            (r"(?iu)vận chuyển cách âm dụng cụ", "gắn thiết bị giảm thanh", false, false),
            (r"(?iu)thương cầm bảo vệ\s*ngực\s*an", "ngực bảo an cầm súng", false, false),
            (r"(?iu)thương cầm bảo vệ an", "bảo an cầm súng", false, false),
            (r"(?iu)bị thương đánh", "bị trúng đạn", false, false),
            (r"(?iu)chiếc thương", "khẩu súng", false, false),
            (r"(?iu)đó kinh nghiệm của bất hạnh", "kinh nghiệm bất hạnh đó", false, false),
            (r"(?iu)tuổi của bây giờ", "tuổi bây giờ", false, false),
            (r"(?iu)bắt đầu của sống về đêm", "bắt đầu cuộc sống về đêm", false, false),
            (r"(?iu)người trung niên của men say", "người trung niên say rượu", false, false),
            (r"(?iu)bảo đảm an ninh công cộng", "nhân viên bảo an", false, false),
            (r"(?iu)thân phận của (?:ngươi|bạn) (liệp sát giả|kẻ săn đuổi)", "thân phận $1 của ngươi", true, false),
            (r"(?iu)thân phận (?:ngươi|bạn) (liệp sát giả|kẻ săn đuổi)", "thân phận $1 của ngươi", true, false),
            (r"(?iu)(đao|trường đao|thương|súng|đoản đao|vũ khí|vật|đồ vật) của trong tay", "$1 trong tay", true, false),
            (r"(?iu)của trong tay", "trong tay", false, false),
            (r"(?iu)trong mắt của", "trong mắt", false, false),
            (r"(?iu)(cấp bậc|thời gian|Ouka|Hank|Mia|thủ đô|tình huống|trạng thái) của bây giờ", "$1 hiện tại", true, false),
            (r"(?iu)của bây giờ", "hiện tại", false, false),
            (r"(?iu)niệm của chỉ", "kỷ vật duy nhất", false, false),
            (r"(?iu)dũng tâm của dám", "trái tim dũng cảm", false, false),
            (r"(?iu)đã đồ đạc của tới tay", "đồ vật đã tới tay", false, false),
            (r"(?iu)thứ (?:1|nhất) (?:giờ giữa|thì gian)", "ngay lập tức", false, false),
            (r"(?iu)này 1 giờ", "điểm này", false, false),
            (r"(?iu)Rót:", "Ghi chú:", false, false),
            (r"(?iu)Chỉ ra:", "Nhắc nhở:", false, false),
            (r"(?iu)pháp lực giá trị", "điểm pháp lực", false, false),
            (r"(?iu)ở ở", "ở", false, false),
            (r"(?iu)nguy nguy hiểm", "nguy hiểm", false, false),
            (r"(?iu)lý do mà N P làm như vậy", "sở dĩ làm như vậy", false, false),
            (r"(?iu)nhỏ bé như hạt bụi", "hơi lớn", false, false),
            (r"(?iu)của\s+(muốn|say rượu|phát hành|sống sót|bất hạnh|bất công|ngột ngạt|đáng ngờ|sụp đổ|phí sức|nổi bật|táo bạo|yêu thích|hi vọng|kỳ vọng)", "", false, true),
        ];

        let raw_patterns: Vec<&str> = defs.iter().map(|d| d.0).collect();
        let prefilter = RegexSet::new(&raw_patterns).expect("valid polish RegexSet");
        let rules = defs
            .iter()
            .map(|&(pat, rep, use_cap1, only_cap1)| PolishRule {
                pattern: Regex::new(pat).expect("valid polish rule regex"),
                replacement: rep,
                use_cap1,
                only_cap1,
            })
            .collect();

        PolishEngine { prefilter, rules }
    })
}

#[inline]
fn is_unicode_word_char(ch: char) -> bool {
    ch.is_alphabetic() || ch.is_numeric()
}

fn replace_rule_with_word_boundaries(text: &str, rule: &PolishRule) -> String {
    let mut out = String::with_capacity(text.len());
    let mut last_end = 0usize;
    for caps in rule.pattern.captures_iter(text) {
        let m0 = caps.get(0).unwrap();
        let start = m0.start();
        let end = m0.end();

        let prev_ok = text[..start]
            .chars()
            .next_back()
            .is_none_or(|c| !is_unicode_word_char(c));
        let next_ok = text[end..]
            .chars()
            .next()
            .is_none_or(|c| !is_unicode_word_char(c));

        if !prev_ok || !next_ok {
            continue;
        }

        out.push_str(&text[last_end..start]);
        if rule.only_cap1 {
            if let Some(c1) = caps.get(1) {
                out.push_str(c1.as_str());
            }
        } else if rule.use_cap1 {
            let cap1 = caps.get(1).map(|m| m.as_str()).unwrap_or("");
            out.push_str(&rule.replacement.replace("$1", cap1));
        } else {
            out.push_str(rule.replacement);
        }
        last_end = end;
    }
    if last_end == 0 {
        return text.to_string();
    }
    out.push_str(&text[last_end..]);
    out
}

pub fn polish_grammar(text: &str) -> Cow<'_, str> {
    if text.trim().is_empty() {
        return Cow::Borrowed(text);
    }
    let engine = polish_engine();
    let matches = engine.prefilter.matches(text);
    if !matches.matched_any() {
        return Cow::Borrowed(text);
    }
    let mut output = text.to_string();
    for rule_idx in matches.iter() {
        let rule = &engine.rules[rule_idx];
        output = replace_rule_with_word_boundaries(&output, rule);
    }
    Cow::Owned(output)
}

pub fn replace_remaining_cjk_with_phonetics<'a>(
    text: &'a str,
    pack: &QtPack,
    overlay: &ProjectOverlay,
) -> Cow<'a, str> {
    if !has_any_cjk_str(text) {
        return Cow::Borrowed(text);
    }
    let mut out = String::with_capacity(text.len() * 2);
    for ch in text.chars() {
        let cp = ch as u32;
        if is_cjk(cp) {
            let reading = overlay
                .custom_phonetics
                .get(&cp)
                .map(|s| s.as_str())
                .or_else(|| pack.phonetic_for_cp(cp));
            if let Some(r) = reading {
                append_word(&mut out, r);
                continue;
            }
        }
        out.push(ch);
    }
    Cow::Owned(out)
}

pub fn clean_rogue_boolean_literals(text: &str) -> Cow<'_, str> {
    if text.is_empty()
        || (!text.to_ascii_lowercase().contains("true")
            && !text.to_ascii_lowercase().contains("false"))
    {
        return Cow::Borrowed(text);
    }
    static BOOL_RE: OnceLock<Regex> = OnceLock::new();
    let bool_re = BOOL_RE.get_or_init(|| Regex::new(r"(?i)(?:true|false)").unwrap());
    let mut buf = String::with_capacity(text.len());
    let mut last_end = 0usize;
    for m in bool_re.find_iter(text) {
        let prev_ok = text[..m.start()]
            .chars()
            .next_back()
            .is_none_or(|c| c.is_whitespace());
        let next_ok = text[m.end()..]
            .chars()
            .next()
            .is_none_or(|c| c.is_whitespace() || matches!(c, '.' | ',' | '!' | '?' | ';' | ':' | '"' | '\'' | '”' | '’'));
        if prev_ok && next_ok {
            buf.push_str(&text[last_end..m.start()]);
            last_end = m.end();
        }
    }
    if last_end == 0 {
        return Cow::Borrowed(text);
    }
    buf.push_str(&text[last_end..]);
    let mut collapsed = String::with_capacity(buf.len());
    let mut prev_space = false;
    for ch in buf.chars() {
        if ch == ' ' {
            if !prev_space {
                collapsed.push(' ');
            }
            prev_space = true;
        } else {
            collapsed.push(ch);
            prev_space = false;
        }
    }
    Cow::Owned(collapsed.trim().to_string())
}

fn collapse_decimal_point_spacing(value: &str) -> String {
    let chars: Vec<char> = value.chars().collect();
    let mut out = String::with_capacity(value.len());
    let mut idx = 0usize;
    while idx < chars.len() {
        if chars[idx] == '.' && idx > 0 && chars[idx - 1].is_ascii_digit() {
            let mut next = idx + 1;
            while next < chars.len() && (chars[next] == ' ' || chars[next] == '\t') {
                next += 1;
            }
            if next > idx + 1
                && next < chars.len()
                && chars[next].is_ascii_digit()
                && can_collapse_decimal_point(&out)
            {
                out.push('.');
                idx = next;
                continue;
            }
        }
        out.push(chars[idx]);
        idx += 1;
    }
    out
}

fn can_collapse_decimal_point(output: &str) -> bool {
    for ch in output.chars().rev() {
        if ch.is_ascii_digit() {
            continue;
        }
        return ch != '.';
    }
    true
}

pub fn dedupe_repeated_headings(value: &str) -> Cow<'_, str> {
    const HEADING_KEYWORDS: &[&str] = &[
        "Chương", "chương", "Quyển", "quyển", "Tiết", "tiết", "Phần", "phần",
        "Thiên", "thiên", "Tập", "tập", "Hồi", "hồi", "Màn", "màn", "Mùa", "mùa",
        "Chính văn", "chính văn", "Ngoại truyện", "ngoại truyện",
    ];
    if !HEADING_KEYWORDS.iter().any(|kw| value.contains(kw)) {
        return Cow::Borrowed(value);
    }

    static REPEATED_LABEL_1: OnceLock<Regex> = OnceLock::new();
    static REPEATED_SPECIAL: OnceLock<Regex> = OnceLock::new();

    // Rust `regex` lacks backreferences (\2), so we iterate explicit labels safely.
    let re1 = REPEATED_LABEL_1.get_or_init(|| {
        Regex::new(
            r"(?i)(^|\s)(Chương|Quyển|Tiết|Phần|Thiên|Tập|Hồi|Màn|Mùa)\s+(Chương|Quyển|Tiết|Phần|Thiên|Tập|Hồi|Màn|Mùa)\s+([0-9]+)",
        )
        .unwrap()
    });
    let re_special = REPEATED_SPECIAL.get_or_init(|| {
        Regex::new(
            r"(?i)(^|\s)(Chương mở đầu|Chương cuối|Chính văn|Ngoại truyện|Quyển thượng|Quyển trung|Quyển hạ)\s+(Chương mở đầu|Chương cuối|Chính văn|Ngoại truyện|Quyển thượng|Quyển trung|Quyển hạ)",
        )
        .unwrap()
    });

    let mut output = re1
        .replace_all(value, |caps: &regex::Captures| {
            let full_end = caps.get(0).unwrap().end();
            let follower_ok = value[full_end..]
                .chars()
                .next()
                .is_none_or(|c| c.is_whitespace() || matches!(c, '.' | ',' | ':' | ';' | '!' | '?'));
            if follower_ok && caps[2].eq_ignore_ascii_case(&caps[3]) {
                format!("{}{} {}", &caps[1], &caps[2], &caps[4])
            } else {
                caps[0].to_string()
            }
        })
        .into_owned();

    // Pattern 2: "(Chương) (5) Chương 5" -> "Chương 5"
    static REPEATED_LABEL_2: OnceLock<Regex> = OnceLock::new();
    let re2 = REPEATED_LABEL_2.get_or_init(|| {
        Regex::new(
            r"(?i)(^|\s)(Chương|Quyển|Tiết|Phần|Thiên|Tập|Hồi|Màn|Mùa)\s+([0-9]+)\s+(Chương|Quyển|Tiết|Phần|Thiên|Tập|Hồi|Màn|Mùa)\s+([0-9]+)",
        )
        .unwrap()
    });
    let snap2 = output.clone();
    output = re2
        .replace_all(&snap2, |caps: &regex::Captures| {
            let full_end = caps.get(0).unwrap().end();
            let follower_ok = snap2[full_end..]
                .chars()
                .next()
                .is_none_or(|c| c.is_whitespace() || matches!(c, '.' | ',' | ':' | ';' | '!' | '?'));
            if follower_ok && caps[2].eq_ignore_ascii_case(&caps[4]) && caps[3] == caps[5] {
                format!("{}{} {}", &caps[1], &caps[2], &caps[3])
            } else {
                caps[0].to_string()
            }
        })
        .into_owned();

    let snap3 = output.clone();
    output = re_special
        .replace_all(&snap3, |caps: &regex::Captures| {
            let full_end = caps.get(0).unwrap().end();
            let follower_ok = snap3[full_end..]
                .chars()
                .next()
                .is_none_or(|c| c.is_whitespace() || matches!(c, '.' | ',' | ':' | ';' | '!' | '?'));
            if follower_ok && caps[2].to_lowercase() == caps[3].to_lowercase() {
                format!("{}{}", &caps[1], &caps[2])
            } else {
                caps[0].to_string()
            }
        })
        .into_owned();

    Cow::Owned(output)
}

pub fn normalize_numeric_spacing(value: &str) -> String {
    let deduped = dedupe_repeated_headings(value);
    let comma_fixed = remove_space_around_comma_between_digits(deduped.as_ref());
    let decimal_fixed = collapse_decimal_point_spacing(&comma_fixed);
    let space_digit_fixed = remove_space_between_digits(&decimal_fixed);
    clean_rogue_boolean_literals(&space_digit_fixed).into_owned()
}

fn remove_space_around_comma_between_digits(s: &str) -> String {
    if !s.contains(',') {
        return s.to_string();
    }
    let chars: Vec<char> = s.chars().collect();
    let mut out = String::with_capacity(s.len());
    let mut i = 0;
    while i < chars.len() {
        if (chars[i] == ' ' || chars[i] == '\t') && i > 0 && chars[i - 1].is_ascii_digit() {
            let mut j = i;
            while j < chars.len() && (chars[j] == ' ' || chars[j] == '\t') {
                j += 1;
            }
            if j < chars.len() && chars[j] == ',' {
                let mut k = j + 1;
                while k < chars.len() && (chars[k] == ' ' || chars[k] == '\t') {
                    k += 1;
                }
                if k < chars.len() && chars[k].is_ascii_digit() {
                    out.push(',');
                    i = k;
                    continue;
                }
            }
        }
        if chars[i] == ',' && i > 0 && chars[i - 1].is_ascii_digit() {
            let mut k = i + 1;
            while k < chars.len() && (chars[k] == ' ' || chars[k] == '\t') {
                k += 1;
            }
            if k > i + 1 && k < chars.len() && chars[k].is_ascii_digit() {
                out.push(',');
                i = k;
                continue;
            }
        }
        out.push(chars[i]);
        i += 1;
    }
    out
}

fn remove_space_between_digits(s: &str) -> String {
    let chars: Vec<char> = s.chars().collect();
    let mut out = String::with_capacity(s.len());
    let mut i = 0;
    while i < chars.len() {
        if (chars[i] == ' ' || chars[i] == '\t') && i > 0 && chars[i - 1].is_ascii_digit() {
            let mut j = i;
            while j < chars.len() && (chars[j] == ' ' || chars[j] == '\t') {
                j += 1;
            }
            if j < chars.len() && chars[j].is_ascii_digit() {
                i = j;
                continue;
            }
        }
        out.push(chars[i]);
        i += 1;
    }
    out
}

pub fn capitalize_sentence_starts(value: &str) -> String {
    if value.is_empty() {
        return String::new();
    }
    let mut out = String::with_capacity(value.len());
    let mut capitalize_next = true;
    let mut iter = value.char_indices().peekable();

    while let Some((byte_idx, ch)) = iter.next() {
        if ch == PROTECTED_TOKEN_START {
            if let Some(rel_end) = value[byte_idx + ch.len_utf8()..].find(PROTECTED_TOKEN_END) {
                let end_byte = byte_idx + ch.len_utf8() + rel_end + PROTECTED_TOKEN_END.len_utf8();
                out.push_str(&value[byte_idx..end_byte]);
                while let Some(&(next_b, _)) = iter.peek() {
                    if next_b < end_byte {
                        iter.next();
                    } else {
                        break;
                    }
                }
                continue;
            }
        }

        if capitalize_next && ch.is_alphabetic() {
            for upper in ch.to_uppercase() {
                out.push(upper);
            }
            capitalize_next = false;
        } else {
            out.push(ch);
            if ch.is_alphanumeric() {
                capitalize_next = false;
            }
        }
        if is_sentence_terminator(ch) {
            capitalize_next = true;
        }
    }
    out
}

pub fn post_process_full_text(
    text: &str,
    pack: &QtPack,
    overlay: &ProjectOverlay,
) -> String {
    let phonetics_applied = replace_remaining_cjk_with_phonetics(text, pack, overlay);
    let grammar_polished = polish_grammar(phonetics_applied.as_ref());
    normalize_numeric_spacing(grammar_polished.as_ref())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn polishes_cua_and_cleans_booleans_and_headings() {
        assert_eq!(polish_grammar("ngồi dậy của phí sức").as_ref(), "phí sức ngồi dậy");
        assert_eq!(polish_grammar("của đáng ngờ").as_ref(), "đáng ngờ");
        assert_eq!(clean_rogue_boolean_literals("xin true chào false.").as_ref(), "xin chào .");
        assert_eq!(
            normalize_numeric_spacing("Chương Chương 12: Tỷ lệ 3 . 14 và 1 , 000"),
            "Chương 12: Tỷ lệ 3.14 và 1,000"
        );
    }
}
