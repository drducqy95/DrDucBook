use std::collections::HashMap;
use std::sync::atomic::{AtomicI64, Ordering};
use std::sync::{Arc, Mutex, OnceLock};

struct WordPieceVocab {
    vocab: HashMap<String, i64>,
    unk_id: i64,
    cls_id: i64,
    sep_id: i64,
}

static NEXT_WP_HANDLE: AtomicI64 = AtomicI64::new(1);
static WP_REGISTRY: OnceLock<Mutex<HashMap<i64, Arc<WordPieceVocab>>>> = OnceLock::new();

fn registry() -> &'static Mutex<HashMap<i64, Arc<WordPieceVocab>>> {
    WP_REGISTRY.get_or_init(|| Mutex::new(HashMap::new()))
}

#[inline]
fn is_cjk(ch: char) -> bool {
    let cp = ch as u32;
    matches!(
        cp,
        0x4E00..=0x9FFF
            | 0x3400..=0x4DBF
            | 0x20000..=0x2A6DF
            | 0xF900..=0xFAFF
            | 0x3000..=0x303F
            | 0x2000..=0x206F
            | 0xFF00..=0xFFEF
    )
}

impl WordPieceVocab {
    fn from_vocab_txt(text: &str) -> Self {
        let mut vocab = HashMap::with_capacity(text.lines().count());
        for (idx, line) in text.lines().enumerate() {
            let token = line.trim();
            if !token.is_empty() {
                vocab.insert(token.to_owned(), idx as i64);
            }
        }
        let unk_id = vocab.get("[UNK]").copied().unwrap_or(100);
        let cls_id = vocab.get("[CLS]").copied().unwrap_or(101);
        let sep_id = vocab.get("[SEP]").copied().unwrap_or(102);
        Self {
            vocab,
            unk_id,
            cls_id,
            sep_id,
        }
    }

    /// Returns `(token_id, utf16_start, utf16_end)` per token, preserving exact Kotlin UTF-16 `Char` spans.
    fn tokenize_with_offsets(&self, text: &str) -> Vec<(i64, usize, usize)> {
        let mut result = Vec::with_capacity(text.len().min(512));
        let mut byte_idx = 0usize;
        let mut u16_idx = 0usize;

        while byte_idx < text.len() {
            let rest = &text[byte_idx..];
            let Some(ch) = rest.chars().next() else {
                break;
            };
            let byte_len = ch.len_utf8();
            let u16_len = ch.len_utf16();

            if ch.is_whitespace() {
                byte_idx += byte_len;
                u16_idx += u16_len;
                continue;
            }

            if is_cjk(ch) {
                let slice = &rest[..byte_len];
                let id = self.vocab.get(slice).copied().unwrap_or(self.unk_id);
                result.push((id, u16_idx, u16_idx + u16_len));
                byte_idx += byte_len;
                u16_idx += u16_len;
            } else {
                let byte_start = byte_idx;
                let u16_start = u16_idx;
                while byte_idx < text.len() {
                    let Some(next_ch) = text[byte_idx..].chars().next() else {
                        break;
                    };
                    if next_ch.is_whitespace() || is_cjk(next_ch) {
                        break;
                    }
                    byte_idx += next_ch.len_utf8();
                    u16_idx += next_ch.len_utf16();
                }

                let raw_word = &text[byte_start..byte_idx];
                let word = raw_word.to_lowercase();
                if let Some(&id) = self.vocab.get(word.as_str()) {
                    result.push((id, u16_start, u16_idx));
                } else {
                    let mut sub_u16 = u16_start;
                    let mut cbuf = [0u8; 4];
                    for wc in word.chars() {
                        let wlen = wc.len_utf16();
                        let end_u16 = (sub_u16 + wlen).min(u16_idx);
                        let s = wc.encode_utf8(&mut cbuf);
                        let id = self.vocab.get(s).copied().unwrap_or(self.unk_id);
                        result.push((id, sub_u16, end_u16));
                        sub_u16 += wlen;
                    }
                }
            }
        }
        result
    }

    /// Packed format: `[prompt_len, seq_len, input_ids[..seq_len], token_type_ids[..seq_len], offset_count, s0, e0, ...]`
    fn encode_packed(&self, prompt: Option<&str>, text: &str, max_seq_len: usize) -> Vec<i64> {
        let text_tokens = self.tokenize_with_offsets(text);
        match prompt {
            None => {
                let max_text = max_seq_len.saturating_sub(2);
                let count = text_tokens.len().min(max_text);
                let seq_len = count + 2;
                let mut out = Vec::with_capacity(3 + seq_len * 2 + count * 2);
                out.push(0); // prompt_len
                out.push(seq_len as i64);

                // input_ids
                out.push(self.cls_id);
                for &(id, _, _) in &text_tokens[..count] {
                    out.push(id);
                }
                out.push(self.sep_id);

                // token_type_ids (all 0)
                out.resize(out.len() + seq_len, 0);

                // offsets
                out.push(count as i64);
                for &(_, s, e) in &text_tokens[..count] {
                    out.push(s as i64);
                    out.push(e as i64);
                }
                out
            }
            Some(prompt_str) => {
                let prompt_tokens = self.tokenize_with_offsets(prompt_str);
                let max_text = max_seq_len.saturating_sub(prompt_tokens.len() + 3);
                let text_count = text_tokens.len().min(max_text);
                let prompt_len = 1 + prompt_tokens.len() + 1;
                let seq_len = prompt_len + text_count + 1;

                let mut out = Vec::with_capacity(3 + seq_len * 2 + text_count * 2);
                out.push(prompt_len as i64);
                out.push(seq_len as i64);

                // input_ids
                out.push(self.cls_id);
                for &(id, _, _) in &prompt_tokens {
                    out.push(id);
                }
                out.push(self.sep_id);
                for &(id, _, _) in &text_tokens[..text_count] {
                    out.push(id);
                }
                out.push(self.sep_id);

                // token_type_ids
                out.resize(out.len() + prompt_len, 0);
                out.resize(out.len() + text_count + 1, 1);

                // offsets (text tokens only)
                out.push(text_count as i64);
                for &(_, s, e) in &text_tokens[..text_count] {
                    out.push(s as i64);
                    out.push(e as i64);
                }
                out
            }
        }
    }
}

pub fn create_tokenizer(vocab_txt: &str) -> i64 {
    let vocab = WordPieceVocab::from_vocab_txt(vocab_txt);
    let handle = NEXT_WP_HANDLE.fetch_add(1, Ordering::Relaxed);
    if let Ok(mut map) = registry().lock() {
        map.insert(handle, Arc::new(vocab));
        handle
    } else {
        0
    }
}

pub fn encode_packed(handle: i64, prompt: Option<&str>, text: &str, max_seq_len: usize) -> Option<Vec<i64>> {
    let tok = {
        let map = registry().lock().ok()?;
        map.get(&handle).cloned()?
    };
    Some(tok.encode_packed(prompt, text, max_seq_len))
}

pub fn free_tokenizer(handle: i64) {
    if handle > 0 {
        if let Ok(mut map) = registry().lock() {
            map.remove(&handle);
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn encodes_cjk_and_surrogate_offsets_accurately() {
        let vocab = "[PAD]\n[UNK]\n[CLS]\n[SEP]\n[MASK]\n萧\n炎\nhello\n";
        let h = create_tokenizer(vocab,);
        let text = "𠀀萧炎 Hello"; // 𠀀 is CJK Ext-B (2 UTF-16 code units!)
        let packed = encode_packed(h, None, text, 64).unwrap();
        let prompt_len = packed[0];
        let seq_len = packed[1] as usize;
        assert_eq!(prompt_len, 0);
        assert_eq!(seq_len, 6); // [CLS], 𠀀([UNK]), 萧, 炎, hello, [SEP]
        assert_eq!(&packed[2..8], &[2, 1, 5, 6, 7, 3]);
        let off_count = packed[2 + seq_len * 2] as usize;
        assert_eq!(off_count, 4);
        let offs = &packed[3 + seq_len * 2..];
        assert_eq!(&offs[0..8], &[0, 2, 2, 3, 3, 4, 5, 10]);
        free_tokenizer(h);
    }
}
