//! Flat prefix trie over UTF-16 code units, `ProjectOverlay`, `QtPack`, and handle registries.

use std::collections::{HashMap, HashSet};
use std::sync::atomic::{AtomicI64, Ordering};
use std::sync::{Arc, Mutex, OnceLock};

use crate::luat_nhan::{build_template_set, compile_template, Qt2025Runtime};
use crate::qtdict_mmap::{QtDictMmap};
use crate::types::{
    clean_quick_dictionary_target, decode_u16_slice, is_protected_clean_term, lowercase_u16,
    OwnedTerm, QuickDictType, SourceTemplate, TemplateSet, TermMatch, TermSourceQuality,
    MAX_PROJECT_TEMPLATE_RULES, MAX_TEMPLATE_RULES, PROJECT_TEMPLATE_PRIORITY,
    QT2020_TEMPLATE_PRIORITY, QUICK_DICTIONARY_IGNORE_TARGET,
};

const ATTRIBUTIVE_DE_PATTERN: &str = "{0}的{1}";
const ATTRIBUTIVE_ZHI_PATTERN: &str = "{0}之{1}";

static NEXT_HANDLE: AtomicI64 = AtomicI64::new(1);
static PACK_REGISTRY: OnceLock<Mutex<HashMap<i64, Arc<QtPack>>>> = OnceLock::new();
static OVERLAY_REGISTRY: OnceLock<Mutex<HashMap<i64, Arc<ProjectOverlay>>>> = OnceLock::new();

fn pack_registry() -> &'static Mutex<HashMap<i64, Arc<QtPack>>> {
    PACK_REGISTRY.get_or_init(|| Mutex::new(HashMap::new()))
}

fn overlay_registry() -> &'static Mutex<HashMap<i64, Arc<ProjectOverlay>>> {
    OVERLAY_REGISTRY.get_or_init(|| Mutex::new(HashMap::new()))
}

pub fn register_pack(pack: Arc<QtPack>) -> i64 {
    let handle = NEXT_HANDLE.fetch_add(1, Ordering::Relaxed);
    if let Ok(mut guard) = pack_registry().lock() {
        guard.insert(handle, pack);
    }
    handle
}

pub fn get_pack(handle: i64) -> Option<Arc<QtPack>> {
    if handle <= 0 {
        return None;
    }
    pack_registry().lock().ok()?.get(&handle).cloned()
}

pub fn close_pack(handle: i64) {
    if handle <= 0 {
        return;
    }
    if let Ok(mut guard) = pack_registry().lock() {
        guard.remove(&handle);
    }
}

pub fn register_overlay(overlay: Arc<ProjectOverlay>) -> i64 {
    let handle = NEXT_HANDLE.fetch_add(1, Ordering::Relaxed);
    if let Ok(mut guard) = overlay_registry().lock() {
        guard.insert(handle, overlay);
    }
    handle
}

pub fn get_overlay(handle: i64) -> Option<Arc<ProjectOverlay>> {
    if handle <= 0 {
        return None;
    }
    overlay_registry().lock().ok()?.get(&handle).cloned()
}

pub fn free_overlay(handle: i64) {
    if handle <= 0 {
        return;
    }
    if let Ok(mut guard) = overlay_registry().lock() {
        guard.remove(&handle);
    }
}

#[derive(Default)]
struct TrieNode {
    term_idx: Option<u32>,
    edges: Vec<(u16, u32)>,
}

/// Compact Double-Array-style flat prefix trie over lowercased UTF-16 code units.
/// Walks sequential code units without per-substring allocation or hashing.
pub struct OverlayTrie {
    nodes: Vec<TrieNode>,
    terms: Vec<OwnedTerm>,
    max_source_chars: usize,
}

impl OverlayTrie {
    pub fn empty() -> Self {
        Self {
            nodes: vec![TrieNode::default()],
            terms: Vec::new(),
            max_source_chars: 0,
        }
    }

    pub fn from_terms(terms: Vec<OwnedTerm>) -> Self {
        if terms.is_empty() {
            return Self::empty();
        }
        let mut nodes = vec![TrieNode::default()];
        let mut max_source_chars = 0usize;

        for (term_idx, term) in terms.iter().enumerate() {
            if term.source_u16.is_empty() {
                continue;
            }
            let len = term.source_u16.len();
            if len > max_source_chars {
                max_source_chars = len;
            }
            let mut cur = 0usize;
            for &raw_cu in &term.source_u16 {
                let cu = lowercase_u16(raw_cu);
                let next_node = match nodes[cur].edges.binary_search_by_key(&cu, |&(k, _)| k) {
                    Ok(pos) => nodes[cur].edges[pos].1 as usize,
                    Err(insert_pos) => {
                        let new_idx = nodes.len() as u32;
                        nodes.push(TrieNode::default());
                        nodes[cur].edges.insert(insert_pos, (cu, new_idx));
                        new_idx as usize
                    }
                };
                cur = next_node;
            }
            if let Some(existing_idx) = nodes[cur].term_idx {
                let existing = &terms[existing_idx as usize];
                if is_better_owned_term(term, existing) {
                    nodes[cur].term_idx = Some(term_idx as u32);
                }
            } else {
                nodes[cur].term_idx = Some(term_idx as u32);
            }
        }

        Self {
            nodes,
            terms,
            max_source_chars: max_source_chars.min(64),
        }
    }

    pub fn is_empty(&self) -> bool {
        self.terms.is_empty()
    }

    pub fn all_matches_at_u16<'a>(
        &'a self,
        text_u16: &[u16],
        offset: usize,
        out: &mut Vec<TermMatch<'a>>,
    ) {
        if self.terms.is_empty() || offset >= text_u16.len() {
            return;
        }
        let limit = (offset + self.max_source_chars).min(text_u16.len());
        let start_out_len = out.len();
        let mut cur = 0usize;
        let mut pos = offset;
        while pos < limit {
            let cu = lowercase_u16(text_u16[pos]);
            let Ok(edge_pos) = self.nodes[cur].edges.binary_search_by_key(&cu, |&(k, _)| k) else {
                break;
            };
            cur = self.nodes[cur].edges[edge_pos].1 as usize;
            pos += 1;
            if let Some(term_idx) = self.nodes[cur].term_idx {
                let term = &self.terms[term_idx as usize];
                out.push(TermMatch::from_owned(term, offset, pos));
            }
        }
        // Emit longest-first to match Kotlin FastTermMapLookup ordering.
        if out.len() > start_out_len + 1 {
            out[start_out_len..].reverse();
        }
    }

    pub fn contains_exact_u16(&self, key_u16: &[u16]) -> bool {
        if self.terms.is_empty() || key_u16.is_empty() {
            return false;
        }
        let mut cur = 0usize;
        for &raw_cu in key_u16 {
            let cu = lowercase_u16(raw_cu);
            let Ok(edge_pos) = self.nodes[cur].edges.binary_search_by_key(&cu, |&(k, _)| k) else {
                return false;
            };
            cur = self.nodes[cur].edges[edge_pos].1 as usize;
        }
        self.nodes[cur].term_idx.is_some()
    }
}

fn is_better_owned_term(candidate: &OwnedTerm, current: &OwnedTerm) -> bool {
    let cand_empty = candidate.target.is_empty();
    let curr_empty = current.target.is_empty();
    if cand_empty != curr_empty {
        return cand_empty;
    }
    if candidate.project_owned != current.project_owned {
        return candidate.project_owned;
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

pub struct QtPack {
    pub base_dict: Option<QtDictMmap>,
    pub phonetics: HashMap<u32, String>,
    pub template_set: TemplateSet,
    pub qt2025_runtime: Option<Qt2025Runtime>,
}

impl QtPack {
    pub fn from_parts(base_dict: Option<QtDictMmap>, metadata_tsv: &str) -> Self {
        let mut phonetics: HashMap<u32, String> = HashMap::new();
        let mut templates: Vec<SourceTemplate> = Vec::new();
        let mut qt2025_rules: Vec<(String, String)> = Vec::new();
        let mut qt2025_surnames: Vec<(String, String)> = Vec::new();
        let mut qt2025_suffixes: Vec<(String, String)> = Vec::new();

        // 1. Always install built-in temporal & relational high-priority patterns
        const HIGH_PRIORITY_PATTERNS: &[(&str, &str)] = &[
            ("{0}的同时", "đồng thời khi {0}"),
            ("{0}的时候", "khi {0}"),
            ("{0}之际", "lúc {0}"),
            ("{0}之中", "trong {0}"),
            ("{0}之间", "giữa {0}"),
            ("{0}之一", "một trong {0}"),
            ("{0}之内", "trong {0}"),
            ("{0}之上", "trên {0}"),
            ("{0}之下", "dưới {0}"),
            ("{0}之外", "ngoài {0}"),
        ];
        for &(src, tgt) in HIGH_PRIORITY_PATTERNS {
            if let Some(tpl) = compile_template(
                src,
                tgt,
                QT2020_TEMPLATE_PRIORITY + 35,
                "builtin_temporal_relational",
                false,
            ) {
                templates.push(tpl);
            }
        }

        for line in metadata_tsv.lines() {
            if line.is_empty() {
                continue;
            }
            let cols: Vec<&str> = line.split('\t').collect();
            if cols.is_empty() {
                continue;
            }
            match cols[0] {
                "P" if cols.len() >= 3 => {
                    let src = unescape_tsv(cols[1]);
                    let reading = unescape_tsv(cols[2]);
                    let mut chars = src.chars();
                    if let (Some(ch), None) = (chars.next(), chars.next()) {
                        let first_word = reading.split(' ').next().unwrap_or("").trim();
                        if !first_word.is_empty() {
                            phonetics.entry(ch as u32).or_insert_with(|| first_word.to_string());
                        }
                    }
                }
                "R" if cols.len() >= 3 => {
                    let src = unescape_tsv(cols[1]);
                    let tgt = unescape_tsv(cols[2]);
                    if !src.is_empty() && !tgt.is_empty() {
                        qt2025_rules.push((src.clone(), tgt.clone()));
                        if let Some(tpl) = compile_template(
                            &src,
                            &tgt,
                            QT2020_TEMPLATE_PRIORITY + 25,
                            "qt2025_rule",
                            false,
                        ) {
                            templates.push(tpl);
                        }
                    }
                }
                "Q" if cols.len() >= 3 => {
                    // QT2020 LuatNhan template
                    let src = unescape_tsv(cols[1]);
                    let tgt = unescape_tsv(cols[2]);
                    if !src.is_empty() && !tgt.is_empty() {
                        if let Some(tpl) = compile_template(
                            &src,
                            &tgt,
                            QT2020_TEMPLATE_PRIORITY + 15,
                            "qt2020",
                            false,
                        ) {
                            templates.push(tpl);
                        }
                    }
                }
                "N" if cols.len() >= 3 => {
                    let src = unescape_tsv(cols[1]);
                    let tgt = unescape_tsv(cols[2]);
                    if !src.is_empty() && !tgt.is_empty() {
                        qt2025_surnames.push((src, tgt));
                    }
                }
                "S" if cols.len() >= 3 => {
                    let src = unescape_tsv(cols[1]);
                    let tgt = unescape_tsv(cols[2]);
                    if !src.is_empty() && !tgt.is_empty() {
                        qt2025_suffixes.push((src, tgt));
                    }
                }
                _ => {}
            }
        }

        // 4. Built-in Attributive De & Zhi templates (catch-all)
        if let Some(tpl) = compile_template(
            ATTRIBUTIVE_DE_PATTERN,
            "{1} {0}",
            QT2020_TEMPLATE_PRIORITY + 10,
            "builtin_attributive_de",
            false,
        ) {
            templates.push(tpl);
        }
        if let Some(tpl) = compile_template(
            ATTRIBUTIVE_ZHI_PATTERN,
            "{1} {0}",
            QT2020_TEMPLATE_PRIORITY + 9,
            "builtin_attributive_zhi",
            false,
        ) {
            templates.push(tpl);
        }

        templates.truncate(MAX_TEMPLATE_RULES);
        let template_set = build_template_set(templates);
        let qt2025_runtime = Qt2025Runtime::create(&qt2025_rules, &qt2025_surnames, &qt2025_suffixes);

        Self {
            base_dict,
            phonetics,
            template_set,
            qt2025_runtime,
        }
    }

    pub fn phonetic_for_cp(&self, cp: u32) -> Option<&str> {
        self.phonetics.get(&cp).map(|s| s.as_str())
    }
}

pub struct ProjectOverlay {
    pub trie: OverlayTrie,
    pub template_set: TemplateSet,
    pub custom_phonetics: HashMap<u32, String>,
}

impl ProjectOverlay {
    pub fn empty() -> Self {
        Self {
            trie: OverlayTrie::empty(),
            template_set: TemplateSet::default(),
            custom_phonetics: HashMap::new(),
        }
    }

    pub fn compile(pack: &QtPack, project_terms_tsv: &str, custom_phonetics_tsv: &str) -> Self {
        let mut custom_phonetics = HashMap::new();
        let mut seen_phonetics = HashSet::new();
        for line in custom_phonetics_tsv.lines() {
            if line.is_empty() {
                continue;
            }
            let mut parts = line.split('\t');
            let Some(raw_src) = parts.next() else {
                continue;
            };
            let Some(raw_reading) = parts.next() else {
                continue;
            };
            let src = unescape_tsv(raw_src).trim().to_string();
            let reading = unescape_tsv(raw_reading).trim().to_string();
            if src.is_empty() || reading.is_empty() {
                continue;
            }
            let mut chars = src.chars();
            if let (Some(ch), None) = (chars.next(), chars.next()) {
                if seen_phonetics.insert(src) {
                    custom_phonetics.insert(ch as u32, reading);
                }
            }
        }

        let mut seen_terms: HashSet<String> = HashSet::new();
        let mut seen_templates: HashSet<String> = HashSet::new();
        let mut terms: Vec<OwnedTerm> = Vec::new();
        let mut templates: Vec<SourceTemplate> = Vec::new();
        let mut term_priority = 0i32;
        let mut template_priority = 0i32;

        for line in project_terms_tsv.lines() {
            if line.is_empty() {
                continue;
            }
            let cols: Vec<&str> = line.split('\t').collect();
            if cols.len() < 3 {
                continue;
            }
            let orig = unescape_tsv(cols[0]).trim().to_string();
            let trans = unescape_tsv(cols[1]);
            let dtype = QuickDictType::parse_str(cols[2]);

            if orig.is_empty() {
                continue;
            }

            if dtype == QuickDictType::LuatNhan {
                if trans.trim().is_empty() {
                    continue;
                }
                let norm = orig.to_lowercase();
                if !seen_templates.insert(norm) {
                    continue;
                }
                if templates.len() < MAX_PROJECT_TEMPLATE_RULES {
                    if let Some(tpl) = compile_template(
                        &orig,
                        trans.trim(),
                        PROJECT_TEMPLATE_PRIORITY - template_priority.min(200),
                        "project",
                        false,
                    ) {
                        templates.push(tpl);
                    }
                }
                template_priority += 1;
                continue;
            }

            let orig_u16_len = orig.encode_utf16().count();
            if is_protected_clean_term(&orig) {
                if !(dtype == QuickDictType::Name && orig_u16_len >= 2) {
                    continue;
                }
            } else if orig_u16_len == 1 && dtype == QuickDictType::VietPhrase {
                continue;
            }

            let norm = orig.to_lowercase();
            if !seen_terms.insert(norm) {
                continue;
            }

            let orig_u16: Vec<u16> = orig.encode_utf16().collect();
            let reviewed_name = if dtype == QuickDictType::VietPhrase {
                pack.base_dict
                    .as_ref()
                    .and_then(|dict| dict.reviewed_name_at_u16(&orig_u16))
            } else {
                None
            };

            let (final_target, final_type) = if trans == QUICK_DICTIONARY_IGNORE_TARGET {
                (String::new(), QuickDictType::Ignore)
            } else if let Some((rev_target, rev_type)) = reviewed_name {
                (rev_target.into_owned(), rev_type)
            } else {
                (clean_quick_dictionary_target(&trans), dtype)
            };

            terms.push(OwnedTerm::new(
                orig,
                final_target,
                final_type,
                term_priority,
                true,
                None,
                TermSourceQuality::Project,
            ));
            term_priority += 1;
        }

        let trie = OverlayTrie::from_terms(terms);
        let template_set = build_template_set(templates);

        Self {
            trie,
            template_set,
            custom_phonetics,
        }
    }
}

pub fn unescape_tsv(raw: &str) -> String {
    if !raw.contains('\\') {
        return raw.to_string();
    }
    let mut out = String::with_capacity(raw.len());
    let mut chars = raw.chars();
    while let Some(c) = chars.next() {
        if c == '\\' {
            match chars.next() {
                Some('t') => out.push('\t'),
                Some('n') => out.push('\n'),
                Some('r') => out.push('\r'),
                Some('\\') => out.push('\\'),
                Some(other) => {
                    out.push('\\');
                    out.push(other);
                }
                None => out.push('\\'),
            }
        } else {
            out.push(c);
        }
    }
    out
}

pub fn decode_u16(u16s: &[u16]) -> String {
    decode_u16_slice(u16s)
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::qtdict_mmap::build_test_qtdict;

    #[test]
    fn overlay_trie_respects_err0055_reviewed_name_and_longest_match() {
        let dict_bytes = build_test_qtdict(&[("萧炎", "Tiêu Viêm", 1)]);
        let base_dict = QtDictMmap::from_owned_bytes(dict_bytes).unwrap();
        let pack = QtPack::from_parts(Some(base_dict), "");

        // ERR_0055: generic VIETPHRASE for a reviewed NAME gets repaired to CATALOG NAME
        let project_tsv = "萧炎\ttiêu viêm nhầm\tVIETPHRASE\n天骄\tthiên kiêu\tVIETPHRASE\n天骄陨落\tthiên kiêu vẫn lạc\tVIETPHRASE\n";
        let overlay = ProjectOverlay::compile(&pack, project_tsv, "");

        let text: Vec<u16> = "萧炎天骄陨落".encode_utf16().collect();
        let mut out = Vec::new();
        overlay.trie.all_matches_at_u16(&text, 0, &mut out);
        assert_eq!(out.len(), 1);
        assert_eq!(out[0].dict_type, QuickDictType::Name);
        assert_eq!(out[0].target.as_ref(), "Tiêu Viêm");

        out.clear();
        overlay.trie.all_matches_at_u16(&text, 2, &mut out);
        assert_eq!(out.len(), 2);
        assert_eq!(out[0].target.as_ref(), "thiên kiêu vẫn lạc");
        assert_eq!(out[1].target.as_ref(), "thiên kiêu");
    }
}
