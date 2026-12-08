//! Markup protection (`TranslationTextTokenizer`), `StatefulSentenceCapitalizer`,
//! full-chapter `translate_chapter` & UTF-16 flat-segment `translate_chapter_mapped`.

use regex::Regex;
use std::collections::HashMap;
use std::sync::OnceLock;

use crate::lexical_dp::{translate_protected, translate_protected_mapped, LocalMappedText};
use crate::normalize::{normalize_raw_chinese_source, parse_and_format_chapter_heading};
use crate::overlay_trie::{ProjectOverlay, QtPack};
use crate::post_polish::{
    capitalize_sentence_starts, dedupe_repeated_headings, post_process_full_text,
};
use crate::types::{append_word, has_any_cjk_str, is_cjk, is_sentence_terminator, QtMappedOutput};

pub const FLAG_SKIP_NORMALIZE: i32 = 1;

enum LayoutToken<'a> {
    Paragraph(&'a str),
    Whitespace(&'a str),
    Protected(&'a str, usize),
    Text(&'a str),
}

fn protected_pattern() -> &'static Regex {
    static PROTECTED_RE: OnceLock<Regex> = OnceLock::new();
    PROTECTED_RE.get_or_init(|| {
        Regex::new(
            r"(?i)<[^>]{1,2048}>|https?://[^\s<>]+|\{\{[^{}]{1,2048}\}\}|\$\{[^{}]{1,2048}\}|%(?:\d+\$)?[a-zA-Z]|\{[A-Za-z_][A-Za-z0-9_.-]{0,255}\}",
        )
        .expect("valid protected markup regex")
    })
}

fn tokenize_layout(value: &str) -> Vec<LayoutToken<'_>> {
    if value.is_empty() {
        return Vec::new();
    }
    let mut tokens = Vec::new();
    let mut cursor = 0usize;
    let mut occurrence = 0usize;

    for m in protected_pattern().find_iter(value) {
        if m.start() > cursor {
            tokenize_plain(&value[cursor..m.start()], &mut tokens);
        }
        tokens.push(LayoutToken::Protected(m.as_str(), occurrence));
        occurrence += 1;
        cursor = m.end();
    }
    if cursor < value.len() {
        tokenize_plain(&value[cursor..], &mut tokens);
    }
    tokens
}

fn tokenize_plain<'a>(value: &'a str, out: &mut Vec<LayoutToken<'a>>) {
    let mut indices = value.char_indices().peekable();
    let mut start = 0usize;
    while let Some(&(b, first_ch)) = indices.peek() {
        start = b;
        let is_ws = first_ch.is_whitespace();
        let mut has_para_break = is_para_boundary(first_ch);
        indices.next();
        let mut end = value.len();
        while let Some(&(nb, nch)) = indices.peek() {
            if nch.is_whitespace() != is_ws {
                end = nb;
                break;
            }
            if is_ws && is_para_boundary(nch) {
                has_para_break = true;
            }
            indices.next();
        }
        let slice = &value[start..end];
        if !is_ws {
            out.push(LayoutToken::Text(slice));
        } else if has_para_break {
            out.push(LayoutToken::Paragraph(slice));
        } else {
            out.push(LayoutToken::Whitespace(slice));
        }
    }
    let _ = start;
}

#[inline]
fn is_para_boundary(ch: char) -> bool {
    matches!(ch, '\n' | '\r' | '\u{2028}' | '\u{2029}')
}

fn placeholder_marker(index: usize) -> String {
    format!("\u{E600}QT{index:05}\u{E601}")
}

fn restore_protected(value: &str, protected_raws: &[&str]) -> String {
    if protected_raws.is_empty() || !value.contains("\u{E600}QT") {
        return value.to_string();
    }
    let mut out = String::with_capacity(value.len());
    let bytes = value.as_bytes();
    let prefix = "\u{E600}QT";
    let suffix = '\u{E601}';
    let min_marker_bytes = prefix.len() + 5 + suffix.len_utf8();

    let mut offset = 0usize;
    while offset < bytes.len() {
        if offset + min_marker_bytes <= bytes.len() && value[offset..].starts_with(prefix) {
            let digits_start = offset + prefix.len();
            let digits_end = digits_start + 5;
            if value[digits_end..].starts_with(suffix) {
                if let Ok(token_idx) = value[digits_start..digits_end].parse::<usize>() {
                    if let Some(&raw) = protected_raws.get(token_idx) {
                        out.push_str(raw);
                        offset = digits_end + suffix.len_utf8();
                        continue;
                    }
                }
            }
        }
        let ch = value[offset..].chars().next().unwrap();
        out.push(ch);
        offset += ch.len_utf8();
    }
    out
}

pub fn translate_chapter(
    pack: &QtPack,
    overlay: &ProjectOverlay,
    raw_text: &str,
    flags: i32,
) -> String {
    if raw_text.is_empty() {
        return String::new();
    }
    let safe_text = if (flags & FLAG_SKIP_NORMALIZE) != 0 {
        raw_text.to_string()
    } else {
        normalize_raw_chinese_source(raw_text)
    };
    if !has_any_cjk_str(&safe_text) {
        return safe_text;
    }

    let layout = tokenize_layout(&safe_text);
    let mut protected_raws = Vec::new();
    let mut translated_cache: HashMap<&str, String> = HashMap::new();

    for token in &layout {
        match token {
            LayoutToken::Protected(raw, _) => protected_raws.push(*raw),
            LayoutToken::Text(raw) => {
                if !has_any_cjk_str(raw) || translated_cache.contains_key(*raw) {
                    continue;
                }
                let tr = parse_and_format_chapter_heading(raw, |body| {
                    translate_protected(body, pack, overlay)
                })
                .unwrap_or_else(|| translate_protected(raw, pack, overlay));
                translated_cache.insert(*raw, tr);
            }
            _ => {}
        }
    }

    let mut joined = String::with_capacity(safe_text.len() * 2);
    for token in &layout {
        match token {
            LayoutToken::Text(raw) => {
                if let Some(tr) = translated_cache.get(*raw) {
                    joined.push_str(tr);
                } else {
                    joined.push_str(raw);
                }
            }
            LayoutToken::Protected(_, idx) => {
                joined.push_str(&placeholder_marker(*idx));
            }
            LayoutToken::Paragraph(raw) | LayoutToken::Whitespace(raw) => {
                joined.push_str(raw);
            }
        }
    }

    let full_post = post_process_full_text(&joined, pack, overlay);
    let capitalized = capitalize_sentence_starts(&full_post);
    let cleaned_headings = dedupe_repeated_headings(&capitalized);
    restore_protected(cleaned_headings.as_ref(), &protected_raws)
}

struct StatefulCapitalizer {
    capitalize_next: bool,
}

impl StatefulCapitalizer {
    fn new() -> Self {
        Self {
            capitalize_next: true,
        }
    }

    fn append_protected(&mut self, value: &str, out: &mut String, out_u16_len: &mut usize) {
        out.push_str(value);
        *out_u16_len += value.encode_utf16().count();
    }

    fn append(&mut self, value: &str, out: &mut String, out_u16_len: &mut usize) {
        for ch in value.chars() {
            if self.capitalize_next && ch.is_alphabetic() {
                for up in ch.to_uppercase() {
                    out.push(up);
                    *out_u16_len += up.len_utf16();
                }
                self.capitalize_next = false;
            } else {
                out.push(ch);
                *out_u16_len += ch.len_utf16();
                if ch.is_alphanumeric() {
                    self.capitalize_next = false;
                }
            }
            if is_sentence_terminator(ch) {
                self.capitalize_next = true;
            }
        }
    }
}

pub fn translate_chapter_mapped(
    pack: &QtPack,
    overlay: &ProjectOverlay,
    raw_text: &str,
    flags: i32,
) -> QtMappedOutput {
    if raw_text.is_empty() {
        return QtMappedOutput {
            text: String::new(),
            flat_segments: Vec::new(),
        };
    }
    let safe_text = if (flags & FLAG_SKIP_NORMALIZE) != 0 {
        raw_text.to_string()
    } else {
        normalize_raw_chinese_source(raw_text)
    };
    let safe_u16_len = safe_text.encode_utf16().count();
    if !has_any_cjk_str(&safe_text) {
        let flat = vec![
            0,
            safe_u16_len as i32,
            0,
            safe_u16_len as i32,
            1.0f32.to_bits() as i32,
            1,
        ];
        return QtMappedOutput {
            text: safe_text,
            flat_segments: flat,
        };
    }

    let layout = tokenize_layout(&safe_text);
    let mut mapped_cache: HashMap<&str, LocalMappedText> = HashMap::new();
    for token in &layout {
        if let LayoutToken::Text(raw) = token {
            if has_any_cjk_str(raw) && !mapped_cache.contains_key(*raw) {
                mapped_cache.insert(*raw, translate_protected_mapped(raw, pack, overlay));
            }
        }
    }

    let mut output = String::with_capacity(safe_text.len() * 2);
    let mut output_u16_len = 0usize;
    let mut flat_segments: Vec<i32> = Vec::with_capacity(layout.len() * 12);
    let mut capitalizer = StatefulCapitalizer::new();
    let mut source_offset = 0usize;

    for token in &layout {
        let display_offset = output_u16_len;
        match token {
            LayoutToken::Text(raw) => {
                let raw_u16 = raw.encode_utf16().count();
                if let Some(mapped) = mapped_cache.get(*raw) {
                    capitalizer.append(&mapped.text, &mut output, &mut output_u16_len);
                    for seg in &mapped.segments {
                        flat_segments.push((seg.source_start + source_offset) as i32);
                        flat_segments.push((seg.source_end + source_offset) as i32);
                        flat_segments.push((seg.display_start + display_offset) as i32);
                        flat_segments.push((seg.display_end + display_offset) as i32);
                        flat_segments.push(seg.confidence.to_bits() as i32);
                        flat_segments.push(if seg.exact_character_mapping { 1 } else { 0 });
                    }
                } else {
                    capitalizer.append(raw, &mut output, &mut output_u16_len);
                    flat_segments.push(source_offset as i32);
                    flat_segments.push((source_offset + raw_u16) as i32);
                    flat_segments.push(display_offset as i32);
                    flat_segments.push((display_offset + raw_u16) as i32);
                    flat_segments.push(1.0f32.to_bits() as i32);
                    flat_segments.push(1);
                }
                source_offset += raw_u16;
            }
            LayoutToken::Protected(raw, _) => {
                let raw_u16 = raw.encode_utf16().count();
                capitalizer.append_protected(raw, &mut output, &mut output_u16_len);
                flat_segments.push(source_offset as i32);
                flat_segments.push((source_offset + raw_u16) as i32);
                flat_segments.push(display_offset as i32);
                flat_segments.push((display_offset + raw_u16) as i32);
                flat_segments.push(1.0f32.to_bits() as i32);
                flat_segments.push(1);
                source_offset += raw_u16;
            }
            LayoutToken::Paragraph(raw) | LayoutToken::Whitespace(raw) => {
                let raw_u16 = raw.encode_utf16().count();
                capitalizer.append(raw, &mut output, &mut output_u16_len);
                flat_segments.push(source_offset as i32);
                flat_segments.push((source_offset + raw_u16) as i32);
                flat_segments.push(display_offset as i32);
                flat_segments.push((display_offset + raw_u16) as i32);
                flat_segments.push(1.0f32.to_bits() as i32);
                flat_segments.push(1);
                source_offset += raw_u16;
            }
        }
    }

    QtMappedOutput {
        text: output,
        flat_segments,
    }
}

pub fn han_viet(pack: &QtPack, overlay: &ProjectOverlay, raw_text: &str) -> String {
    if raw_text.is_empty() {
        return String::new();
    }
    let layout = tokenize_layout(raw_text);
    let mut protected_raws = Vec::new();
    let mut out = String::with_capacity(raw_text.len() * 2);
    for token in &layout {
        match token {
            LayoutToken::Text(raw) => {
                for ch in raw.chars() {
                    let cp = ch as u32;
                    let reading = overlay
                        .custom_phonetics
                        .get(&cp)
                        .map(|s| s.as_str())
                        .or_else(|| pack.phonetic_for_cp(cp));
                    if let (Some(r), true) = (reading, is_cjk(cp)) {
                        append_word(&mut out, r);
                    } else {
                        out.push(ch);
                    }
                }
            }
            LayoutToken::Protected(raw, _) => {
                let idx = protected_raws.len();
                protected_raws.push(*raw);
                out.push_str(&placeholder_marker(idx));
            }
            LayoutToken::Paragraph(raw) | LayoutToken::Whitespace(raw) => {
                out.push_str(raw);
            }
        }
    }
    let capitalized = capitalize_sentence_starts(&out);
    restore_protected(&capitalized, &protected_raws)
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::overlay_trie::{ProjectOverlay, QtPack};

    #[test]
    fn mapped_utf16_handles_surrogates_and_protected_markup() {
        let pack = QtPack::from_parts(None, "P\t他\ttha\nP\t笑\ttiếu\n");
        let overlay = ProjectOverlay::compile(
            &pack,
            "苏晓\tTô Hiểu\tNAME\n冷冽\tlạnh lẽo\tVIETPHRASE\n目光\tánh mắt\tVIETPHRASE\n",
            "",
        );
        // Include a 4-byte supplementary emoji / CJK Ext-B surrogate pair (😀 is U+1F600 = 2 UTF-16 code units)
        let input = "😀苏晓的<br/>冷冽的目光";
        let mapped = translate_chapter_mapped(&pack, &overlay, input, 0);
        assert!(mapped.text.contains("Tô Hiểu"), "got: {}", mapped.text);
        assert!(mapped.text.contains("<br/>"), "got: {}", mapped.text);
        assert!(mapped.text.contains("ánh mắt lạnh lẽo"), "got: {}", mapped.text);
        assert_eq!(mapped.flat_segments.len() % 6, 0);

        let src_u16_len = input.encode_utf16().count() as i32;
        let dsp_u16_len = mapped.text.encode_utf16().count() as i32;
        for chunk in mapped.flat_segments.chunks_exact(6) {
            assert!(chunk[0] >= 0 && chunk[0] <= chunk[1] && chunk[1] <= src_u16_len);
            assert!(chunk[2] >= 0 && chunk[2] <= chunk[3] && chunk[3] <= dsp_u16_len);
        }
    }
}
