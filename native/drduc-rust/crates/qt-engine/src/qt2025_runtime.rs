//! Native Rust port of `Qt2025Runtime` (`HoNguoi`, `HauTu`, `LuatNhan` name/number rules).

use regex::Regex;
use std::collections::{HashMap, HashSet};
use std::sync::OnceLock;

use crate::types::Utf16Text;

const MAX_SCAN_CHARS: usize = 20;
const MAX_SURNAME_SUFFIX_CHARS: usize = 6;
const NAME_RULE_PRIORITY: i32 = 185;
const SURNAME_SUFFIX_PRIORITY: i32 = 175;
const NUMBER_RULE_PRIORITY: i32 = 165;

const NUMBER_CAPTURE: &str = r"((?:(?:\d+(?:[.,]\d+)?|[零一二三四五六七八九十百千万亿两〇点]+)\s*)+)";
const NAME_CAPTURE: &str = r"([^,，.。!?！？?\s]{1,10}?)";
const TRAILING_NAME_CAPTURE: &str = r"([^,，.。!?！？?\s]{1,10})";

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Qt2025MatchKind {
    NameRule,
    SurnameSuffix,
    NumberRule,
}

#[derive(Debug, Clone)]
pub struct Qt2025Match {
    pub end_exclusive: usize,
    pub translation: String,
    pub priority: i32,
    pub kind: Qt2025MatchKind,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
enum Slot {
    Name,
    Number,
}

#[derive(Debug, Clone)]
struct LeadFilter {
    chars: HashSet<char>,
    allows_number: bool,
    allows_name: bool,
}

struct Rule {
    source: String,
    replacement: String,
    pattern: Regex,
    slots: Vec<Slot>,
    normalized_length: usize,
    filter: LeadFilter,
    is_s_liang: bool,
}

#[derive(Debug, Clone)]
struct DictionaryEntry {
    source: String,
    target: String,
}

pub struct Qt2025Runtime {
    name_rules_by_char: HashMap<u16, Vec<usize>>,
    name_rules_leading_with_name: Vec<usize>,
    number_rules_by_char: HashMap<u16, Vec<usize>>,
    number_rules_leading_with_number: Vec<usize>,
    name_rules: Vec<Rule>,
    number_rules: Vec<Rule>,
    surnames_by_first_char: HashMap<u16, Vec<DictionaryEntry>>,
    suffixes_by_first_char: HashMap<u16, Vec<DictionaryEntry>>,
}

impl Qt2025Runtime {
    pub fn create(
        rules: &[(String, String)],
        surnames: &[(String, String)],
        suffixes: &[(String, String)],
    ) -> Option<Self> {
        let mut name_rules = Vec::new();
        let mut number_rules = Vec::new();

        for (src, rep) in rules {
            let Some(rule) = compile_rule(src.trim(), rep.trim()) else {
                continue;
            };
            if rule.slots.first() == Some(&Slot::Name) {
                name_rules.push(rule);
            } else if rule.slots.first() == Some(&Slot::Number) && rule.source != "{s}" {
                number_rules.push(rule);
            }
        }

        name_rules.sort_by(|a, b| {
            b.normalized_length
                .cmp(&a.normalized_length)
                .then_with(|| a.source.cmp(&b.source))
        });
        number_rules.sort_by(|a, b| {
            b.source
                .encode_utf16()
                .count()
                .cmp(&a.source.encode_utf16().count())
                .then_with(|| a.source.cmp(&b.source))
        });

        let surname_entries = to_entries(surnames);
        let suffix_entries = to_entries(suffixes);

        if name_rules.is_empty()
            && number_rules.is_empty()
            && surname_entries.is_empty()
            && suffix_entries.is_empty()
        {
            return None;
        }

        let mut name_rules_by_char: HashMap<u16, Vec<usize>> = HashMap::new();
        let mut name_rules_leading_with_name = Vec::new();
        for (idx, rule) in name_rules.iter().enumerate() {
            for &ch in &rule.filter.chars {
                let mut tmp = [0u16; 2];
                let u = ch.encode_utf16(&mut tmp)[0];
                name_rules_by_char.entry(u).or_default().push(idx);
            }
            if rule.filter.allows_name {
                name_rules_leading_with_name.push(idx);
            }
        }

        let mut number_rules_by_char: HashMap<u16, Vec<usize>> = HashMap::new();
        let mut number_rules_leading_with_number = Vec::new();
        for (idx, rule) in number_rules.iter().enumerate() {
            for &ch in &rule.filter.chars {
                let mut tmp = [0u16; 2];
                let u = ch.encode_utf16(&mut tmp)[0];
                number_rules_by_char.entry(u).or_default().push(idx);
            }
            if rule.filter.allows_number {
                number_rules_leading_with_number.push(idx);
            }
        }

        let mut surnames_by_first_char: HashMap<u16, Vec<DictionaryEntry>> = HashMap::new();
        for entry in surname_entries {
            if let Some(first_u16) = entry.source.encode_utf16().next() {
                surnames_by_first_char.entry(first_u16).or_default().push(entry);
            }
        }
        let mut suffixes_by_first_char: HashMap<u16, Vec<DictionaryEntry>> = HashMap::new();
        for entry in suffix_entries {
            if let Some(first_u16) = entry.source.encode_utf16().next() {
                suffixes_by_first_char.entry(first_u16).or_default().push(entry);
            }
        }

        Some(Self {
            name_rules_by_char,
            name_rules_leading_with_name,
            number_rules_by_char,
            number_rules_leading_with_number,
            name_rules,
            number_rules,
            surnames_by_first_char,
            suffixes_by_first_char,
        })
    }

    pub fn match_at<'t, FResolve, FContains>(
        &self,
        text: &Utf16Text<'t>,
        offset: usize,
        resolve_name: FResolve,
        has_name_at_offset: bool,
        contains_exact: FContains,
    ) -> Option<Qt2025Match>
    where
        FResolve: Fn(usize, usize) -> Option<String>,
        FContains: Fn(&[u16]) -> bool,
    {
        if offset >= text.u16_len() {
            return None;
        }
        let first_cu = text.u16s[offset];
        let next_cu = text.u16s.get(offset + 1).copied();
        let is_preposed_modifier = (first_cu == '余' as u16 || first_cu == '多' as u16)
            && next_cu.is_some_and(is_section_unit_u16);
        let effective_first_cu = if is_preposed_modifier {
            next_cu.unwrap()
        } else {
            first_cu
        };
        let is_num_char = is_ascii_digit_u16(effective_first_cu) || is_number_char_u16(effective_first_cu);

        let name_char_rules = self.name_rules_by_char.get(&effective_first_cu);
        let has_name_rules = name_char_rules.is_some()
            || (has_name_at_offset && !self.name_rules_leading_with_name.is_empty());
        let has_surname_candidate = self.surnames_by_first_char.contains_key(&first_cu);
        let num_char_rules = self.number_rules_by_char.get(&effective_first_cu);
        let has_num_rules = num_char_rules.is_some()
            || (is_num_char && !self.number_rules_leading_with_number.is_empty());

        if !has_name_rules && !has_surname_candidate && !has_num_rules {
            return None;
        }

        let scan_end = (offset + MAX_SCAN_CHARS).min(text.u16_len());
        let raw_window = text.slice_u16(offset, scan_end);
        let input = normalize_number_modifiers(raw_window);

        if has_name_rules {
            if let Some(char_indices) = name_char_rules {
                if let Some(m) = self.match_rule_list(&self.name_rules, char_indices, &input, offset, &resolve_name) {
                    return Some(m);
                }
            }
            if has_name_at_offset && !self.name_rules_leading_with_name.is_empty() {
                if let Some(m) = self.match_rule_list(
                    &self.name_rules,
                    &self.name_rules_leading_with_name,
                    &input,
                    offset,
                    &resolve_name,
                ) {
                    return Some(m);
                }
            }
        }

        if has_surname_candidate {
            if let Some(m) = self.match_surname_suffix(text, offset, &contains_exact) {
                return Some(m);
            }
        }

        if has_num_rules {
            if let Some(char_indices) = num_char_rules {
                if let Some(m) = self.match_rule_list(&self.number_rules, char_indices, &input, offset, &resolve_name) {
                    return Some(m);
                }
            }
            if is_num_char && !self.number_rules_leading_with_number.is_empty() {
                if let Some(m) = self.match_rule_list(
                    &self.number_rules,
                    &self.number_rules_leading_with_number,
                    &input,
                    offset,
                    &resolve_name,
                ) {
                    return Some(m);
                }
            }
        }

        None
    }

    fn match_rule_list<FResolve>(
        &self,
        rules: &[Rule],
        indices: &[usize],
        input: &str,
        source_offset: usize,
        resolve_name: &FResolve,
    ) -> Option<Qt2025Match>
    where
        FResolve: Fn(usize, usize) -> Option<String>,
    {
        if input.is_empty() {
            return None;
        }
        for &idx in indices {
            let rule = &rules[idx];
            let Some(caps) = rule.pattern.captures(input) else {
                continue;
            };
            let full_match = caps.get(0).unwrap();
            if full_match.start() != 0 {
                continue;
            }
            if rule.is_s_liang && starts_with_chinese_number_trail(&input[full_match.end()..]) {
                continue;
            }

            let match_u16_len = full_match.as_str().encode_utf16().count();
            let mut effective_end_exclusive = source_offset + match_u16_len;
            let mut values: Vec<String> = Vec::with_capacity(rule.slots.len());
            let mut slot_failed = false;

            for (i, &slot) in rule.slots.iter().enumerate() {
                let Some(group) = caps.get(i + 1) else {
                    slot_failed = true;
                    break;
                };
                let raw = group.as_str().trim();
                if raw.is_empty() {
                    slot_failed = true;
                    break;
                }
                let value = match slot {
                    Slot::Name => {
                        let g_u16_start = input[..group.start()].encode_utf16().count();
                        let g_u16_len = group.as_str().encode_utf16().count();
                        let abs_start = source_offset + g_u16_start;
                        let abs_end = abs_start + g_u16_len;
                        if rule.source.ends_with("{n}") {
                            let mut resolved = None;
                            for cand_end in (abs_start + 1..=abs_end).rev() {
                                if let Some(r) = resolve_name(abs_start, cand_end) {
                                    effective_end_exclusive = cand_end;
                                    resolved = Some(r);
                                    break;
                                }
                            }
                            match resolved {
                                Some(r) => r,
                                None => {
                                    slot_failed = true;
                                    break;
                                }
                            }
                        } else {
                            match resolve_name(abs_start, abs_end) {
                                Some(r) => r,
                                None => {
                                    slot_failed = true;
                                    break;
                                }
                            }
                        }
                    }
                    Slot::Number => {
                        match render_number_for_rule(raw, &rule.source, &rule.replacement, i + 1) {
                            Some(n) => n,
                            None => {
                                slot_failed = true;
                                break;
                            }
                        }
                    }
                };
                values.push(value.trim().to_string());
            }
            if slot_failed || values.len() != rule.slots.len() {
                continue;
            }

            let mut rendered = rule.replacement.clone();
            if rule.slots.len() == 1 {
                rendered = rendered
                    .replace("{n}", &values[0])
                    .replace("{s}", &values[0])
                    .replace("{1}", &values[0]);
            } else {
                for (i, v) in values.iter().enumerate() {
                    let placeholder = format!("{{{}}}", i + 1);
                    rendered = rendered.replace(&placeholder, v);
                }
            }
            rendered = render_small_day_as_mung(&rendered);
            let is_name = rule.slots.first() == Some(&Slot::Name);
            return Some(Qt2025Match {
                end_exclusive: effective_end_exclusive,
                translation: rendered,
                priority: if is_name {
                    NAME_RULE_PRIORITY
                } else {
                    NUMBER_RULE_PRIORITY
                },
                kind: if is_name {
                    Qt2025MatchKind::NameRule
                } else {
                    Qt2025MatchKind::NumberRule
                },
            });
        }
        None
    }

    fn match_surname_suffix<FContains>(
        &self,
        text: &Utf16Text<'_>,
        offset: usize,
        contains_exact: &FContains,
    ) -> Option<Qt2025Match>
    where
        FContains: Fn(&[u16]) -> bool,
    {
        let first_cu = *text.u16s.get(offset)?;
        let surnames = self.surnames_by_first_char.get(&first_cu)?;
        let tail_str = text.slice_u16(offset, text.u16_len());
        for surname in surnames {
            if !tail_str.starts_with(&surname.source) {
                continue;
            }
            let surname_u16_len = surname.source.encode_utf16().count();
            let suffix_offset = offset + surname_u16_len;
            let Some(&suffix_first_cu) = text.u16s.get(suffix_offset) else {
                continue;
            };
            let Some(suffixes) = self.suffixes_by_first_char.get(&suffix_first_cu) else {
                continue;
            };
            let after_surname = text.slice_u16(suffix_offset, text.u16_len());
            for suffix in suffixes {
                if !after_surname.starts_with(&suffix.source) {
                    continue;
                }
                let suffix_u16_len = suffix.source.encode_utf16().count();
                let end_exclusive = suffix_offset + suffix_u16_len;
                let total_u16_len = end_exclusive - offset;
                if !(2..=MAX_SURNAME_SUFFIX_CHARS).contains(&total_u16_len) {
                    continue;
                }
                if contains_exact(&text.u16s[offset..end_exclusive]) {
                    continue;
                }
                return Some(Qt2025Match {
                    end_exclusive,
                    translation: format!("{} {}", surname.target.trim(), suffix.target.trim()),
                    priority: SURNAME_SUFFIX_PRIORITY,
                    kind: Qt2025MatchKind::SurnameSuffix,
                });
            }
        }
        None
    }
}

fn to_entries(pairs: &[(String, String)]) -> Vec<DictionaryEntry> {
    let mut seen = HashSet::new();
    let mut entries = Vec::new();
    for (s, t) in pairs {
        let src = s.trim();
        let tgt = t.trim();
        if !src.is_empty() && !tgt.is_empty() && seen.insert(src.to_string()) {
            entries.push(DictionaryEntry {
                source: src.to_string(),
                target: tgt.to_string(),
            });
        }
    }
    entries.sort_by(|a, b| {
        b.source
            .encode_utf16()
            .count()
            .cmp(&a.source.encode_utf16().count())
    });
    entries
}

#[inline]
fn is_section_unit_u16(cu: u16) -> bool {
    cu == '百' as u16 || cu == '千' as u16 || cu == '万' as u16 || cu == '亿' as u16
}

#[inline]
fn is_ascii_digit_u16(cu: u16) -> bool {
    (b'0' as u16..=b'9' as u16).contains(&cu)
}

#[inline]
fn is_number_char_u16(cu: u16) -> bool {
    matches!(
        char::from_u32(cu as u32),
        Some(
            '零' | '一'
                | '二'
                | '三'
                | '四'
                | '五'
                | '六'
                | '七'
                | '八'
                | '九'
                | '十'
                | '百'
                | '千'
                | '万'
                | '亿'
                | '两'
                | '〇'
                | '点'
        )
    )
}

fn starts_with_chinese_number_trail(s: &str) -> bool {
    let mut chars = s.chars();
    let Some(first) = chars.next() else {
        return false;
    };
    first.is_ascii_digit() || is_number_char_u16(first as u16)
}

fn normalize_number_modifiers(text: &str) -> String {
    let chars: Vec<char> = text.chars().collect();
    if chars.len() < 2 {
        return text.to_string();
    }
    let mut out = String::with_capacity(text.len());
    let mut i = 0;
    while i < chars.len() {
        let cur = chars[i];
        if (cur == '余' || cur == '多') && i + 1 < chars.len() {
            let next = chars[i + 1];
            if matches!(next, '百' | '千' | '万' | '亿') {
                out.push(next);
                out.push(cur);
                i += 2;
                continue;
            }
        }
        out.push(cur);
        i += 1;
    }
    out
}

fn compile_rule(source: &str, replacement: &str) -> Option<Rule> {
    if source.is_empty() || replacement.is_empty() || source == "{h}{t}" {
        return None;
    }
    let has_name = source.contains("{n}");
    let has_number = source.contains("{s}");
    if has_name == has_number {
        return None;
    }
    let slot_token = if has_name { "{n}" } else { "{s}" };
    let slot = if has_name { Slot::Name } else { Slot::Number };
    let mut slots = Vec::new();
    let normalized_source = source.replace('(', "(?:");
    let mut pattern = String::with_capacity(normalized_source.len() * 2 + 4);
    pattern.push('^');

    let mut cursor = 0;
    while cursor < normalized_source.len() {
        if normalized_source[cursor..].starts_with(slot_token) {
            if slot == Slot::Number {
                pattern.push_str(r"\s*");
            }
            if slot == Slot::Number {
                pattern.push_str(NUMBER_CAPTURE);
            } else if cursor + slot_token.len() == normalized_source.len() {
                pattern.push_str(TRAILING_NAME_CAPTURE);
            } else {
                pattern.push_str(NAME_CAPTURE);
            }
            if slot == Slot::Number {
                pattern.push_str(r"\s*");
            }
            slots.push(slot);
            cursor += slot_token.len();
        } else {
            let ch = normalized_source[cursor..].chars().next().unwrap();
            if ch.is_whitespace() {
                pattern.push_str(r"\s*");
                cursor += ch.len_utf8();
                while cursor < normalized_source.len() {
                    let next_ch = normalized_source[cursor..].chars().next().unwrap();
                    if next_ch.is_whitespace() {
                        cursor += next_ch.len_utf8();
                    } else {
                        break;
                    }
                }
            } else {
                pattern.push(ch);
                cursor += ch.len_utf8();
            }
        }
    }

    let compiled = Regex::new(&pattern).ok()?;
    Some(Rule {
        source: source.to_string(),
        replacement: replacement.to_string(),
        pattern: compiled,
        slots,
        normalized_length: normalized_rule_length(source),
        filter: extract_lead_filter(source),
        is_s_liang: source == "{s}两",
    })
}

fn normalized_rule_length(source: &str) -> usize {
    static PAREN_RE: OnceLock<Regex> = OnceLock::new();
    static BRACKET_RE: OnceLock<Regex> = OnceLock::new();
    let paren_re = PAREN_RE.get_or_init(|| Regex::new(r"\([^)]*\)").unwrap());
    let bracket_re = BRACKET_RE.get_or_init(|| Regex::new(r"\[[^\]]*\]").unwrap());

    let after_paren = paren_re.replace_all(source, |caps: &regex::Captures| {
        let full = &caps[0];
        let inner = &full[1..full.len() - 1];
        inner
            .split('|')
            .min_by_key(|s| s.encode_utf16().count())
            .unwrap_or("")
            .to_string()
    });
    let after_bracket = bracket_re.replace_all(&after_paren, "c");
    after_bracket
        .replace("{n}", "c")
        .replace("{s}", "c")
        .replace('?', "")
        .encode_utf16()
        .count()
}

fn extract_lead_filter(source: &str) -> LeadFilter {
    static OPT_BRACKET: OnceLock<Regex> = OnceLock::new();
    static OPT_PAREN: OnceLock<Regex> = OnceLock::new();
    static BRACKET: OnceLock<Regex> = OnceLock::new();
    static PAREN: OnceLock<Regex> = OnceLock::new();

    let opt_b = OPT_BRACKET.get_or_init(|| Regex::new(r"^\[([^\]]+)\]\?").unwrap());
    let opt_p = OPT_PAREN.get_or_init(|| Regex::new(r"^\(([^)]+)\)\?").unwrap());
    let brk = BRACKET.get_or_init(|| Regex::new(r"^\[([^\]]+)\]").unwrap());
    let par = PAREN.get_or_init(|| Regex::new(r"^\(([^)]+)\)").unwrap());

    let mut chars = HashSet::new();
    let mut allows_number = false;
    let mut allows_name = false;

    let mut rest = source;
    while !rest.is_empty() {
        if rest.starts_with("{s}") {
            allows_number = true;
            break;
        }
        if rest.starts_with("{n}") {
            allows_name = true;
            break;
        }
        if let Some(caps) = opt_b.captures(rest) {
            for c in caps[1].chars() {
                chars.insert(c);
            }
            rest = &rest[caps.get(0).unwrap().end()..];
            continue;
        }
        if let Some(caps) = opt_p.captures(rest) {
            for alt in caps[1].split('|') {
                if let Some(c) = alt.chars().next() {
                    chars.insert(c);
                }
            }
            rest = &rest[caps.get(0).unwrap().end()..];
            continue;
        }
        if let Some(caps) = brk.captures(rest) {
            for c in caps[1].chars() {
                chars.insert(c);
            }
            break;
        }
        if let Some(caps) = par.captures(rest) {
            for alt in caps[1].split('|') {
                if let Some(c) = alt.chars().next() {
                    chars.insert(c);
                }
            }
            break;
        }
        if let Some(c) = rest.chars().next() {
            chars.insert(c);
        }
        break;
    }

    LeadFilter {
        chars,
        allows_number,
        allows_name,
    }
}

fn render_small_day_as_mung(rendered: &str) -> String {
    if rendered.len() >= 5 && rendered[..5].eq_ignore_ascii_case("ngày ") {
        let rest = &rendered[5..];
        let digits_len = rest.bytes().take_while(|b| b.is_ascii_digit()).count();
        if digits_len > 0 {
            if let Ok(day) = rest[..digits_len].parse::<i32>() {
                if (1..=9).contains(&day) {
                    return format!("mùng{}", &rendered[4..]);
                }
            }
        }
    }
    rendered.to_string()
}

#[inline]
fn qt2025_digit(ch: char) -> Option<i64> {
    match ch {
        '零' | '〇' => Some(0),
        '一' => Some(1),
        '二' | '两' => Some(2),
        '三' => Some(3),
        '四' => Some(4),
        '五' => Some(5),
        '六' => Some(6),
        '七' => Some(7),
        '八' => Some(8),
        '九' => Some(9),
        _ => None,
    }
}

#[inline]
fn qt2025_unit(ch: char) -> Option<i64> {
    match ch {
        '十' => Some(10),
        '百' => Some(100),
        '千' => Some(1_000),
        _ => None,
    }
}

fn render_number_for_rule(
    raw: &str,
    source_pattern: &str,
    replacement: &str,
    slot_number: usize,
) -> Option<String> {
    if source_pattern == "{s}两" {
        return parse_qt2025_integer(raw).map(|n| format!("{} lượng", format_qt2025_number_text(n)));
    }
    if source_pattern.starts_with("百分") {
        return qt2025_decimal_string(raw);
    }
    if raw.contains('.') || raw.contains(',') || (raw.len() > 1 && raw.starts_with('0')) {
        return Some(raw.replace(',', "."));
    }
    if let Some(r) = try_vietnamese_range(raw) {
        return Some(r);
    }
    if let Some(r) = try_postfixed_range(raw) {
        return Some(r);
    }
    let raw_chars: Vec<char> = raw.chars().collect();
    if raw_chars.len() == 2 {
        if let (Some(d0), Some(d1)) = (qt2025_digit(raw_chars[0]), qt2025_digit(raw_chars[1])) {
            return Some(format!("{d0}-{d1}"));
        }
    }
    let number = parse_qt2025_integer(raw)?;
    if has_numeric_replacement_context(replacement, slot_number) {
        Some(number.to_string())
    } else {
        Some(format_qt2025_number_text(number))
    }
}

fn has_numeric_replacement_context(replacement: &str, slot_number: usize) -> bool {
    let lower = replacement.to_lowercase();
    let p_slot = format!("{{{slot_number}}}");
    for placeholder in ["{s}", p_slot.as_str()] {
        let mut search_from = 0;
        while let Some(pos) = lower[search_from..].find(placeholder) {
            let abs_pos = search_from + pos;
            let prefix = lower[..abs_pos].trim_end();
            if prefix.ends_with("năm") || prefix.ends_with("chương") {
                return true;
            }
            search_from = abs_pos + placeholder.len();
        }
    }
    false
}

fn qt2025_decimal_string(raw: &str) -> Option<String> {
    let normalized = raw.trim().replace(',', ".");
    if !normalized.is_empty()
        && normalized
            .bytes()
            .all(|b| b.is_ascii_digit() || b == b'.' || b == b'-' || b == b'+')
        && normalized.parse::<f64>().is_ok()
    {
        return Some(normalized);
    }
    if let Some((int_part, dec_part)) = normalized.split_once('点') {
        let integer = parse_qt2025_integer(int_part)?;
        let mut decimal = String::new();
        for ch in dec_part.chars() {
            if ch.is_ascii_digit() {
                decimal.push(ch);
            } else if let Some(d) = qt2025_digit(ch) {
                decimal.push((b'0' + d as u8) as char);
            } else {
                return None;
            }
        }
        return Some(format!("{integer}.{decimal}"));
    }
    if normalized.chars().count() >= 2 && normalized.chars().all(|c| qt2025_digit(c).is_some()) {
        let mut s = String::new();
        for ch in normalized.chars() {
            s.push_str(&qt2025_digit(ch)?.to_string());
        }
        return Some(s);
    }
    parse_qt2025_integer(&normalized).map(|n| n.to_string())
}

fn parse_qt2025_integer(raw: &str) -> Option<i64> {
    let text: String = raw.chars().filter(|c| !c.is_whitespace()).collect();
    if text.is_empty() {
        return None;
    }
    if let Ok(v) = text.parse::<i64>() {
        return Some(v);
    }
    static MIXED_RE: OnceLock<Regex> = OnceLock::new();
    let mixed_re = MIXED_RE.get_or_init(|| Regex::new(r"^(\d+)([万亿])(\d)$").unwrap());
    if let Some(caps) = mixed_re.captures(&text) {
        let leading: i64 = caps[1].parse().ok()?;
        let section = if &caps[2] == "万" { 10_000 } else { 100_000_000 };
        let tail: i64 = caps[3].parse().ok()?;
        return Some(leading * section + tail * (section / 10));
    }
    if let Some(idx) = text.rfind('亿') {
        let leading_str = &text[..idx];
        let leading = if leading_str.is_empty() {
            1
        } else {
            parse_qt2025_integer(leading_str)?
        };
        let trailing = &text[idx + '亿'.len_utf8()..];
        let base = leading * 100_000_000;
        let mut t_chars = trailing.chars();
        if let (Some(c), None) = (t_chars.next(), t_chars.next()) {
            if let Some(d) = qt2025_digit(c) {
                return Some(base + d * 10_000_000);
            }
        }
        return Some(base + parse_qt2025_integer(trailing).unwrap_or(0));
    }
    if let Some(idx) = text.rfind('万') {
        let leading_str = &text[..idx];
        let leading = if leading_str.is_empty() {
            1
        } else {
            parse_qt2025_integer(leading_str)?
        };
        let trailing = &text[idx + '万'.len_utf8()..];
        let base = leading * 10_000;
        let mut t_chars = trailing.chars();
        if let (Some(c), None) = (t_chars.next(), t_chars.next()) {
            if let Some(d) = qt2025_digit(c) {
                return Some(base + d * 1_000);
            }
        }
        return Some(base + parse_qt2025_integer(trailing).unwrap_or(0));
    }
    if text.chars().count() >= 3 && text.chars().all(|c| qt2025_digit(c).is_some()) {
        let mut val = 0i64;
        for ch in text.chars() {
            val = val.checked_mul(10)?.checked_add(qt2025_digit(ch)?)?;
        }
        return Some(val);
    }
    if text == "十" {
        return Some(10);
    }
    let mut result = 0i64;
    let mut digit: Option<i64> = None;
    for ch in text.chars() {
        if let Some(d) = qt2025_digit(ch) {
            digit = Some(d);
        } else if let Some(u) = qt2025_unit(ch) {
            result += digit.unwrap_or(1) * u;
            digit = None;
        } else {
            return None;
        }
    }
    Some(result + digit.unwrap_or(0))
}

fn try_postfixed_range(raw: &str) -> Option<String> {
    let chars: Vec<char> = raw.chars().collect();
    if chars.len() < 3 {
        return None;
    }
    let first = qt2025_digit(chars[chars.len() - 2])?;
    let second = qt2025_digit(chars[chars.len() - 1])?;
    if first == 0 {
        return None;
    }
    let prefix: String = chars[..chars.len() - 2].iter().collect();
    let base = parse_qt2025_integer(&prefix)?;
    if base <= 0 || base % 10 != 0 {
        return None;
    }
    Some(format!("{}-{}", base + first, base + second))
}

fn try_vietnamese_range(raw: &str) -> Option<String> {
    static COMPLEX_RE: OnceLock<Regex> = OnceLock::new();
    static SIMPLE_UNIT_RE: OnceLock<Regex> = OnceLock::new();
    static SIMPLE_RE: OnceLock<Regex> = OnceLock::new();
    static SUFFIX_RE: OnceLock<Regex> = OnceLock::new();

    let complex = COMPLEX_RE
        .get_or_init(|| Regex::new(r"^([十百千]+?)([一二三四五六七八九])([一二三四五六七八九])([万亿])$").unwrap());
    let simple_unit = SIMPLE_UNIT_RE
        .get_or_init(|| Regex::new(r"^([一二三四五六七八九两])([一二三四五六七八九])([十百千])([万亿])$").unwrap());
    let simple = SIMPLE_RE
        .get_or_init(|| Regex::new(r"^([一二三四五六七八九两])([一二三四五六七八九])([十百千万亿])$").unwrap());
    let suffix = SUFFIX_RE
        .get_or_init(|| Regex::new(r"^(.*[万亿])([一二三四五六七八九])([一二三四五六七八九])$").unwrap());

    if let Some(caps) = complex.captures(raw) {
        let base_text = &caps[1];
        let first = qt2025_digit(caps[2].chars().next()?)?;
        let second = qt2025_digit(caps[3].chars().next()?)?;
        if first >= second {
            return None;
        }
        let section = if &caps[4] == "万" { 10_000 } else { 100_000_000 };
        let step = if base_text.ends_with('千') {
            100
        } else if base_text.ends_with('百') {
            10
        } else {
            1
        };
        let base = parse_qt2025_integer(base_text)?;
        return Some(format!(
            "{}-{}",
            format_qt2025_number_text((base + first * step) * section),
            format_qt2025_number_text((base + second * step) * section),
        ));
    }

    if let Some(caps) = simple_unit.captures(raw) {
        let first = qt2025_digit(caps[1].chars().next()?)?;
        let second = qt2025_digit(caps[2].chars().next()?)?;
        if first >= second {
            return None;
        }
        let unit = qt2025_unit(caps[3].chars().next()?)?;
        let label = if &caps[4] == "万" { "vạn" } else { "ức" };
        return Some(format!("{}-{} {}", first * unit, second * unit, label));
    }

    if let Some(caps) = simple.captures(raw) {
        let first = qt2025_digit(caps[1].chars().next()?)?;
        let second = qt2025_digit(caps[2].chars().next()?)?;
        if first >= second {
            return None;
        }
        let unit_ch = caps[3].chars().next()?;
        return match unit_ch {
            '亿' => Some(format!("{first}-{second} ức")),
            '万' => Some(format!("{first}-{second} vạn")),
            '千' => Some(format!("{first}-{second} ngàn")),
            _ => {
                let u = qt2025_unit(unit_ch)?;
                Some(format!("{}-{}", first * u, second * u))
            }
        };
    }

    if let Some(caps) = suffix.captures(raw) {
        let base_text = &caps[1];
        let first = qt2025_digit(caps[2].chars().next()?)?;
        let second = qt2025_digit(caps[3].chars().next()?)?;
        if first >= second {
            return None;
        }
        let step = if base_text.ends_with('亿') { 10_000_000 } else { 1_000 };
        let base = parse_qt2025_integer(base_text)?;
        return Some(format!(
            "{}-{}",
            format_qt2025_number_text(base + first * step),
            format_qt2025_number_text(base + second * step),
        ));
    }

    None
}

fn format_us_integer(number: i64) -> String {
    let neg = number < 0;
    let abs = number.unsigned_abs().to_string();
    let mut out = String::with_capacity(abs.len() + abs.len() / 3 + 1);
    if neg {
        out.push('-');
    }
    for (idx, b) in abs.bytes().enumerate() {
        if idx > 0 && (abs.len() - idx) % 3 == 0 {
            out.push(',');
        }
        out.push(b as char);
    }
    out
}

fn format_qt2025_number_text(number: i64) -> String {
    if number == 0 {
        return "0".to_string();
    }
    if (-9_999..=9_999).contains(&number) {
        return format_us_integer(number);
    }
    let mut parts = Vec::new();
    let mut remainder = number;
    let hundred_million = remainder / 100_000_000;
    if hundred_million > 0 {
        parts.push(format!("{} ức", format_qt2025_number_text(hundred_million)));
        remainder %= 100_000_000;
    }
    let ten_thousand = remainder / 10_000;
    if ten_thousand > 0 {
        parts.push(format!("{} vạn", format_us_integer(ten_thousand)));
        remainder %= 10_000;
    }
    if remainder > 0 {
        parts.push(format_us_integer(remainder));
    }
    parts.join(" ")
}
