//! Shared types, UTF-16 utilities, scoring constants, and dictionary cleaners for QuickTranslator.

use std::borrow::Cow;
use std::collections::HashMap;

pub const QUICK_DICTIONARY_IGNORE_TARGET: &str = "\u{E620}QT_IGNORE\u{E621}";
pub const MAPPED_ENGINE_NAME: &str = "quick_translator_exact";

pub const FNV_OFFSET_BASIS_I32: i32 = -2128831035;
pub const FNV_PRIME_I32: i32 = 16777619;

pub const LENGTH_SCORE_FACTOR: i64 = 100;
pub const LONG_PHRASE_SCORE_FACTOR: i64 = 30;
pub const STRUCTURED_CONTIGUOUS_SCORE_FACTOR: i64 = 1_000;
pub const TEMPLATE_CONTIGUOUS_SCORE_FACTOR: i64 = 1_000;
pub const SATURATED_LENGTH_CHARS: i64 = 6;
pub const FALLBACK_SCORE: i64 = 1;
pub const GRAMMAR_SCORE_BONUS: i64 = 8_000;
pub const TEMPLATE_SCORE_BONUS: i64 = 7_000;
pub const IGNORE_SCORE_BONUS: i64 = 1_000_000;
pub const PROJECT_TERM_SPLIT_PENALTY: i64 = -20_000;
pub const TARGET_QUALITY_SCORE_FACTOR: i64 = 1;
pub const TRANSLATION_FRAGMENT_PENALTY: i64 = 2_200;
pub const SINGLE_CHAR_LEXICAL_SPLIT_PENALTY: i64 = 350;
pub const SINGLE_CHAR_FUNCTION_SPLIT_PENALTY: i64 = 2_400;
pub const PHONETIC_FALLBACK_PENALTY: i64 = 1_200;
pub const DEFINITION_TARGET_SCORE_PENALTY: i64 = 2_800;
pub const LATEST_CORRECTION_SOURCE_QUALITY_BONUS: i64 = 12_000;
pub const LATEST_CORRECTION_LENGTH_SCORE_FACTOR: i64 = 1_000;
pub const CORRECTION_SOURCE_QUALITY_BONUS: i64 = 4_000;
pub const CORRECTION_LENGTH_SCORE_FACTOR: i64 = 1_000;
pub const REVIEWED_SOURCE_QUALITY_BONUS: i64 = 900;
pub const CATALOG_NAME_SOURCE_QUALITY_BONUS: i64 = 300;
pub const LEGACY_SOURCE_QUALITY_PENALTY: i64 = -500;
pub const SYNTHETIC_SOURCE_QUALITY_PENALTY: i64 = -250;
pub const QT2020_SOURCE_PRIORITY: i32 = 500;
pub const SYNTHETIC_GRAMMAR_SOURCE_PRIORITY: i32 = -100;
pub const TRUSTED_GRAMMAR_PRIORITY: i32 = 800;
pub const REVIEWED_TEMPLATE_PRIORITY: i32 = 855;
pub const PROJECT_TEMPLATE_PRIORITY: i32 = 900;
pub const QT2020_TEMPLATE_PRIORITY: i32 = 80;
pub const QT2025_RUNTIME_SCORE_BONUS: i64 = 250_000;
pub const MAX_QT2025_STRUCTURED_LOOKBACK: usize = 32;
pub const MAX_QT2025_CORRECTION_LOOKBACK: usize = 192;
pub const MAX_TEMPLATE_RULES: usize = 4_000;
pub const MAX_PROJECT_TEMPLATE_RULES: usize = 512;
pub const MAX_SLOT_CANDIDATES: usize = 8;
pub const MAX_GRAMMAR_SLOT_CHARS: usize = 16;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
#[repr(u8)]
pub enum QuickDictType {
    Ignore = 0,
    Name = 1,
    Pronoun = 2,
    Term = 3,
    VietPhrase = 4,
    LuatNhan = 5,
    Phonetic = 6,
}

impl QuickDictType {
    pub fn parse_str(value: &str) -> Self {
        match value.trim().to_ascii_lowercase().as_str() {
            "ignore" => QuickDictType::Ignore,
            "name" => QuickDictType::Name,
            "pronoun" => QuickDictType::Pronoun,
            "term" => QuickDictType::Term,
            "luat_nhan" | "luatnhan" | "template" | "rule" => QuickDictType::LuatNhan,
            "phonetic" => QuickDictType::Phonetic,
            _ => QuickDictType::VietPhrase,
        }
    }

    pub fn type_score(self) -> i32 {
        match self {
            QuickDictType::Ignore => 10_000,
            QuickDictType::Name => 700,
            QuickDictType::Pronoun => 550,
            QuickDictType::Term => 450,
            QuickDictType::VietPhrase => 400,
            QuickDictType::LuatNhan => 300,
            QuickDictType::Phonetic => 100,
        }
    }

    pub fn rank(self) -> i32 {
        match self {
            QuickDictType::Ignore => 7,
            QuickDictType::Name => 6,
            QuickDictType::Pronoun => 5,
            QuickDictType::Term => 4,
            QuickDictType::VietPhrase => 3,
            QuickDictType::LuatNhan => 2,
            QuickDictType::Phonetic => 1,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
#[repr(u8)]
pub enum TermSourceQuality {
    Legacy = 0,
    Synthetic = 1,
    Base = 2,
    CatalogName = 3,
    Reviewed = 4,
    Correction = 5,
    LatestCorrection = 6,
    Project = 7,
}

impl TermSourceQuality {
    pub fn rank(self) -> i32 {
        self as i32
    }

    pub fn is_correction(self) -> bool {
        matches!(
            self,
            TermSourceQuality::Correction | TermSourceQuality::LatestCorrection
        )
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
#[repr(u16)]
pub enum TermPos {
    Unknown = 0,
    Name = 1,
    Pronoun = 2,
    Person = 3,
    Location = 4,
    Noun = 5,
    Verb = 6,
    Adjective = 7,
    Adverb = 8,
    Function = 9,
}

impl TermPos {
    pub fn mask(self) -> u16 {
        1u16 << (self as u16)
    }

    pub fn from_constraint(raw: &str) -> Option<Self> {
        match raw.trim().to_ascii_lowercase().as_str() {
            "name" | "proper" | "proper_name" => Some(TermPos::Name),
            "pronoun" | "pro" => Some(TermPos::Pronoun),
            "person" | "human" => Some(TermPos::Person),
            "location" | "loc" | "place" => Some(TermPos::Location),
            "noun" | "n" => Some(TermPos::Noun),
            "verb" | "v" => Some(TermPos::Verb),
            "adj" | "adjective" | "a" => Some(TermPos::Adjective),
            "adv" | "adverb" | "d" => Some(TermPos::Adverb),
            "function" | "func" | "particle" => Some(TermPos::Function),
            "unknown" | "any" => Some(TermPos::Unknown),
            _ => None,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum CandidateKind {
    Lexical,
    Phonetic,
    Literal,
}

#[derive(Debug, Clone)]
pub struct OwnedTerm {
    pub source: String,
    pub source_u16: Vec<u16>,
    pub target: String,
    pub dict_type: QuickDictType,
    pub source_priority: i32,
    pub project_owned: bool,
    pub runtime_pos: Option<TermPos>,
    pub source_quality: TermSourceQuality,
    pub target_score: i32,
    pub is_def_like: bool,
}

impl OwnedTerm {
    pub fn new(
        source: String,
        target: String,
        dict_type: QuickDictType,
        source_priority: i32,
        project_owned: bool,
        runtime_pos: Option<TermPos>,
        source_quality: TermSourceQuality,
    ) -> Self {
        let source_u16: Vec<u16> = source.encode_utf16().collect();
        let target_score = quick_dictionary_target_score(&target);
        let is_def_like = is_definition_like_quick_dictionary_target(&target);
        Self {
            source,
            source_u16,
            target,
            dict_type,
            source_priority,
            project_owned,
            runtime_pos,
            source_quality,
            target_score,
            is_def_like,
        }
    }
}

/// Lightweight borrowed/copyable match representation valid during translation of one token.
#[derive(Debug, Clone)]
pub struct TermMatch<'a> {
    pub start: usize,
    pub end_exclusive: usize,
    pub source: Cow<'a, str>,
    pub target: Cow<'a, str>,
    pub dict_type: QuickDictType,
    pub source_priority: i32,
    pub project_owned: bool,
    pub runtime_pos: Option<TermPos>,
    pub source_quality: TermSourceQuality,
    pub target_score: i32,
    pub is_def_like: bool,
}

impl<'a> TermMatch<'a> {
    pub fn from_owned(term: &'a OwnedTerm, start: usize, end_exclusive: usize) -> Self {
        Self {
            start,
            end_exclusive,
            source: Cow::Borrowed(&term.source),
            target: Cow::Borrowed(&term.target),
            dict_type: term.dict_type,
            source_priority: term.source_priority,
            project_owned: term.project_owned,
            runtime_pos: term.runtime_pos,
            source_quality: term.source_quality,
            target_score: term.target_score,
            is_def_like: term.is_def_like,
        }
    }

    pub fn into_owned(self) -> OwnedTerm {
        OwnedTerm::new(
            self.source.into_owned(),
            self.target.into_owned(),
            self.dict_type,
            self.source_priority,
            self.project_owned,
            self.runtime_pos,
            self.source_quality,
        )
    }
}

#[derive(Debug, Clone)]
pub enum TemplatePart {
    Literal(String),
    Slot {
        index: usize,
        /// Bitmask of `TermPos::mask()`. Empty == 0 means accept any POS.
        accepted_pos_mask: u16,
    },
}

impl TemplatePart {
    pub fn accepts(&self, pos: TermPos) -> bool {
        match self {
            TemplatePart::Literal(_) => false,
            TemplatePart::Slot {
                accepted_pos_mask, ..
            } => *accepted_pos_mask == 0 || (*accepted_pos_mask & pos.mask()) != 0,
        }
    }
}

#[derive(Debug, Clone)]
pub struct SourceTemplate {
    pub source_pattern: String,
    pub parts: Vec<TemplatePart>,
    pub replacement: String,
    pub priority: i32,
    pub category: String,
    pub contiguous_score: bool,
    pub next_literal_after_first_slot: Option<String>,
}

#[derive(Debug, Clone, Default)]
pub struct LeadingSlotTemplateIndex {
    pub by_next_literal_char: HashMap<u16, Vec<SourceTemplate>>,
    pub unindexed: Vec<SourceTemplate>,
}

impl LeadingSlotTemplateIndex {
    pub fn is_empty(&self) -> bool {
        self.by_next_literal_char.is_empty() && self.unindexed.is_empty()
    }
}

#[derive(Debug, Clone, Default)]
pub struct TemplateSet {
    pub templates: Vec<SourceTemplate>,
    pub by_first_char: HashMap<u16, Vec<SourceTemplate>>,
    pub leading_slot_index: LeadingSlotTemplateIndex,
}

#[derive(Debug, Clone)]
pub struct DisplaySegmentU16 {
    pub source_start: usize,
    pub source_end: usize,
    pub display_start: usize,
    pub display_end: usize,
    pub confidence: f32,
    pub exact_character_mapping: bool,
}

#[derive(Debug, Clone)]
pub struct QtMappedOutput {
    pub text: String,
    pub flat_segments: Vec<i32>,
}

#[inline]
pub fn is_cjk(cp: u32) -> bool {
    (0x3400..=0x4DBF).contains(&cp)
        || (0x4E00..=0x9FFF).contains(&cp)
        || (0x20000..=0x2A6DF).contains(&cp)
}

#[inline]
pub fn is_cjk_bmp_u16(u: u16) -> bool {
    (0x3400..=0x4DBF).contains(&u) || (0x4E00..=0x9FFF).contains(&u)
}

#[inline]
pub fn is_han_char(c: char) -> bool {
    let cp = c as u32;
    (0x4E00..=0x9FFF).contains(&cp)
        || (0x3400..=0x4DBF).contains(&cp)
        || (0xF900..=0xFAFF).contains(&cp)
        || (0x20000..=0x2EBEF).contains(&cp)
}

pub fn has_any_cjk_str(s: &str) -> bool {
    s.chars().any(|c| {
        let cp = c as u32;
        (0x3400..=0x4DBF).contains(&cp) || (0x4E00..=0x9FFF).contains(&cp)
    })
}

pub fn has_any_cjk_u16(u16s: &[u16]) -> bool {
    let mut i = 0;
    while i < u16s.len() {
        let u = u16s[i];
        if (0x3400..=0x4DBF).contains(&u) || (0x4E00..=0x9FFF).contains(&u) {
            return true;
        }
        if (0xD800..=0xDBFF).contains(&u) && i + 1 < u16s.len() {
            let lo = u16s[i + 1];
            if (0xDC00..=0xDFFF).contains(&lo) {
                let cp = 0x10000 + (((u as u32 - 0xD800) << 10) | (lo as u32 - 0xDC00));
                if (0x20000..=0x2A6DF).contains(&cp) {
                    return true;
                }
                i += 2;
                continue;
            }
        }
        i += 1;
    }
    false
}

/// Lowercases a BMP UTF-16 code unit identically to Kotlin's `Char.lowercaseChar()`.
#[inline]
pub fn lowercase_u16(u: u16) -> u16 {
    if (b'A' as u16..=b'Z' as u16).contains(&u) {
        u + 32
    } else if u < 0x80 || (0x3400..=0x9FFF).contains(&u) {
        u
    } else if let Some(ch) = char::from_u32(u as u32) {
        let mut lower = ch.to_lowercase();
        let first = lower.next().unwrap_or(ch);
        if lower.next().is_none() && (first as u32) <= 0xFFFF {
            first as u16
        } else {
            u
        }
    } else {
        u
    }
}

pub fn decode_u16_slice(u16s: &[u16]) -> String {
    char::decode_utf16(u16s.iter().copied())
        .map(|r| r.unwrap_or('\u{FFFD}'))
        .collect()
}

pub fn code_point_at_u16(u16s: &[u16], offset: usize) -> (u32, usize) {
    let first = u16s[offset];
    if (0xD800..=0xDBFF).contains(&first) && offset + 1 < u16s.len() {
        let second = u16s[offset + 1];
        if (0xDC00..=0xDFFF).contains(&second) {
            let cp = 0x10000 + (((first as u32 - 0xD800) << 10) | (second as u32 - 0xDC00));
            return (cp, 2);
        }
    }
    (first as u32, 1)
}

#[inline]
pub fn phrase_length_score(length: usize) -> i64 {
    let l = length as i64;
    let linear = l.min(SATURATED_LENGTH_CHARS);
    let tail = (l - SATURATED_LENGTH_CHARS).max(0);
    l * l * LENGTH_SCORE_FACTOR + linear * LONG_PHRASE_SCORE_FACTOR + tail * 5
}

pub fn is_quick_dictionary_cjk(cp: u32) -> bool {
    is_cjk(cp)
}

pub fn is_definition_like_quick_dictionary_target(value: &str) -> bool {
    let normalized = value.to_lowercase();
    const MARKERS: [&str; 5] = [
        "triết gia",
        "người sáng lập",
        "nghĩa đen",
        "còn gọi",
        "tức là",
    ];
    if MARKERS.iter().any(|m| normalized.contains(m)) {
        return true;
    }
    value.encode_utf16().count() > 32
        && (value.contains([',', ';', ':', '\u{FF0C}']) || normalized.contains(" - "))
}

pub fn quick_dictionary_target_score(value: &str) -> i32 {
    let len_u16 = value.encode_utf16().count();
    let mut score = (len_u16 as i32).min(40);
    let mut cjk_count = 0i32;
    let mut latin_letter_count = 0i32;
    let mut letter_count = 0i32;
    let mut has_replacement_char = false;
    let mut has_whitespace = false;
    let mut has_meta_sep = false;

    for ch in value.chars() {
        let cp = ch as u32;
        if is_quick_dictionary_cjk(cp) {
            cjk_count += 1;
        } else if cp == 0xFFFD {
            has_replacement_char = true;
        } else if ch.is_alphabetic() {
            letter_count += 1;
            if ch.is_ascii_alphabetic() {
                latin_letter_count += 1;
            }
        }
        if ch.is_whitespace() {
            has_whitespace = true;
        }
        if matches!(ch, '=' | '|' | '\u{FF5C}') {
            has_meta_sep = true;
        }
    }

    if letter_count > 0 {
        score += 8;
    }
    if latin_letter_count > 0 {
        score += 20;
    }
    if has_whitespace {
        score += 4;
    }
    if has_meta_sep {
        score -= 25;
    }
    if is_definition_like_quick_dictionary_target(value) {
        score -= 80;
    }
    if cjk_count > 0 {
        score -= 60 + cjk_count * 5;
    }
    if has_replacement_char {
        score -= 80;
    }
    if len_u16 == 1 && letter_count == 1 {
        score -= 3;
    }
    score
}

/// Zero-copy fast path when the raw UTF-8 target needs no trimming or splitting.
pub fn clean_quick_dictionary_target_cow(value: &str) -> Cow<'_, str> {
    if !value.is_empty()
        && !value.starts_with(char::is_whitespace)
        && !value.ends_with(char::is_whitespace)
        && !value.contains(['\t', '/', '\u{FF0F}', '|', '\u{FF5C}', '='])
        && !value.contains("//")
    {
        return Cow::Borrowed(value);
    }
    Cow::Owned(clean_quick_dictionary_target(value))
}

pub fn clean_quick_dictionary_target(value: &str) -> String {
    let before_tab = value.split('\t').next().unwrap_or("");
    let before_comment = before_tab.split("//").next().unwrap_or("");
    let trimmed = before_comment.trim();
    if trimmed.is_empty() || trimmed.contains("://") {
        return trimmed.to_string();
    }
    let mut candidates: Vec<String> = Vec::new();
    for segment in trimmed.split(['/', '\u{FF0F}', '|', '\u{FF5C}']) {
        let seg_trim = segment.trim();
        let eq_parts: Vec<&str> = seg_trim
            .split('=')
            .map(|p| p.trim())
            .filter(|p| !p.is_empty())
            .collect();
        if eq_parts.len() <= 1 {
            if !seg_trim.is_empty() {
                candidates.push(seg_trim.to_string());
            }
        } else {
            for part in eq_parts.into_iter().rev() {
                candidates.push(part.to_string());
            }
        }
    }
    if candidates.is_empty() {
        return String::new();
    }
    if let Some(best) = candidates
        .iter()
        .find(|t| !is_definition_like_quick_dictionary_target(t) && !has_any_cjk_str(t))
    {
        return best.clone();
    }
    if let Some(best) = candidates
        .iter()
        .find(|t| !is_definition_like_quick_dictionary_target(t))
    {
        return best.clone();
    }
    candidates.into_iter().next().unwrap_or_default()
}

pub fn is_better_term_match(candidate: &TermMatch<'_>, current: &TermMatch<'_>) -> bool {
    let cand_empty = candidate.target.is_empty();
    let curr_empty = current.target.is_empty();
    if cand_empty != curr_empty {
        return cand_empty;
    }
    if candidate.project_owned != current.project_owned {
        return candidate.project_owned;
    }
    let cand_len = candidate.end_exclusive - candidate.start;
    let curr_len = current.end_exclusive - current.start;
    if cand_len != curr_len {
        return cand_len > curr_len;
    }
    if candidate.source_quality != current.source_quality {
        return candidate.source_quality.rank() > current.source_quality.rank();
    }
    if candidate.dict_type != current.dict_type {
        return candidate.dict_type.rank() > current.dict_type.rank();
    }
    if candidate.target_score != current.target_score {
        return candidate.target_score > current.target_score;
    }
    candidate.source_priority < current.source_priority
}

pub fn append_word(out: &mut String, word: &str) {
    let trimmed = word.trim();
    if trimmed.is_empty() {
        return;
    }
    let prev = out.chars().next_back();
    let before_prev = if prev.is_some() {
        let mut iter = out.chars().rev();
        iter.next();
        iter.next()
    } else {
        None
    };
    if let Some(next_ch) = trimmed.chars().next() {
        if needs_word_separator(prev, next_ch, before_prev) {
            out.push(' ');
        }
    }
    out.push_str(trimmed);
}

pub fn append_literal_run(out: &mut String, run: &str) {
    if run.is_empty() {
        return;
    }
    let prev = out.chars().next_back();
    let before_prev = if prev.is_some() {
        let mut iter = out.chars().rev();
        iter.next();
        iter.next()
    } else {
        None
    };
    if let Some(next_ch) = run.chars().next() {
        if !next_ch.is_whitespace() && needs_word_separator(prev, next_ch, before_prev) {
            out.push(' ');
        }
    }
    out.push_str(run);
}

#[inline]
fn is_inline_terminator(ch: char) -> bool {
    matches!(
        ch,
        ',' | '.'
            | ';'
            | ':'
            | '!'
            | '?'
            | '|'
            | '+'
            | '…'
            | '，'
            | '。'
            | '；'
            | '：'
            | '！'
            | '？'
            | '·'
            | '•'
            | '、'
            | '~'
            | '～'
    )
}

#[inline]
pub fn is_sentence_terminator(ch: char) -> bool {
    matches!(ch, '.' | '!' | '?' | '…' | '。' | '！' | '？' | '\n' | '\r')
}

#[inline]
fn is_closing_punct(ch: char) -> bool {
    matches!(
        ch,
        '”' | '’' | '」' | '』' | ')' | '）' | ']' | '】' | '}' | '>' | '»' | '》' | '〉' | '›'
    )
}

#[inline]
fn is_opening_punct(ch: char) -> bool {
    matches!(
        ch,
        '“' | '‘' | '「' | '『' | '(' | '（' | '[' | '【' | '{' | '<' | '«' | '《' | '〈' | '‹'
    )
}

#[inline]
fn is_dialogue_dash(ch: char) -> bool {
    matches!(ch, '-' | '—' | '–')
}

#[inline]
fn is_word_char(ch: char) -> bool {
    ch.is_alphanumeric() || (0x3400..=0x9FFF).contains(&(ch as u32))
}

pub fn needs_word_separator(prev: Option<char>, next: char, before_prev: Option<char>) -> bool {
    let Some(previous) = prev else {
        return false;
    };
    if previous == '\n' || previous == '\r' || previous.is_whitespace() {
        return false;
    }
    if next == '\n' || next == '\r' || next.is_whitespace() {
        return false;
    }
    let prev_is_word = is_word_char(previous);
    let next_is_word = is_word_char(next);

    if prev_is_word && next_is_word {
        return true;
    }
    if (is_inline_terminator(previous) || is_sentence_terminator(previous)) && next_is_word {
        return true;
    }
    if is_closing_punct(previous) && next_is_word {
        return true;
    }
    if prev_is_word && is_opening_punct(next) {
        return true;
    }
    if (is_inline_terminator(previous)
        || is_sentence_terminator(previous)
        || is_closing_punct(previous))
        && is_opening_punct(next)
    {
        return true;
    }
    if is_dialogue_dash(previous) && next_is_word {
        return true;
    }
    if prev_is_word && is_dialogue_dash(next) {
        return true;
    }
    if previous == '"' || previous == '\'' {
        if next_is_word {
            if let Some(bp) = before_prev {
                if is_word_char(bp)
                    || is_inline_terminator(bp)
                    || is_sentence_terminator(bp)
                    || is_closing_punct(bp)
                {
                    return true;
                }
            }
        }
    }
    if (next == '"' || next == '\'')
        && (prev_is_word
            || is_inline_terminator(previous)
            || is_sentence_terminator(previous)
            || is_closing_punct(previous))
    {
        return true;
    }
    false
}

pub fn is_protected_clean_term(s: &str) -> bool {
    matches!(
        s,
        "第" | "章"
            | "节"
            | "回"
            | "卷"
            | "篇"
            | "零"
            | "一"
            | "二"
            | "三"
            | "四"
            | "五"
            | "六"
            | "七"
            | "八"
            | "九"
            | "十"
            | "的"
            | "了"
            | "着"
            | "在"
            | "被"
            | "把"
            | "将"
            | "和"
            | "或"
            | "个"
            | "几"
            | "从"
            | "到"
            | "间"
            | "边"
            | "旁"
            | "前"
            | "后"
            | "上"
            | "下"
            | "里"
            | "外"
            | "中"
            | "内"
            | "这"
            | "那"
            | "我"
            | "你"
            | "他"
            | "她"
            | "它"
            | "们"
            | "谁"
            | "甚"
            | "么"
            | "是"
            | "不"
            | "有"
            | "无"
            | "没"
            | "非"
            | "微"
            | "很"
            | "太"
            | "极"
            | "说"
            | "道"
            | "看"
            | "见"
            | "听"
            | "闻"
            | "走"
            | "去"
            | "来"
            | "出"
            | "入"
            | "床"
            | "门"
            | "窗"
    )
}

pub fn is_punctuation_or_break_u16(u: u16) -> bool {
    matches!(
        u,
        0x3002 // 。
        | 0xFF0C // ，
        | 0x3001 // 、
        | 0xFF1A // ：
        | 0xFF1B // ；
        | 0xFF01 // ！
        | 0xFF1F // ？
        | 0x000A // \n
        | 0x000D // \r
        | 0x002E // .
        | 0x002C // ,
        | 0x0021 // !
        | 0x003F // ?
        | 0x003B // ;
        | 0x003A // :
        | 0x201C // “
        | 0x201D // ”
        | 0x2018 // ‘
        | 0x2019 // ’
        | 0x0022 // "
        | 0x0027 // '
        | 0x0028 // (
        | 0x0029 // )
        | 0xFF08 // （
        | 0xFF09 // ）
        | 0x300A // 《
        | 0x300B // 》
        | 0x3008 // 〈
        | 0x3009 // 〉
        | 0x3010 // 【
        | 0x3011 // 】
        | 0x2014 // —
        | 0x2026 // …
    )
}



/// Paired UTF-8 string and UTF-16 code-unit representation with O(1) bidirectional offset mapping.
pub struct Utf16Text<'a> {
    pub utf8: &'a str,
    pub u16s: Vec<u16>,
    u16_to_byte: Vec<usize>,
    byte_to_u16: Vec<usize>,
}

impl<'a> Utf16Text<'a> {
    pub fn new(utf8: &'a str) -> Self {
        let mut u16s = Vec::with_capacity(utf8.len());
        let mut u16_to_byte = Vec::with_capacity(utf8.len() + 1);
        let mut byte_to_u16 = vec![0usize; utf8.len() + 1];

        for (b_idx, ch) in utf8.char_indices() {
            let u16_idx = u16s.len();
            byte_to_u16[b_idx] = u16_idx;
            let mut tmp = [0u16; 2];
            let encoded = ch.encode_utf16(&mut tmp);
            for (k, &cu) in encoded.iter().enumerate() {
                u16s.push(cu);
                // Map start of first code unit to byte start; trail surrogate also points cleanly.
                u16_to_byte.push(b_idx + if k > 0 { 0 } else { 0 });
            }
        }
        let end_u16 = u16s.len();
        u16_to_byte.push(utf8.len());
        byte_to_u16[utf8.len()] = end_u16;

        Self {
            utf8,
            u16s,
            u16_to_byte,
            byte_to_u16,
        }
    }

    #[inline]
    pub fn u16_len(&self) -> usize {
        self.u16s.len()
    }

    #[inline]
    pub fn byte_of_u16(&self, u16_off: usize) -> usize {
        self.u16_to_byte[u16_off.min(self.u16s.len())]
    }

    #[inline]
    pub fn u16_of_byte(&self, byte_off: usize) -> usize {
        self.byte_to_u16[byte_off.min(self.utf8.len())]
    }

    #[inline]
    pub fn slice_u16(&self, u16_start: usize, u16_end: usize) -> &'a str {
        let b_start = self.byte_of_u16(u16_start);
        let b_end = self.byte_of_u16(u16_end);
        &self.utf8[b_start..b_end]
    }
}
