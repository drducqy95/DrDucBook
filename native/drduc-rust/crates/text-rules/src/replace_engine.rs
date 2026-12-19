//! Hybrid Aho-Corasick multi-literal + linear-time DFA regex ReplaceRule executor.
//!
//! Preserves exact sequential rule semantics: consecutive literal rules are merged into a
//! single Aho-Corasick pass only when independent (no later pattern can overlap any earlier
//! replacement in the batch). Rules containing `@js:`, lookarounds, or backreferences are
//! reported as incompatible so Kotlin executes them with Rhino / Java `Pattern`.

use aho_corasick::{AhoCorasick, AhoCorasickBuilder, MatchKind};
use regex::Regex;

pub const RULE_FLAG_REGEX: u32 = 1;

#[derive(Debug, Clone)]
pub struct ReplaceRuleInput {
    pub pattern: String,
    pub replacement: String,
    pub is_regex: bool,
}

enum Stage {
    LiteralBatch {
        matcher: AhoCorasick,
        replacements: Vec<String>,
    },
    SingleLiteral {
        matcher: AhoCorasick,
        replacement: String,
    },
    SingleRegex {
        regex: Regex,
        replacement: String,
    },
}

pub struct CompiledReplacePipeline {
    stages: Vec<Stage>,
}

/// Checks if a rule must stay on the Kotlin/Java side (`@js:`, lookarounds, backreferences).
pub fn is_rust_compatible_rule(pattern: &str, replacement: &str, is_regex: bool) -> bool {
    if pattern.is_empty() {
        return false;
    }
    if replacement.starts_with("@js:") {
        return false;
    }
    if !is_regex {
        return true;
    }
    // Reject lookarounds, atomic groups, possessive quantifiers, and backreferences (\1..\9)
    let bytes = pattern.as_bytes();
    let mut escaped = false;
    let mut in_char_class = false;
    for i in 0..bytes.len() {
        let b = bytes[i];
        if escaped {
            if !in_char_class && b >= b'1' && b <= b'9' {
                return false;
            }
            escaped = false;
            continue;
        }
        if b == b'\\' {
            escaped = true;
            continue;
        }
        if b == b'[' {
            in_char_class = true;
            continue;
        }
        if b == b']' {
            in_char_class = false;
            continue;
        }
        if !in_char_class {
            if b == b'(' && i + 1 < bytes.len() && bytes[i + 1] == b'?' {
                if i + 2 < bytes.len() {
                    let next = bytes[i + 2];
                    if matches!(next, b'=' | b'!' | b'>') {
                        return false;
                    }
                    if next == b'<'
                        && i + 3 < bytes.len()
                        && matches!(bytes[i + 3], b'=' | b'!')
                    {
                        return false;
                    }
                }
            }
            if matches!(b, b'+' | b'*' | b'?')
                && i + 1 < bytes.len()
                && bytes[i + 1] == b'+'
            {
                return false;
            }
        }
    }
    true
}

impl CompiledReplacePipeline {
    /// Compiles rules if ALL rules are compatible with linear-time Rust execution.
    /// Returns `None` if any rule requires Java `Pattern` or Rhino `@js:`.
    pub fn compile(rules: &[ReplaceRuleInput]) -> Option<Self> {
        let mut stages = Vec::new();
        let mut batch_patterns: Vec<String> = Vec::new();
        let mut batch_replacements: Vec<String> = Vec::new();

        let flush_batch = |patterns: &mut Vec<String>,
                           replacements: &mut Vec<String>,
                           out: &mut Vec<Stage>|
         -> Option<()> {
            if patterns.is_empty() {
                return Some(());
            }
            if patterns.len() == 1 {
                let pat = patterns.pop().unwrap();
                let rep = replacements.pop().unwrap();
                let matcher = AhoCorasickBuilder::new()
                    .match_kind(MatchKind::LeftmostFirst)
                    .build([pat])
                    .ok()?;
                out.push(Stage::SingleLiteral {
                    matcher,
                    replacement: rep,
                });
            } else {
                let matcher = AhoCorasickBuilder::new()
                    .match_kind(MatchKind::LeftmostFirst)
                    .build(patterns.iter())
                    .ok()?;
                out.push(Stage::LiteralBatch {
                    matcher,
                    replacements: std::mem::take(replacements),
                });
                patterns.clear();
            }
            Some(())
        };

        for rule in rules {
            if !is_rust_compatible_rule(&rule.pattern, &rule.replacement, rule.is_regex) {
                return None;
            }
            if !rule.is_regex {
                // Only merge into the current single-pass Aho-Corasick stage if it cannot
                // interact with an already-batched pattern or replacement.
                let can_merge = !batch_patterns.iter().any(|p| p == &rule.pattern)
                    && !batch_replacements
                        .iter()
                        .any(|r| !r.is_empty() && (r.contains(&rule.pattern) || rule.pattern.contains(r)))
                    && !batch_patterns
                        .iter()
                        .any(|p| !p.is_empty() && (p.contains(&rule.pattern) || rule.pattern.contains(p)));
                if !can_merge {
                    flush_batch(&mut batch_patterns, &mut batch_replacements, &mut stages)?;
                }
                batch_patterns.push(rule.pattern.clone());
                batch_replacements.push(rule.replacement.clone());
            } else {
                flush_batch(&mut batch_patterns, &mut batch_replacements, &mut stages)?;
                let regex = Regex::new(&rule.pattern).ok()?;
                stages.push(Stage::SingleRegex {
                    regex,
                    replacement: normalize_java_replacement(&rule.replacement),
                });
            }
        }
        flush_batch(&mut batch_patterns, &mut batch_replacements, &mut stages)?;
        Some(Self { stages })
    }

    pub fn apply(&self, input: &str) -> String {
        let mut current = input.to_string();
        for stage in &self.stages {
            match stage {
                Stage::LiteralBatch {
                    matcher,
                    replacements,
                } => {
                    if matcher.is_match(&current) {
                        current = matcher.replace_all(&current, replacements.as_slice());
                    }
                }
                Stage::SingleLiteral {
                    matcher,
                    replacement,
                } => {
                    if matcher.is_match(&current) {
                        current = matcher.replace_all(&current, &[replacement.as_str()]);
                    }
                }
                Stage::SingleRegex { regex, replacement } => {
                    if regex.is_match(&current) {
                        current = regex.replace_all(&current, replacement.as_str()).into_owned();
                    }
                }
            }
        }
        current
    }
}

/// Converts Java `$1` style group references safely for Rust's `regex::Captures::expand`
/// (Rust treats `$1` followed by a letter as a named group unless braced `${1}`).
fn normalize_java_replacement(rep: &str) -> String {
    let bytes = rep.as_bytes();
    let mut out = String::with_capacity(rep.len() + 4);
    let mut i = 0;
    while i < bytes.len() {
        let b = bytes[i];
        if b == b'\\' && i + 1 < bytes.len() {
            let next = bytes[i + 1];
            if next == b'$' {
                out.push_str("$$");
                i += 2;
                continue;
            }
            if next == b'\\' {
                out.push('\\');
                i += 2;
                continue;
            }
        }
        if b == b'$' && i + 1 < bytes.len() && bytes[i + 1].is_ascii_digit() {
            let mut j = i + 1;
            while j < bytes.len() && bytes[j].is_ascii_digit() {
                j += 1;
            }
            out.push_str("${");
            out.push_str(&rep[i + 1..j]);
            out.push('}');
            i = j;
            continue;
        }
        let ch = rep[i..].chars().next().unwrap();
        out.push(ch);
        i += ch.len_utf8();
    }
    out
}

/// Parses binary length-prefixed rule payload:
/// `[u32 rule_count]` followed by `[u32 flags][u32 pat_len][pat_utf8][u32 rep_len][rep_utf8]` (LE).
pub fn decode_rules_binary(bytes: &[u8]) -> Option<Vec<ReplaceRuleInput>> {
    if bytes.len() < 4 {
        return None;
    }
    let count = u32::from_le_bytes(bytes[0..4].try_into().ok()?) as usize;
    if count > 100_000 {
        return None;
    }
    let mut offset = 4usize;
    let mut out = Vec::with_capacity(count);
    for _ in 0..count {
        if offset + 12 > bytes.len() {
            return None;
        }
        let flags = u32::from_le_bytes(bytes[offset..offset + 4].try_into().ok()?);
        let pat_len = u32::from_le_bytes(bytes[offset + 4..offset + 8].try_into().ok()?) as usize;
        offset += 8;
        if offset + pat_len + 4 > bytes.len() {
            return None;
        }
        let pattern = std::str::from_utf8(&bytes[offset..offset + pat_len]).ok()?.to_string();
        offset += pat_len;
        let rep_len = u32::from_le_bytes(bytes[offset..offset + 4].try_into().ok()?) as usize;
        offset += 4;
        if offset + rep_len > bytes.len() {
            return None;
        }
        let replacement = std::str::from_utf8(&bytes[offset..offset + rep_len]).ok()?.to_string();
        offset += rep_len;
        out.push(ReplaceRuleInput {
            pattern,
            replacement,
            is_regex: (flags & RULE_FLAG_REGEX) != 0,
        });
    }
    Some(out)
}
