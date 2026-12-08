//! Normalization (`normalizeRawChineseSource`), NFC, middle-dot mojibake repair,
//! T2S delegation, and `ChineseChapterHeadingParser` parity.

use regex::Regex;
use std::borrow::Cow;
use std::sync::OnceLock;
use unicode_normalization::{is_nfc, UnicodeNormalization};

use crate::t2s;
use crate::types::is_han_char;

const HEADING_PATTERN_STR: &str = r"^(?:第?[\s\u3000]*([零〇一二两兩三四五六七八九十百千壹貳貮贰參叄参叁肆伍陸陆柒捌玖拾佰仟萬万億亿廿念卅卌圩圓圆進进枯樺桦皕]+|\d+)[\s\u3000]*([章卷集节節幕回折部篇])?|([章卷集节節幕回折部篇])[\s\u3000]*第?[\s\u3000]*([零〇一二两兩三四五六七八九十百千壹貳貮贰參叄参叁肆伍陸陆柒捌玖拾佰仟萬万億亿廿念卅卌圩圓圆進进枯樺桦皕]+|\d+))([,.:，。：．、\s\u3000]*)(.*)$";

static CHAPTER_HEADING_RE: OnceLock<Regex> = OnceLock::new();

fn chapter_heading_re() -> &'static Regex {
    CHAPTER_HEADING_RE.get_or_init(|| Regex::new(HEADING_PATTERN_STR).expect("valid heading regex"))
}

/// Repairs `?` / `\uFFFD` mojibake middle-dot between two CJK Han characters to `·`,
/// normalizes to NFC, and converts Traditional Chinese to Simplified Chinese (`t2s`).
pub fn normalize_raw_chinese_source(text: &str) -> String {
    if text.is_empty() {
        return String::new();
    }
    let repaired = repair_han_middle_dot_mojibake(text);
    let nfc: Cow<'_, str> = if is_nfc(repaired.as_ref()) {
        repaired
    } else {
        Cow::Owned(repaired.nfc().collect())
    };
    t2s::to_simplified(nfc.as_ref()).into_owned()
}

fn repair_han_middle_dot_mojibake(text: &str) -> Cow<'_, str> {
    if !text.contains('?') && !text.contains('\u{FFFD}') {
        return Cow::Borrowed(text);
    }
    let chars: Vec<char> = text.chars().collect();
    let mut changed = false;
    let mut out = String::with_capacity(text.len());
    for i in 0..chars.len() {
        let ch = chars[i];
        if (ch == '?' || ch == '\u{FFFD}')
            && i > 0
            && i + 1 < chars.len()
            && is_han_char(chars[i - 1])
            && is_han_char(chars[i + 1])
        {
            out.push('·');
            changed = true;
        } else {
            out.push(ch);
        }
    }
    if changed {
        Cow::Owned(out)
    } else {
        Cow::Borrowed(text)
    }
}

#[inline]
fn chinese_digit_value(ch: char) -> Option<i64> {
    match ch {
        '零' | '〇' | '圓' | '圆' => Some(0),
        '一' | '壹' => Some(1),
        '二' | '两' | '兩' | '贰' | '貳' | '貮' => Some(2),
        '三' | '叁' | '叄' | '参' | '參' => Some(3),
        '四' | '肆' => Some(4),
        '五' | '伍' => Some(5),
        '六' | '陆' | '陸' => Some(6),
        '七' | '柒' => Some(7),
        '八' | '捌' => Some(8),
        '九' | '玖' => Some(9),
        _ => None,
    }
}

#[inline]
fn chinese_special_value(ch: char) -> Option<i64> {
    match ch {
        '廿' | '念' => Some(20),
        '卅' => Some(30),
        '卌' => Some(40),
        '皕' => Some(200),
        _ => None,
    }
}

#[inline]
fn chinese_unit_value(ch: char) -> Option<i64> {
    match ch {
        '十' | '拾' => Some(10),
        '百' | '佰' => Some(100),
        '千' | '仟' => Some(1000),
        '万' | '萬' => Some(10_000),
        '亿' | '億' => Some(100_000_000),
        _ => None,
    }
}

pub fn parse_chinese_numeral(num_str: &str) -> Option<i64> {
    let s = num_str.trim();
    if s.is_empty() {
        return None;
    }
    if let Ok(v) = s.parse::<i64>() {
        return Some(v);
    }

    let has_multipliers = s
        .chars()
        .any(|c| chinese_unit_value(c).is_some() || chinese_special_value(c).is_some());
    if !has_multipliers && s.chars().all(|c| chinese_digit_value(c).is_some()) {
        let mut value = 0i64;
        for ch in s.chars() {
            value = value.saturating_mul(10).saturating_add(chinese_digit_value(ch)?);
        }
        return Some(value);
    }

    let mut total = 0i64;
    let mut section = 0i64;
    let mut current = 0i64;

    for ch in s.chars() {
        if let Some(d) = chinese_digit_value(ch) {
            current = d;
        } else if let Some(sp) = chinese_special_value(ch) {
            section += sp;
            current = 0;
        } else if let Some(unit) = chinese_unit_value(ch) {
            if unit == 100_000_000 || unit == 10_000 {
                let lhs = if current == 0 && section == 0 { 1 } else { current };
                section = (section + lhs) * unit;
                total += section;
                section = 0;
                current = 0;
            } else {
                if current == 0 {
                    current = 1;
                }
                section += current * unit;
                current = 0;
            }
        }
    }

    let result = total + section + current;
    if result > 0 || s.contains('零') || s.contains('〇') {
        Some(result)
    } else {
        None
    }
}

pub fn is_chapter_heading(heading: &str) -> bool {
    let trimmed = heading.trim();
    if trimmed.is_empty() || trimmed.encode_utf16().count() > 100 || trimmed.contains('\n') {
        return false;
    }
    let Some(caps) = chapter_heading_re().captures(trimmed) else {
        return false;
    };
    let has_di = trimmed.starts_with('第');
    let has_unit = caps.get(2).is_some_and(|m| !m.as_str().is_empty())
        || caps.get(3).is_some_and(|m| !m.as_str().is_empty());
    has_di || has_unit
}

pub fn parse_and_format_chapter_heading<F>(heading: &str, translate_body: F) -> Option<String>
where
    F: FnOnce(&str) -> String,
{
    let trimmed = heading.trim();
    if !is_chapter_heading(trimmed) {
        return None;
    }
    let caps = chapter_heading_re().captures(trimmed)?;
    let raw_num = caps
        .get(1)
        .filter(|m| !m.as_str().is_empty())
        .or_else(|| caps.get(4))?
        .as_str();
    if raw_num.is_empty() {
        return None;
    }

    let unit = caps
        .get(2)
        .filter(|m| !m.as_str().is_empty())
        .or_else(|| caps.get(3).filter(|m| !m.as_str().is_empty()))
        .map(|m| m.as_str())
        .unwrap_or("章");
    let body = caps.get(6).map(|m| m.as_str().trim()).unwrap_or("");

    let arabic = parse_chinese_numeral(raw_num);
    let unit_vi = match unit {
        "卷" => "Quyển",
        "集" => "Tập",
        "节" | "節" => "Tiết",
        "幕" => "Màn",
        "回" => "Hồi",
        "部" => "Bộ",
        "篇" => "Thiên",
        "折" => "Chiết",
        _ => "Chương",
    };
    let num_str = arabic
        .map(|n| n.to_string())
        .unwrap_or_else(|| raw_num.to_string());
    if !body.trim().is_empty() {
        let translated_body = translate_body(body);
        Some(format!("{unit_vi} {num_str}: {translated_body}"))
    } else {
        Some(format!("{unit_vi} {num_str}"))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn repairs_middle_dot_mojibake_and_parses_headings() {
        assert_eq!(
            normalize_raw_chinese_source("诺亚?帕特與萬剑歸宗"),
            "诺亚·帕特与万剑归宗"
        );
        assert_eq!(
            parse_and_format_chapter_heading("第一百二十四章 天骄陨落", |_| "Thiên kiêu vẫn lạc".to_string())
                .as_deref(),
            Some("Chương 124: Thiên kiêu vẫn lạc")
        );
        assert_eq!(
            parse_and_format_chapter_heading("卷二 风起云涌", |_| "Gió nổi mây phun".to_string())
                .as_deref(),
            Some("Quyển 2: Gió nổi mây phun")
        );
        assert_eq!(parse_chinese_numeral("第廿五章".trim_start_matches('第').trim_end_matches('章')), Some(25));
    }
}
