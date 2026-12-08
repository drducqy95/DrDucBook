//! Lexical FMM + Candidate Scoring DP (`translate_protected` / `translate_protected_mapped`)
//! operating purely in UTF-16 `Char` coordinate space (`ERR_0057` immunity).

use std::collections::HashMap;

use crate::luat_nhan::{
    best_grammar_match, best_structured_match, best_template_match, indexed_templates_at,
    leading_slot_templates_at, may_start_structured, StructuredMatch,
};
use crate::overlay_trie::{ProjectOverlay, QtPack};
use crate::types::{
    append_literal_run, append_word, code_point_at_u16, decode_u16_slice, is_better_term_match,
    is_cjk, is_punctuation_or_break_u16, needs_word_separator, phrase_length_score, CandidateKind,
    DisplaySegmentU16, QuickDictType, TermMatch, Utf16Text, CATALOG_NAME_SOURCE_QUALITY_BONUS,
    CORRECTION_LENGTH_SCORE_FACTOR, CORRECTION_SOURCE_QUALITY_BONUS, DEFINITION_TARGET_SCORE_PENALTY,
    FALLBACK_SCORE, GRAMMAR_SCORE_BONUS, IGNORE_SCORE_BONUS,
    LATEST_CORRECTION_LENGTH_SCORE_FACTOR, LATEST_CORRECTION_SOURCE_QUALITY_BONUS,
    LEGACY_SOURCE_QUALITY_PENALTY, MAX_QT2025_CORRECTION_LOOKBACK, MAX_QT2025_STRUCTURED_LOOKBACK,
    PHONETIC_FALLBACK_PENALTY, PROJECT_TEMPLATE_PRIORITY, PROJECT_TERM_SPLIT_PENALTY,
    QT2025_RUNTIME_SCORE_BONUS, QUICK_DICTIONARY_IGNORE_TARGET, REVIEWED_SOURCE_QUALITY_BONUS,
    REVIEWED_TEMPLATE_PRIORITY, SINGLE_CHAR_FUNCTION_SPLIT_PENALTY, SINGLE_CHAR_LEXICAL_SPLIT_PENALTY,
    SYNTHETIC_SOURCE_QUALITY_PENALTY, TARGET_QUALITY_SCORE_FACTOR, TEMPLATE_SCORE_BONUS,
    TRANSLATION_FRAGMENT_PENALTY, TRUSTED_GRAMMAR_PRIORITY,
};

#[derive(Debug, Clone)]
pub struct TranslationCandidate {
    pub end_exclusive: usize,
    pub translation: String,
    pub priority: i32,
    pub score: i64,
    pub kind: CandidateKind,
}

#[derive(Debug, Clone)]
pub struct LocalMappedText {
    pub text: String,
    pub segments: Vec<DisplaySegmentU16>,
    pub source_length_u16: usize,
}

pub struct RuntimeMatchIndex<'a> {
    u16_len: usize,
    project_matches: Vec<Vec<TermMatch<'a>>>,
    merged_matches: Vec<Vec<TermMatch<'a>>>,
    project_span_start: Vec<i32>,
    project_span_end: Vec<i32>,
    slot_cache: HashMap<(usize, u16), Vec<TermMatch<'a>>>,
    grammar_phrase_cache: Vec<Option<Option<TermMatch<'a>>>>,
}

impl<'a> RuntimeMatchIndex<'a> {
    pub fn build(
        text: &Utf16Text<'_>,
        pack: &'a QtPack,
        overlay: &'a ProjectOverlay,
    ) -> Self {
        let len = text.u16_len();
        let mut project_matches: Vec<Vec<TermMatch<'a>>> = vec![Vec::new(); len];
        let mut merged_matches: Vec<Vec<TermMatch<'a>>> = vec![Vec::new(); len];
        let mut project_span_start = vec![-1i32; len];
        let mut project_span_end = vec![-1i32; len];

        let mut base_buf: Vec<TermMatch<'a>> = Vec::with_capacity(8);
        let mut hash_scratch: Vec<i32> = Vec::with_capacity(32);

        for offset in 0..len {
            if !overlay.trie.is_empty() {
                overlay
                    .trie
                    .all_matches_at_u16(&text.u16s, offset, &mut project_matches[offset]);
            }
            for pm in &project_matches[offset] {
                let plen = (pm.end_exclusive - pm.start) as i32;
                if pm.project_owned && plen > 1 && !pm.target.trim().is_empty() {
                    for idx in pm.start..pm.end_exclusive.min(len) {
                        let cur_len = project_span_end[idx] - project_span_start[idx];
                        if cur_len < plen {
                            project_span_start[idx] = pm.start as i32;
                            project_span_end[idx] = pm.end_exclusive as i32;
                        }
                    }
                }
            }

            base_buf.clear();
            if let Some(ref base_dict) = pack.base_dict {
                base_dict.all_matches_at_u16(&text.u16s, offset, &mut hash_scratch, &mut base_buf);
            }

            if project_matches[offset].is_empty() && base_buf.is_empty() {
                continue;
            }

            let mut dedup: HashMap<(String, usize), TermMatch<'a>> = HashMap::new();
            let mut insert_match = |m: TermMatch<'a>| {
                let key = (m.source.trim().to_lowercase(), m.end_exclusive);
                match dedup.get(&key) {
                    Some(cur) if !is_better_term_match(&m, cur) => {}
                    _ => {
                        dedup.insert(key, m);
                    }
                }
            };
            for pm in &project_matches[offset] {
                insert_match(pm.clone());
            }
            for bm in base_buf.drain(..) {
                insert_match(bm);
            }
            let mut list: Vec<TermMatch<'a>> = dedup.into_values().collect();
            list.sort_by(|a, b| {
                if is_better_term_match(a, b) {
                    std::cmp::Ordering::Less
                } else if is_better_term_match(b, a) {
                    std::cmp::Ordering::Greater
                } else {
                    std::cmp::Ordering::Equal
                }
            });
            merged_matches[offset] = list;
        }

        Self {
            u16_len: len,
            project_matches,
            merged_matches,
            project_span_start,
            project_span_end,
            slot_cache: HashMap::new(),
            grammar_phrase_cache: vec![None; len],
        }
    }

    #[inline]
    pub fn terms_at(&self, offset: usize) -> &[TermMatch<'a>] {
        if offset < self.u16_len {
            &self.merged_matches[offset]
        } else {
            &[]
        }
    }

    #[inline]
    pub fn project_terms_at(&self, offset: usize) -> &[TermMatch<'a>] {
        if offset < self.u16_len {
            &self.project_matches[offset]
        } else {
            &[]
        }
    }

    pub fn qt2025_name_target(&self, start: usize, end_exclusive: usize) -> Option<String> {
        self.terms_at(start)
            .iter()
            .find(|m| {
                m.end_exclusive == end_exclusive
                    && !m.target.trim().is_empty()
                    && matches!(m.dict_type, QuickDictType::Name | QuickDictType::Pronoun)
            })
            .map(|m| m.target.to_string())
    }

    pub fn has_qt2025_name(&self, start: usize) -> bool {
        self.terms_at(start).iter().any(|m| {
            !m.target.trim().is_empty()
                && matches!(m.dict_type, QuickDictType::Name | QuickDictType::Pronoun)
        })
    }

    #[inline]
    pub fn is_inside_project_term(&self, offset: usize) -> bool {
        if offset >= self.u16_len {
            return false;
        }
        let s = self.project_span_start[offset];
        let e = self.project_span_end[offset];
        s >= 0 && (s as usize) < offset && offset < (e as usize)
    }

    #[inline]
    pub fn splits_project_term(&self, start: usize, end_exclusive: usize) -> bool {
        self.is_inside_project_term(start) || self.is_inside_project_term(end_exclusive)
    }

    #[inline]
    pub fn conflicts_with_project_term(&self, start: usize, end_exclusive: usize) -> bool {
        if start >= self.u16_len || end_exclusive <= start {
            return false;
        }
        for idx in start..end_exclusive.min(self.u16_len) {
            let ps = self.project_span_start[idx];
            let pe = self.project_span_end[idx];
            if ps >= 0 && (ps as usize != start || pe as usize != end_exclusive) {
                return true;
            }
        }
        false
    }

    #[inline]
    fn is_usable_correction(&self, m: &TermMatch<'_>) -> bool {
        !m.project_owned
            && m.source_quality.is_correction()
            && !m.target.trim().is_empty()
            && !self.conflicts_with_project_term(m.start, m.end_exclusive)
    }

    fn has_covering_correction(&self, offset: usize, required_end: usize) -> bool {
        let first_start = offset.saturating_sub(MAX_QT2025_CORRECTION_LOOKBACK);
        for start in first_start..=offset {
            if self
                .terms_at(start)
                .iter()
                .any(|m| self.is_usable_correction(m) && m.end_exclusive >= required_end)
            {
                return true;
            }
        }
        false
    }

    fn has_starting_correction_override(&self, start: usize, required_end: usize) -> bool {
        self.terms_at(start)
            .iter()
            .any(|m| self.is_usable_correction(m) && m.end_exclusive >= required_end)
    }

    fn has_correction_override(&self, start: usize, required_end: usize) -> bool {
        if self.has_starting_correction_override(start, required_end) {
            return true;
        }
        for off in (start + 1)..required_end {
            if self.terms_at(off).iter().any(|m| {
                m.source_quality == crate::types::TermSourceQuality::LatestCorrection
                    && m.end_exclusive <= required_end
                    && self.is_usable_correction(m)
            }) {
                return true;
            }
        }
        false
    }

    pub fn slot_cached(&self, cursor: usize, mask: u16) -> Option<&Vec<TermMatch<'a>>> {
        self.slot_cache.get(&(cursor, mask))
    }

    pub fn store_slot_cache(&mut self, cursor: usize, mask: u16, list: Vec<TermMatch<'a>>) {
        self.slot_cache.insert((cursor, mask), list);
    }

    pub fn grammar_phrase_cached(&self, start: usize) -> Option<&Option<TermMatch<'a>>> {
        self.grammar_phrase_cache.get(start).and_then(|x| x.as_ref())
    }

    pub fn store_grammar_phrase(&mut self, start: usize, val: Option<TermMatch<'a>>) {
        if start < self.grammar_phrase_cache.len() {
            self.grammar_phrase_cache[start] = Some(val);
        }
    }
}

pub fn translate_protected(
    raw: &str,
    pack: &QtPack,
    overlay: &ProjectOverlay,
) -> String {
    if raw.is_empty() {
        return String::new();
    }
    let text = Utf16Text::new(raw);
    let mut matches = RuntimeMatchIndex::build(&text, pack, overlay);
    let mut output = String::with_capacity(raw.len() * 2);
    let mut offset = 0usize;
    let total_u16 = text.u16_len();

    while offset < total_u16 {
        let candidate = fmm_candidate_at(&text, offset, pack, overlay, &mut matches);
        let picked = match candidate {
            Some(c) if c.end_exclusive > offset => c,
            _ => fallback_candidate(&text, offset, pack, overlay),
        };
        if picked.kind == CandidateKind::Literal {
            append_literal_run(&mut output, &picked.translation);
        } else if picked.translation != QUICK_DICTIONARY_IGNORE_TARGET {
            append_word(&mut output, &picked.translation);
        }
        offset = picked.end_exclusive.max(offset + 1);
    }
    output
}

pub fn translate_protected_mapped(
    raw: &str,
    pack: &QtPack,
    overlay: &ProjectOverlay,
) -> LocalMappedText {
    if raw.is_empty() {
        return LocalMappedText {
            text: String::new(),
            segments: Vec::new(),
            source_length_u16: 0,
        };
    }
    let text = Utf16Text::new(raw);
    let mut matches = RuntimeMatchIndex::build(&text, pack, overlay);
    let mut output = String::with_capacity(raw.len() * 2);
    let mut output_u16_len = 0usize;
    let mut segments = Vec::new();
    let total_u16 = text.u16_len();
    let mut offset = 0usize;

    while offset < total_u16 {
        let candidate = fmm_candidate_at(&text, offset, pack, overlay, &mut matches);
        let picked = match candidate {
            Some(c) if c.end_exclusive > offset => c,
            _ => fallback_candidate(&text, offset, pack, overlay),
        };
        if picked.translation != QUICK_DICTIONARY_IGNORE_TARGET {
            let literal = picked.kind == CandidateKind::Literal;
            let rendered = if literal {
                picked.translation.as_str()
            } else {
                picked.translation.trim()
            };
            if !rendered.is_empty() && picked.end_exclusive > offset {
                let prev = output.chars().next_back();
                let before_prev = if prev.is_some() {
                    let mut it = output.chars().rev();
                    it.next();
                    it.next()
                } else {
                    None
                };
                if let Some(next_ch) = rendered.chars().next() {
                    let need_space = if literal {
                        !next_ch.is_whitespace() && needs_word_separator(prev, next_ch, before_prev)
                    } else {
                        needs_word_separator(prev, next_ch, before_prev)
                    };
                    if need_space {
                        output.push(' ');
                        output_u16_len += 1;
                    }
                }
                let display_start = output_u16_len;
                let rendered_u16 = rendered.encode_utf16().count();
                output.push_str(rendered);
                output_u16_len += rendered_u16;
                let source_slice = text.slice_u16(offset, picked.end_exclusive);
                segments.push(DisplaySegmentU16 {
                    source_start: offset,
                    source_end: picked.end_exclusive,
                    display_start,
                    display_end: output_u16_len,
                    confidence: 1.0,
                    exact_character_mapping: literal && source_slice == rendered,
                });
            }
        }
        offset = picked.end_exclusive.max(offset + 1);
    }

    LocalMappedText {
        text: output,
        segments,
        source_length_u16: total_u16,
    }
}

fn fmm_candidate_at<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    pack: &'a QtPack,
    overlay: &'a ProjectOverlay,
    matches: &mut RuntimeMatchIndex<'a>,
) -> Option<TranslationCandidate> {
    let candidates = translation_candidates_at(text, offset, pack, overlay, matches);
    candidates.into_iter().max_by(|a, b| {
        (a.end_exclusive - offset)
            .cmp(&(b.end_exclusive - offset))
            .then_with(|| a.priority.cmp(&b.priority))
            .then_with(|| a.score.cmp(&b.score))
    })
}

fn translation_candidates_at<'a>(
    text: &Utf16Text<'_>,
    offset: usize,
    pack: &'a QtPack,
    overlay: &'a ProjectOverlay,
    matches: &mut RuntimeMatchIndex<'a>,
) -> Vec<TranslationCandidate> {
    if offset >= text.u16_len() {
        return Vec::new();
    }
    let mut candidates = Vec::with_capacity(8);
    for m in matches.terms_at(offset) {
        if !m.project_owned && matches.conflicts_with_project_term(m.start, m.end_exclusive) {
            continue;
        }
        candidates.push(lexical_candidate(m));
    }

    let inside_project_term = matches.is_inside_project_term(offset);
    let has_project_terms = !matches.project_terms_at(offset).is_empty();

    let structured_match = if !inside_project_term && !has_project_terms && may_start_structured(text, offset) {
        best_structured_match(text, offset)
    } else {
        None
    };

    if !inside_project_term && !has_project_terms {
        if let Some(ref qt2025) = pack.qt2025_runtime {
            let has_name_at = matches.has_qt2025_name(offset);
            let runtime_match = qt2025.match_at(
                text,
                offset,
                |s, e| matches.qt2025_name_target(s, e),
                has_name_at,
                |key_u16| {
                    pack.base_dict
                        .as_ref()
                        .is_some_and(|d| d.contains_exact_u16(key_u16))
                },
            );
            if let Some(rt) = runtime_match {
                let covered_by_structured = structured_match
                    .as_ref()
                    .is_some_and(|sm| sm.end_exclusive >= rt.end_exclusive)
                    || (rt.kind == crate::qt2025_runtime::Qt2025MatchKind::NumberRule
                        && is_covered_by_earlier_structured_match(text, offset, rt.end_exclusive));
                if !covered_by_structured && !matches.has_covering_correction(offset, rt.end_exclusive)
                {
                    let len = rt.end_exclusive - offset;
                    candidates.push(TranslationCandidate {
                        end_exclusive: rt.end_exclusive,
                        translation: rt.translation,
                        priority: rt.priority,
                        score: phrase_length_score(len)
                            + rt.priority as i64 * 10
                            + QT2025_RUNTIME_SCORE_BONUS,
                        kind: CandidateKind::Lexical,
                    });
                }
            }
        }
    }

    if !inside_project_term && !has_project_terms {
        if let Some(ref structured) = structured_match {
            if !matches.has_starting_correction_override(offset, structured.end_exclusive) {
                candidates.push(TranslationCandidate {
                    end_exclusive: structured.end_exclusive,
                    translation: structured.translation.clone(),
                    priority: structured.priority,
                    score: structured.score_from(offset, GRAMMAR_SCORE_BONUS),
                    kind: CandidateKind::Lexical,
                });
            }
        }
    }

    if !inside_project_term {
        if let Some(grammar) = best_grammar_match(text, offset, matches) {
            let covered_by_base_lexical = matches.terms_at(offset).iter().any(|lex| {
                !lex.project_owned
                    && lex.source_quality != crate::types::TermSourceQuality::Legacy
                    && !lex.target.trim().is_empty()
                    && (lex.end_exclusive - offset) * 2 >= grammar.end_exclusive - offset
            });
            let covered_by_project_term = matches
                .project_terms_at(offset)
                .iter()
                .any(|pt| pt.end_exclusive >= grammar.end_exclusive);
            let is_person_exemption = grammar.is_person
                && !matches
                    .project_terms_at(offset)
                    .iter()
                    .any(|pt| pt.dict_type == QuickDictType::Name);
            if (!covered_by_project_term || is_person_exemption)
                && (!covered_by_base_lexical
                    || (grammar.priority >= TRUSTED_GRAMMAR_PRIORITY
                        && !matches.has_correction_override(offset, grammar.end_exclusive)))
            {
                candidates.push(TranslationCandidate {
                    end_exclusive: grammar.end_exclusive,
                    translation: grammar.translation.clone(),
                    priority: grammar.priority,
                    score: grammar.score_from(offset, GRAMMAR_SCORE_BONUS),
                    kind: CandidateKind::Lexical,
                });
            }
        }
    }

    let first_cu = text.u16s[offset];
    let is_punct = is_punctuation_or_break_u16(first_cu);
    let has_terms_at_offset = !matches.terms_at(offset).is_empty();
    let has_leading_slot = !inside_project_term
        && !is_punct
        && has_terms_at_offset
        && (!overlay.template_set.leading_slot_index.is_empty()
            || !pack.template_set.leading_slot_index.is_empty());

    let indexed_project = if is_punct {
        &[][..]
    } else {
        indexed_templates_at(&overlay.template_set, first_cu)
    };
    let indexed_pack = if is_punct {
        &[][..]
    } else {
        indexed_templates_at(&pack.template_set, first_cu)
    };
    let leading_templates = if has_leading_slot {
        leading_slot_templates_at(
            text,
            offset,
            matches,
            &overlay.template_set.leading_slot_index,
            &pack.template_set.leading_slot_index,
        )
    } else {
        Vec::new()
    };

    if !indexed_project.is_empty() || !indexed_pack.is_empty() || !leading_templates.is_empty() {
        if let Some(tpl) = best_template_match(
            text,
            offset,
            indexed_project,
            indexed_pack,
            &leading_templates,
            matches,
        ) {
            let covered_by_base_lexical = matches.terms_at(offset).iter().any(|lex| {
                !lex.project_owned
                    && lex.source_quality != crate::types::TermSourceQuality::Legacy
                    && !lex.target.trim().is_empty()
                    && (lex.end_exclusive - offset) * 2 >= tpl.end_exclusive - offset
            });
            let starting_project_end = matches
                .project_terms_at(offset)
                .iter()
                .map(|m| m.end_exclusive)
                .max();
            let replaces_starting_project =
                starting_project_end.is_some_and(|e| tpl.end_exclusive <= e);
            if (!replaces_starting_project || tpl.priority >= PROJECT_TEMPLATE_PRIORITY)
                && (!covered_by_base_lexical
                    || (tpl.priority >= TRUSTED_GRAMMAR_PRIORITY
                        && (tpl.priority >= REVIEWED_TEMPLATE_PRIORITY
                            || !matches.has_correction_override(offset, tpl.end_exclusive)))
                    || tpl.priority >= PROJECT_TEMPLATE_PRIORITY)
            {
                candidates.push(TranslationCandidate {
                    end_exclusive: tpl.end_exclusive,
                    translation: tpl.translation.clone(),
                    priority: tpl.priority,
                    score: tpl.score_from(offset, TEMPLATE_SCORE_BONUS),
                    kind: CandidateKind::Lexical,
                });
            }
        }
    }

    let mut fb = fallback_candidate(text, offset, pack, overlay);
    if matches.conflicts_with_project_term(offset, fb.end_exclusive) {
        fb.score += PROJECT_TERM_SPLIT_PENALTY;
    }
    candidates.push(fb);

    best_by_span_and_text(candidates)
}

fn best_by_span_and_text(candidates: Vec<TranslationCandidate>) -> Vec<TranslationCandidate> {
    let mut best: HashMap<(usize, String), TranslationCandidate> = HashMap::new();
    for cand in candidates {
        let key = (cand.end_exclusive, cand.translation.trim().to_lowercase());
        match best.get(&key) {
            Some(cur)
                if cur.priority > cand.priority
                    || (cur.priority == cand.priority && cur.score >= cand.score) => {}
            _ => {
                best.insert(key, cand);
            }
        }
    }
    best.into_values().collect()
}

fn is_covered_by_earlier_structured_match(
    text: &Utf16Text<'_>,
    offset: usize,
    required_end: usize,
) -> bool {
    let first_start = offset.saturating_sub(MAX_QT2025_STRUCTURED_LOOKBACK);
    for start in first_start..offset {
        if !may_start_structured(text, start) {
            continue;
        }
        if let Some(StructuredMatch { end_exclusive, .. }) = best_structured_match(text, start) {
            if end_exclusive >= required_end {
                return true;
            }
        }
    }
    false
}

fn lexical_candidate(m: &TermMatch<'_>) -> TranslationCandidate {
    let len = m.end_exclusive - m.start;
    let len_i64 = len as i64;
    let type_score = m.dict_type.type_score();
    let project_score = if m.project_owned { 1_200 } else { 0 };
    let ignore_score = if m.target.is_empty() { IGNORE_SCORE_BONUS } else { 0 };
    let target_quality_score = if m.target.trim().is_empty() {
        0
    } else {
        m.target_score.clamp(-40, 40) as i64 * TARGET_QUALITY_SCORE_FACTOR
    };
    let source_quality_score = match m.source_quality {
        crate::types::TermSourceQuality::Project => 0,
        crate::types::TermSourceQuality::LatestCorrection => {
            LATEST_CORRECTION_SOURCE_QUALITY_BONUS + len_i64 * len_i64 * LATEST_CORRECTION_LENGTH_SCORE_FACTOR
        }
        crate::types::TermSourceQuality::Correction => {
            CORRECTION_SOURCE_QUALITY_BONUS + len_i64 * len_i64 * CORRECTION_LENGTH_SCORE_FACTOR
        }
        crate::types::TermSourceQuality::Reviewed => REVIEWED_SOURCE_QUALITY_BONUS,
        crate::types::TermSourceQuality::CatalogName => CATALOG_NAME_SOURCE_QUALITY_BONUS,
        crate::types::TermSourceQuality::Base => 0,
        crate::types::TermSourceQuality::Legacy => LEGACY_SOURCE_QUALITY_PENALTY,
        crate::types::TermSourceQuality::Synthetic => SYNTHETIC_SOURCE_QUALITY_PENALTY,
    };

    let mut frag_penalty = 0i64;
    if !m.target.is_empty() {
        frag_penalty += TRANSLATION_FRAGMENT_PENALTY;
        if len == 1 {
            frag_penalty += if matches!(
                m.source.as_ref(),
                "的" | "着" | "们" | "地" | "得" | "了" | "过"
            ) {
                SINGLE_CHAR_FUNCTION_SPLIT_PENALTY
            } else {
                SINGLE_CHAR_LEXICAL_SPLIT_PENALTY
            };
        }
        if m.dict_type == QuickDictType::Phonetic {
            frag_penalty += PHONETIC_FALLBACK_PENALTY;
        }
    }

    let def_penalty = if m.is_def_like {
        DEFINITION_TARGET_SCORE_PENALTY
    } else {
        0
    };

    TranslationCandidate {
        end_exclusive: m.end_exclusive,
        translation: m.target.to_string(),
        priority: type_score + project_score,
        score: phrase_length_score(len)
            + type_score as i64
            + project_score as i64
            + ignore_score
            - m.source_priority.min(500) as i64
            + target_quality_score
            + source_quality_score
            - frag_penalty
            - def_penalty,
        kind: CandidateKind::Lexical,
    }
}

#[inline]
fn is_latin_word_cp(cp: u32) -> bool {
    matches!(cp, 0x61..=0x7A | 0x41..=0x5A | 0x30..=0x39 | 0x5F | 0x27)
}

#[inline]
fn core_qt_fallback(cp: u32) -> Option<&'static str> {
    match char::from_u32(cp) {
        Some('的') => Some(""),
        Some('了') => Some("rồi"),
        Some('着') => Some("đang"),
        Some('得') => Some("được"),
        _ => None,
    }
}

fn fallback_candidate(
    text: &Utf16Text<'_>,
    offset: usize,
    pack: &QtPack,
    overlay: &ProjectOverlay,
) -> TranslationCandidate {
    let tail = &text.utf8[text.byte_of_u16(offset)..];
    if tail.starts_with("……") {
        return TranslationCandidate {
            end_exclusive: offset + 2,
            translation: "...".to_string(),
            priority: 0,
            score: FALLBACK_SCORE,
            kind: CandidateKind::Literal,
        };
    }
    if tail.starts_with("——") {
        return TranslationCandidate {
            end_exclusive: offset + 2,
            translation: "-".to_string(),
            priority: 0,
            score: FALLBACK_SCORE,
            kind: CandidateKind::Literal,
        };
    }

    let (cp, cu_len) = code_point_at_u16(&text.u16s, offset);
    let punct = match char::from_u32(cp) {
        Some('。') => Some("."),
        Some('，' | '、') => Some(","),
        Some('！') => Some("!"),
        Some('？') => Some("?"),
        Some('：') => Some(":"),
        Some('；') => Some(";"),
        Some('“') => Some("“"),
        Some('”') => Some("”"),
        Some('‘') => Some("‘"),
        Some('’') => Some("’"),
        Some('（') => Some("("),
        Some('）') => Some(")"),
        Some('【') => Some("["),
        Some('】') => Some("]"),
        Some('《') => Some("《"),
        Some('》') => Some("》"),
        Some('…') => Some("..."),
        Some('—') => Some("-"),
        _ => None,
    };
    if let Some(p) = punct {
        return TranslationCandidate {
            end_exclusive: offset + cu_len,
            translation: p.to_string(),
            priority: 0,
            score: FALLBACK_SCORE,
            kind: CandidateKind::Literal,
        };
    }

    if is_latin_word_cp(cp) {
        let mut end = offset + cu_len;
        while end < text.u16_len() {
            let (next_cp, next_cu_len) = code_point_at_u16(&text.u16s, end);
            if is_latin_word_cp(next_cp) {
                end += next_cu_len;
            } else if next_cp == '-' as u32
                && end + 1 < text.u16_len()
                && is_latin_word_cp(code_point_at_u16(&text.u16s, end + 1).0)
            {
                end += 1;
            } else {
                break;
            }
        }
        return TranslationCandidate {
            end_exclusive: end,
            translation: text.slice_u16(offset, end).to_string(),
            priority: 0,
            score: FALLBACK_SCORE,
            kind: CandidateKind::Literal,
        };
    }

    let reading = overlay
        .custom_phonetics
        .get(&cp)
        .map(|s| s.as_str())
        .or_else(|| core_qt_fallback(cp))
        .or_else(|| pack.phonetic_for_cp(cp));

    if let (Some(r), true) = (reading, is_cjk(cp)) {
        TranslationCandidate {
            end_exclusive: offset + cu_len,
            translation: r.to_string(),
            priority: 0,
            score: FALLBACK_SCORE - TRANSLATION_FRAGMENT_PENALTY - PHONETIC_FALLBACK_PENALTY,
            kind: CandidateKind::Phonetic,
        }
    } else {
        TranslationCandidate {
            end_exclusive: offset + cu_len,
            translation: decode_u16_slice(&text.u16s[offset..offset + cu_len]),
            priority: 0,
            score: FALLBACK_SCORE,
            kind: CandidateKind::Literal,
        }
    }
}
