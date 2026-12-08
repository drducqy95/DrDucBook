use std::sync::atomic::{AtomicBool, AtomicI64, Ordering};

const RATE_BYTES: usize = 136; // 1088 bits / 8 for Keccak-256 / SHA3-256

const RC: [u64; 24] = [
    0x0000_0000_0000_0001,
    0x0000_0000_0000_8082,
    0x8000_0000_0000_808a,
    0x8000_0000_8000_8000,
    0x0000_0000_0000_808b,
    0x0000_0000_8000_0001,
    0x8000_0000_8000_8081,
    0x8000_0000_0000_8009,
    0x0000_0000_0000_008a,
    0x0000_0000_0000_0088,
    0x0000_0000_8000_8009,
    0x0000_0000_8000_000a,
    0x0000_0000_8000_808b,
    0x8000_0000_0000_008b,
    0x8000_0000_0000_8089,
    0x8000_0000_0000_8003,
    0x8000_0000_0000_8002,
    0x8000_0000_0000_0080,
    0x0000_0000_0000_800a,
    0x8000_0000_8000_000a,
    0x8000_0000_8000_8081,
    0x8000_0000_0000_8080,
    0x0000_0000_8000_0001,
    0x8000_0000_8000_8008,
];

const ROT: [[u32; 5]; 5] = [
    [0, 36, 3, 41, 18],
    [1, 44, 10, 45, 2],
    [62, 6, 43, 15, 61],
    [28, 55, 25, 21, 56],
    [27, 20, 39, 8, 14],
];

#[inline]
fn keccak_permute(state: &mut [u64; 25], start_round: usize) {
    let mut c = [0u64; 5];
    let mut d = [0u64; 5];
    let mut b = [0u64; 25];

    for &rc in &RC[start_round..24] {
        for x in 0..5 {
            c[x] = state[x] ^ state[x + 5] ^ state[x + 10] ^ state[x + 15] ^ state[x + 20];
        }
        for x in 0..5 {
            d[x] = c[(x + 4) % 5] ^ c[(x + 1) % 5].rotate_left(1);
        }
        for (idx, lane) in state.iter_mut().enumerate() {
            *lane ^= d[idx % 5];
        }
        for x in 0..5 {
            for y in 0..5 {
                b[y + ((2 * x + 3 * y) % 5) * 5] = state[x + y * 5].rotate_left(ROT[x][y]);
            }
        }
        for y in 0..5 {
            let y5 = y * 5;
            for x in 0..5 {
                state[y5 + x] = b[y5 + x] ^ (!b[y5 + ((x + 1) % 5)] & b[y5 + ((x + 2) % 5)]);
            }
        }
        state[0] ^= rc;
    }
}

#[inline]
fn absorb_block(state: &mut [u64; 25], block: &[u8; RATE_BYTES]) {
    for i in 0..17 {
        let base = i * 8;
        let v = u64::from_le_bytes([
            block[base],
            block[base + 1],
            block[base + 2],
            block[base + 3],
            block[base + 4],
            block[base + 5],
            block[base + 6],
            block[base + 7],
        ]);
        state[i] ^= v;
    }
}

/// Computes `DeepSeekHashV1` digest (4 little-endian `u64` words) for arbitrary-length message.
pub fn compute_hash_words(input: &[u8], start_round: usize, pad_byte: u8) -> [u64; 4] {
    let mut state = [0u64; 25];
    let mut offset = 0;

    while input.len() - offset >= RATE_BYTES {
        let mut block = [0u8; RATE_BYTES];
        block.copy_from_slice(&input[offset..offset + RATE_BYTES]);
        absorb_block(&mut state, &block);
        keccak_permute(&mut state, start_round);
        offset += RATE_BYTES;
    }

    let mut last_block = [0u8; RATE_BYTES];
    let rem = input.len() - offset;
    last_block[..rem].copy_from_slice(&input[offset..]);
    last_block[rem] ^= pad_byte;
    last_block[RATE_BYTES - 1] ^= 0x80;

    absorb_block(&mut state, &last_block);
    keccak_permute(&mut state, start_round);

    [state[0], state[1], state[2], state[3]]
}

pub fn compute_hash_hex(input: &[u8], start_round: usize, pad_byte: u8) -> String {
    let words = compute_hash_words(input, start_round, pad_byte);
    let mut out = String::with_capacity(64);
    for w in words {
        for b in w.to_le_bytes() {
            use std::fmt::Write;
            let _ = write!(&mut out, "{b:02x}");
        }
    }
    out
}

pub fn parse_challenge_hex(hex: &str) -> Option<[u64; 4]> {
    let clean = hex.trim();
    if clean.len() != 64 {
        return None;
    }
    let bytes = clean.as_bytes();
    let mut raw = [0u8; 32];
    for i in 0..32 {
        let hi = hex_nibble(bytes[i * 2])?;
        let lo = hex_nibble(bytes[i * 2 + 1])?;
        raw[i] = (hi << 4) | lo;
    }
    let mut words = [0u64; 4];
    for i in 0..4 {
        let base = i * 8;
        words[i] = u64::from_le_bytes([
            raw[base],
            raw[base + 1],
            raw[base + 2],
            raw[base + 3],
            raw[base + 4],
            raw[base + 5],
            raw[base + 6],
            raw[base + 7],
        ]);
    }
    Some(words)
}

#[inline]
fn hex_nibble(b: u8) -> Option<u8> {
    match b {
        b'0'..=b'9' => Some(b - b'0'),
        b'a'..=b'f' => Some(b - b'a' + 10),
        b'A'..=b'F' => Some(b - b'A' + 10),
        _ => None,
    }
}

#[inline]
fn write_u64_ascii(mut value: u64, dest: &mut [u8]) -> usize {
    if value == 0 {
        dest[0] = b'0';
        return 1;
    }
    let mut tmp = [0u8; 20];
    let mut len = 0;
    while value > 0 {
        tmp[len] = b'0' + (value % 10) as u8;
        value /= 10;
        len += 1;
    }
    for i in 0..len {
        dest[i] = tmp[len - 1 - i];
    }
    len
}

fn search_range(
    prefix: &[u8],
    target: [u64; 4],
    start: u64,
    end: u64,
    start_round: usize,
    pad_byte: u8,
    found: &AtomicBool,
    answer: &AtomicI64,
) {
    let prefix_len = prefix.len();
    // Fast single-block zero-alloc path covers standard DeepSeek challenges (prefix + 20 digits < 136).
    if prefix_len + 20 < RATE_BYTES {
        let mut block = [0u8; RATE_BYTES];
        block[..prefix_len].copy_from_slice(prefix);

        let mut nonce = start;
        while nonce < end {
            if (nonce & 0xFF) == 0 && found.load(Ordering::Relaxed) {
                return;
            }
            let nlen = write_u64_ascii(nonce, &mut block[prefix_len..]);
            let total_len = prefix_len + nlen;
            block[total_len..RATE_BYTES].fill(0);
            block[total_len] ^= pad_byte;
            block[RATE_BYTES - 1] ^= 0x80;

            let mut state = [0u64; 25];
            absorb_block(&mut state, &block);
            keccak_permute(&mut state, start_round);

            if state[0] == target[0]
                && state[1] == target[1]
                && state[2] == target[2]
                && state[3] == target[3]
            {
                if answer
                    .compare_exchange(-1, nonce as i64, Ordering::SeqCst, Ordering::Relaxed)
                    .is_ok()
                {
                    found.store(true, Ordering::Release);
                }
                return;
            }
            nonce += 1;
        }
    } else {
        let mut buf = Vec::with_capacity(prefix_len + 24);
        buf.extend_from_slice(prefix);
        let mut digits = [0u8; 20];
        let mut nonce = start;
        while nonce < end {
            if (nonce & 0x3F) == 0 && found.load(Ordering::Relaxed) {
                return;
            }
            buf.truncate(prefix_len);
            let nlen = write_u64_ascii(nonce, &mut digits);
            buf.extend_from_slice(&digits[..nlen]);
            if compute_hash_words(&buf, start_round, pad_byte) == target {
                if answer
                    .compare_exchange(-1, nonce as i64, Ordering::SeqCst, Ordering::Relaxed)
                    .is_ok()
                {
                    found.store(true, Ordering::Release);
                }
                return;
            }
            nonce += 1;
        }
    }
}

fn run_parallel_pass(
    prefix: &[u8],
    target: [u64; 4],
    max_nonce: u64,
    start_round: usize,
    pad_byte: u8,
    workers: usize,
) -> Option<i64> {
    let total = max_nonce.saturating_add(1);
    let chunk_size = total.div_ceil(workers as u64).max(1);
    let found = AtomicBool::new(false);
    let answer = AtomicI64::new(-1);

    std::thread::scope(|scope| {
        for worker_idx in 0..workers {
            let start = (worker_idx as u64).saturating_mul(chunk_size);
            if start >= total {
                break;
            }
            let end = start.saturating_add(chunk_size).min(total);
            let found_ref = &found;
            let answer_ref = &answer;
            scope.spawn(move || {
                search_range(
                    prefix,
                    target,
                    start,
                    end,
                    start_round,
                    pad_byte,
                    found_ref,
                    answer_ref,
                );
            });
        }
    });

    let solved = answer.load(Ordering::Acquire);
    (solved >= 0).then_some(solved)
}

/// Solves a DeepSeekHashV1 PoW challenge using the exact 3-pass fallback sequence:
/// 1) 23 rounds (1..24), pad 0x06
/// 2) 23 rounds (1..24), pad 0x01
/// 3) 24 rounds (0..24), pad 0x06
/// Returns `-1` on invalid input or when no solution exists within `max(difficulty, 144_000)`.
pub fn solve_deepseek_pow(challenge_hex: &str, salt: &str, expire_at: i64, difficulty: i32) -> i64 {
    let Some(target) = parse_challenge_hex(challenge_hex) else {
        return -1;
    };
    let max_nonce = (difficulty.max(0) as u64).max(144_000);
    let prefix = format!("{salt}_{expire_at}_");
    let prefix_bytes = prefix.as_bytes();
    let workers = std::thread::available_parallelism()
        .map(|n| n.get())
        .unwrap_or(2)
        .clamp(2, 4);

    if let Some(nonce) = run_parallel_pass(prefix_bytes, target, max_nonce, 1, 0x06, workers) {
        return nonce;
    }
    if let Some(nonce) = run_parallel_pass(prefix_bytes, target, max_nonce, 1, 0x01, workers) {
        return nonce;
    }
    if let Some(nonce) = run_parallel_pass(prefix_bytes, target, max_nonce, 0, 0x06, workers) {
        return nonce;
    }
    -1
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn known_vector_pass1_23round_0x06() {
        let salt = "test_salt_abc";
        let expire_at = 1_783_681_627_181i64;
        let expected = 4289u64;
        let msg = format!("{salt}_{expire_at}_{expected}");
        let hex = compute_hash_hex(msg.as_bytes(), 1, 0x06);
        assert_eq!(hex.len(), 64);

        let solved = solve_deepseek_pow(&hex, salt, expire_at, 10_000);
        assert_eq!(solved, expected as i64);
    }

    #[test]
    fn fallback_pass2_23round_0x01() {
        let salt = "fallback_p2";
        let expire_at = 1_700_000_000_000i64;
        let expected = 317u64;
        let msg = format!("{salt}_{expire_at}_{expected}");
        let hex = compute_hash_hex(msg.as_bytes(), 1, 0x01);

        let solved = solve_deepseek_pow(&hex, salt, expire_at, 1_000);
        assert_eq!(solved, expected as i64);
    }

    #[test]
    fn fallback_pass3_24round_0x06() {
        let salt = "fallback_p3";
        let expire_at = 1_700_000_000_001i64;
        let expected = 912u64;
        let msg = format!("{salt}_{expire_at}_{expected}");
        let hex = compute_hash_hex(msg.as_bytes(), 0, 0x06);

        let solved = solve_deepseek_pow(&hex, salt, expire_at, 1_000);
        assert_eq!(solved, expected as i64);
    }

    #[test]
    fn invalid_hex_returns_negative_one() {
        assert_eq!(solve_deepseek_pow("not_hex", "s", 1, 100), -1);
    }
}
