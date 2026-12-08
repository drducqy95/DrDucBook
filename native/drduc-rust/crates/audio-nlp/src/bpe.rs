use std::collections::HashMap;
use std::sync::atomic::{AtomicI64, Ordering};
use std::sync::{Arc, Mutex, OnceLock};

pub const BOS_ID: i64 = 1;
pub const EOT_ID: i64 = 2;

struct ZeroTtsBpe {
    vocab: HashMap<String, i64>,
    sym_to_id: HashMap<String, u32>,
    sym_to_vocab_id: Vec<i64>,
    merges: HashMap<u64, (u32, u32)>,
    unk_id: i64,
}

static NEXT_BPE_HANDLE: AtomicI64 = AtomicI64::new(1);
static BPE_REGISTRY: OnceLock<Mutex<HashMap<i64, Arc<ZeroTtsBpe>>>> = OnceLock::new();

fn registry() -> &'static Mutex<HashMap<i64, Arc<ZeroTtsBpe>>> {
    BPE_REGISTRY.get_or_init(|| Mutex::new(HashMap::new()))
}

fn read_le_u32(data: &[u8], pos: &mut usize) -> Option<u32> {
    let slice = data.get(*pos..*pos + 4)?;
    *pos += 4;
    Some(u32::from_le_bytes([slice[0], slice[1], slice[2], slice[3]]))
}

fn read_le_i32(data: &[u8], pos: &mut usize) -> Option<i32> {
    let slice = data.get(*pos..*pos + 4)?;
    *pos += 4;
    Some(i32::from_le_bytes([slice[0], slice[1], slice[2], slice[3]]))
}

fn read_utf8<'a>(data: &'a [u8], pos: &mut usize) -> Option<&'a str> {
    let len = read_le_u32(data, pos)? as usize;
    let slice = data.get(*pos..*pos + len)?;
    *pos += len;
    std::str::from_utf8(slice).ok()
}

#[inline]
fn pair_key(left: u32, right: u32) -> u64 {
    ((left as u64) << 32) | (right as u64)
}

impl ZeroTtsBpe {
    fn from_binary(blob: &[u8], unk_id: i64) -> Option<Self> {
        let mut pos = 0usize;
        let vocab_count = read_le_u32(blob, &mut pos)? as usize;

        let mut vocab = HashMap::with_capacity(vocab_count);
        let mut sym_to_id = HashMap::with_capacity(vocab_count * 2);
        let mut sym_to_vocab_id = Vec::with_capacity(vocab_count * 2);

        let mut get_or_insert_sym = |s: &str, vocab_val: Option<i64>| -> u32 {
            if let Some(&existing) = sym_to_id.get(s) {
                if let Some(v) = vocab_val {
                    sym_to_vocab_id[existing as usize] = v;
                }
                return existing;
            }
            let id = sym_to_vocab_id.len() as u32;
            sym_to_id.insert(s.to_owned(), id);
            sym_to_vocab_id.push(vocab_val.unwrap_or(unk_id));
            id
        };

        for _ in 0..vocab_count {
            let token = read_utf8(blob, &mut pos)?;
            let id = i64::from(read_le_i32(blob, &mut pos)?);
            vocab.insert(token.to_owned(), id);
            get_or_insert_sym(token, Some(id));
        }

        let merge_count = read_le_u32(blob, &mut pos)? as usize;
        let mut merges = HashMap::with_capacity(merge_count);

        for rank in 0..merge_count {
            let left = read_utf8(blob, &mut pos)?;
            let right = read_utf8(blob, &mut pos)?;
            let l_sym = get_or_insert_sym(left, vocab.get(left).copied());
            let r_sym = get_or_insert_sym(right, vocab.get(right).copied());

            let mut merged = String::with_capacity(left.len() + right.len());
            merged.push_str(left);
            merged.push_str(right);
            let m_vocab = vocab.get(&merged).copied();
            let m_sym = get_or_insert_sym(&merged, m_vocab);

            merges.insert(pair_key(l_sym, r_sym), (rank as u32, m_sym));
        }

        Some(Self {
            vocab,
            sym_to_id,
            sym_to_vocab_id,
            merges,
            unk_id,
        })
    }

    #[inline]
    fn is_punct_or_symbol(ch: char) -> bool {
        let code = ch as u32;
        if matches!(
            ch,
            '!'..='/' | ':'..='@' | '['..='`' | '{'..='~' | '¡'..='¿' | '×' | '÷'
        ) {
            return true;
        }
        matches!(
            code,
            0x2000..=0x2BFF | 0x3000..=0x303F | 0xFE30..=0xFE6F | 0xFF01..=0xFF65
        )
    }

    fn normalize_whitespace_trimmed(nfc_text: &str) -> String {
        let mut out = String::with_capacity(nfc_text.len());
        let mut in_ws = true; // suppresses leading whitespace
        for ch in nfc_text.chars() {
            if ch.is_whitespace() {
                if !in_ws {
                    out.push(' ');
                    in_ws = true;
                }
            } else {
                out.push(ch);
                in_ws = false;
            }
        }
        if out.ends_with(' ') {
            out.pop();
        }
        out
    }

    fn encode_normalized(&self, nfc_text: &str, max_length: usize) -> Vec<i64> {
        let normalized = Self::normalize_whitespace_trimmed(nfc_text);
        if normalized.is_empty() {
            return vec![BOS_ID, EOT_ID];
        }

        let mut body: Vec<i64> = Vec::with_capacity(normalized.len().min(max_length) + 2);
        let mut curr: Vec<u32> = Vec::with_capacity(32);
        let mut next: Vec<u32> = Vec::with_capacity(32);
        let mut word_buf = String::with_capacity(32);
        let mut char_buf = [0u8; 4];

        let mut flush_word = |word: &mut String, out_body: &mut Vec<i64>| {
            if word.is_empty() || out_body.len() >= max_length {
                word.clear();
                return;
            }
            if word.chars().count() <= 1 {
                let id = self.vocab.get(word.as_str()).copied().unwrap_or(self.unk_id);
                out_body.push(id);
                word.clear();
                return;
            }

            let mut local_cbuf = [0u8; 4];
            curr.clear();
            for ch in word.chars() {
                let s = ch.encode_utf8(&mut local_cbuf);
                let sym = self.sym_to_id.get(s).copied().unwrap_or(u32::MAX);
                curr.push(sym);
            }

            while curr.len() >= 2 {
                let mut best_rank = u32::MAX;
                let mut best_pair = (0u32, 0u32, 0u32);
                for w in curr.windows(2) {
                    if w[0] == u32::MAX || w[1] == u32::MAX {
                        continue;
                    }
                    if let Some(&(rank, merged_sym)) = self.merges.get(&pair_key(w[0], w[1])) {
                        if rank < best_rank {
                            best_rank = rank;
                            best_pair = (w[0], w[1], merged_sym);
                        }
                    }
                }
                if best_rank == u32::MAX {
                    break;
                }
                next.clear();
                let mut i = 0;
                while i < curr.len() {
                    if i + 1 < curr.len() && curr[i] == best_pair.0 && curr[i + 1] == best_pair.1 {
                        next.push(best_pair.2);
                        i += 2;
                    } else {
                        next.push(curr[i]);
                        i += 1;
                    }
                }
                std::mem::swap(&mut curr, &mut next);
            }

            for &sym in &curr {
                if out_body.len() >= max_length {
                    break;
                }
                let id = if sym == u32::MAX {
                    self.unk_id
                } else {
                    self.sym_to_vocab_id[sym as usize]
                };
                out_body.push(id);
            }
            word.clear();
        };

        for ch in normalized.chars() {
            if body.len() >= max_length {
                break;
            }
            if ch.is_whitespace() || ch.is_numeric() || Self::is_punct_or_symbol(ch) {
                flush_word(&mut word_buf, &mut body);
                if body.len() >= max_length {
                    break;
                }
                let s = ch.encode_utf8(&mut char_buf);
                let id = self.vocab.get(s).copied().unwrap_or(self.unk_id);
                body.push(id);
            } else {
                word_buf.push(ch);
            }
        }
        flush_word(&mut word_buf, &mut body);

        let mut result = Vec::with_capacity(body.len() + 2);
        result.push(BOS_ID);
        result.extend_from_slice(&body);
        result.push(EOT_ID);
        result
    }
}

pub fn create_tokenizer(blob: &[u8], unk_id: i64) -> i64 {
    let Some(tok) = ZeroTtsBpe::from_binary(blob, unk_id) else {
        return 0;
    };
    let handle = NEXT_BPE_HANDLE.fetch_add(1, Ordering::Relaxed);
    if let Ok(mut map) = registry().lock() {
        map.insert(handle, Arc::new(tok));
        handle
    } else {
        0
    }
}

pub fn encode(handle: i64, nfc_text: &str, max_length: usize) -> Option<Vec<i64>> {
    let tok = {
        let map = registry().lock().ok()?;
        map.get(&handle).cloned()?
    };
    Some(tok.encode_normalized(nfc_text, max_length))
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

    fn pack_blob(vocab: &[(&str, i32)], merges: &[(&str, &str)]) -> Vec<u8> {
        let mut out = Vec::new();
        out.extend_from_slice(&(vocab.len() as u32).to_le_bytes());
        for &(k, v) in vocab {
            out.extend_from_slice(&(k.len() as u32).to_le_bytes());
            out.extend_from_slice(k.as_bytes());
            out.extend_from_slice(&v.to_le_bytes());
        }
        out.extend_from_slice(&(merges.len() as u32).to_le_bytes());
        for &(l, r) in merges {
            out.extend_from_slice(&(l.len() as u32).to_le_bytes());
            out.extend_from_slice(l.as_bytes());
            out.extend_from_slice(&(r.len() as u32).to_le_bytes());
            out.extend_from_slice(r.as_bytes());
        }
        out
    }

    #[test]
    fn bpe_merges_and_bounds_match() {
        let blob = pack_blob(
            &[("<unk>", 8), ("x", 10), ("i", 11), ("n", 12), ("xi", 20), ("xin", 21), (" ", 30), ("!", 31)],
            &[("x", "i"), ("xi", "n")],
        );
        let h = create_tokenizer(&blob, 8);
        assert!(h > 0);
        let ids = encode(h, "  xin  !  ", 512).unwrap();
        assert_eq!(ids, vec![1, 21, 30, 31, 2]);
        free_tokenizer(h);
    }
}
