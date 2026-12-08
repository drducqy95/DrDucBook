//! Rule-based Vietnamese Grapheme-to-Phoneme (G2P) fallback matching `VieNeuPhonemizer.kt`.
//! Preserves uniform primary stress `ˈ` (ERR_0091), dialogue ellipsis `, ` pause (ERR_0092),
//! and full Vietnamese syllable/initial/glide/nucleus/coda/tone rules.

const NUMBERS_VI: [&str; 10] = [
    "không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín",
];

fn decompose_tone_char(ch: char) -> Option<(char, u8)> {
    Some(match ch {
        'a' => ('a', 1), 'à' => ('a', 2), 'á' => ('a', 3), 'ả' => ('a', 4), 'ã' => ('a', 5), 'ạ' => ('a', 6),
        'ă' => ('ă', 1), 'ằ' => ('ă', 2), 'ắ' => ('ă', 3), 'ẳ' => ('ă', 4), 'ẵ' => ('ă', 5), 'ặ' => ('ă', 6),
        'â' => ('â', 1), 'ầ' => ('â', 2), 'ấ' => ('â', 3), 'ẩ' => ('â', 4), 'ẫ' => ('â', 5), 'ậ' => ('â', 6),
        'e' => ('e', 1), 'è' => ('e', 2), 'é' => ('e', 3), 'ẻ' => ('e', 4), 'ẽ' => ('e', 5), 'ẹ' => ('e', 6),
        'ê' => ('ê', 1), 'ề' => ('ê', 2), 'ế' => ('ê', 3), 'ể' => ('ê', 4), 'ễ' => ('ê', 5), 'ệ' => ('ê', 6),
        'i' => ('i', 1), 'ì' => ('i', 2), 'í' => ('i', 3), 'ỉ' => ('i', 4), 'ĩ' => ('i', 5), 'ị' => ('i', 6),
        'o' => ('o', 1), 'ò' => ('o', 2), 'ó' => ('o', 3), 'ỏ' => ('o', 4), 'õ' => ('o', 5), 'ọ' => ('o', 6),
        'ô' => ('ô', 1), 'ồ' => ('ô', 2), 'ố' => ('ô', 3), 'ổ' => ('ô', 4), 'ỗ' => ('ô', 5), 'ộ' => ('ô', 6),
        'ơ' => ('ơ', 1), 'ờ' => ('ơ', 2), 'ớ' => ('ơ', 3), 'ở' => ('ơ', 4), 'ỡ' => ('ơ', 5), 'ợ' => ('ơ', 6),
        'u' => ('u', 1), 'ù' => ('u', 2), 'ú' => ('u', 3), 'ủ' => ('u', 4), 'ũ' => ('u', 5), 'ụ' => ('u', 6),
        'ư' => ('ư', 1), 'ừ' => ('ư', 2), 'ứ' => ('ư', 3), 'ử' => ('ư', 4), 'ữ' => ('ư', 5), 'ự' => ('ư', 6),
        'y' => ('y', 1), 'ỳ' => ('y', 2), 'ý' => ('y', 3), 'ỷ' => ('y', 4), 'ỹ' => ('y', 5), 'ỵ' => ('y', 6),
        _ => return None,
    })
}

#[inline]
fn is_vowel_char(ch: char) -> bool {
    decompose_tone_char(ch).is_some()
}

#[inline]
fn is_vietnamese_accented_or_d(ch: char) -> bool {
    ch == 'đ' || matches!(decompose_tone_char(ch), Some((_, tone)) if tone > 1 || matches!(ch, 'ă'|'â'|'ê'|'ô'|'ơ'|'ư'))
}

#[inline]
fn is_basic_vowel(ch: char) -> bool {
    matches!(ch, 'a' | 'ă' | 'â' | 'e' | 'ê' | 'i' | 'o' | 'ô' | 'ơ' | 'u' | 'ư' | 'y')
}

fn read_three_digits(num: u64, is_highest: bool) -> String {
    let c = (num / 100) as usize;
    let b = ((num % 100) / 10) as usize;
    let a = (num % 10) as usize;
    let mut parts: Vec<String> = Vec::new();

    if c > 0 || !is_highest {
        parts.push(format!("{} trăm", NUMBERS_VI[c]));
    }

    if b > 1 {
        parts.push(format!("{} mươi", NUMBERS_VI[b]));
        match a {
            1 => parts.push("mốt".to_string()),
            4 => parts.push("tư".to_string()),
            5 => parts.push("lăm".to_string()),
            2 | 3 | 6..=9 => parts.push(NUMBERS_VI[a].to_string()),
            _ => {}
        }
    } else if b == 1 {
        parts.push("mười".to_string());
        if a == 5 {
            parts.push("lăm".to_string());
        } else if a > 0 {
            parts.push(NUMBERS_VI[a].to_string());
        }
    } else if c > 0 && a > 0 {
        parts.push("lẻ".to_string());
        parts.push(NUMBERS_VI[a].to_string());
    } else if a > 0 && is_highest && c == 0 {
        parts.push(NUMBERS_VI[a].to_string());
    }
    parts.join(" ").trim().to_string()
}

fn natural_number_to_vi(num: u64) -> String {
    if num <= 9 {
        return NUMBERS_VI[num as usize].to_string();
    }
    if num <= 99 {
        let chuc = (num / 10) as usize;
        let don_vi = (num % 10) as usize;
        let chuc_str = if chuc == 1 {
            "mười".to_string()
        } else {
            format!("{} mươi", NUMBERS_VI[chuc])
        };
        let dv_str = match don_vi {
            0 => "",
            1 => if chuc > 1 { "mốt" } else { "một" },
            4 => if chuc > 1 { "tư" } else { "bốn" },
            5 => "lăm",
            _ => NUMBERS_VI[don_vi],
        };
        return if dv_str.is_empty() {
            chuc_str
        } else {
            format!("{chuc_str} {dv_str}")
        };
    }

    let mut groups = Vec::new();
    let mut n = num;
    while n > 0 {
        groups.push(n % 1000);
        n /= 1000;
    }
    let scales = ["", "nghìn", "triệu", "tỷ", "nghìn tỷ"];
    let mut parts = Vec::new();
    for idx in (0..groups.len()).rev() {
        let g = groups[idx];
        if g > 0 {
            let g_str = read_three_digits(g, idx == groups.len() - 1);
            let scale = scales.get(idx).copied().unwrap_or("");
            if scale.is_empty() {
                parts.push(g_str);
            } else {
                parts.push(format!("{g_str} {scale}"));
            }
        }
    }
    let joined = parts.join(" ");
    let trimmed = joined.trim();
    if trimmed.is_empty() {
        num.to_string()
    } else {
        trimmed.to_string()
    }
}

fn acronym_spellout(ch: char) -> Option<&'static str> {
    Some(match ch {
        'A' => "Ây", 'B' => "Bi", 'C' => "Xi", 'D' => "Đi", 'E' => "I",
        'F' => "Ép", 'G' => "Gi", 'H' => "Hắt", 'I' => "Ai", 'J' => "Dây",
        'K' => "Cây", 'L' => "E lờ", 'M' => "Em", 'N' => "En", 'O' => "Ô",
        'P' => "Pi", 'Q' => "Quy", 'R' => "A", 'S' => "Ét", 'T' => "Ti",
        'U' => "U", 'V' => "Vê", 'W' => "Đớp lưu", 'X' => "Ích", 'Y' => "I",
        'Z' => "Dét",
        _ => return None,
    })
}

fn is_read_as_word_acronym(word: &str) -> bool {
    matches!(
        word,
        "FLAG" | "BOSS" | "BUFF" | "BUG" | "DROP" | "SOLO" | "VIP" | "PRO"
            | "TOP" | "MID" | "BOT" | "MAP" | "GAME" | "AUTO" | "LYNN"
    )
}

fn is_vietnamese_syllable(w: &str) -> bool {
    if w.is_empty() {
        return false;
    }
    if w.chars().any(|c| matches!(c, '-' | 'w' | 'f' | 'j' | 'z')) {
        return false;
    }
    if w.chars().any(is_vietnamese_accented_or_d) {
        return true;
    }
    let mut clusters = 0usize;
    let mut in_vowel = false;
    for ch in w.chars() {
        if is_basic_vowel(ch) {
            if !in_vowel {
                clusters += 1;
                in_vowel = true;
            }
        } else {
            in_vowel = false;
        }
    }
    if clusters != 1 {
        return false;
    }

    let leading: String = if w.starts_with("qu") || w.starts_with("gi") {
        w.chars().take(2).collect()
    } else {
        w.chars().take_while(|&c| !is_basic_vowel(c)).collect()
    };
    let valid_initial = matches!(
        leading.as_str(),
        "" | "b" | "c" | "ch" | "d" | "g" | "gh" | "gi" | "h" | "k" | "kh" | "l"
            | "m" | "n" | "ng" | "ngh" | "nh" | "p" | "ph" | "qu" | "r" | "s"
            | "t" | "th" | "tr" | "v" | "x"
    );
    if !valid_initial {
        return false;
    }

    let trailing_rev: String = w.chars().rev().take_while(|&c| !is_basic_vowel(c)).collect();
    let trailing: String = trailing_rev.chars().rev().collect();
    matches!(
        trailing.as_str(),
        "" | "c" | "ch" | "m" | "n" | "ng" | "nh" | "p" | "t"
    )
}

fn syllabify_foreign_word(word: &str) -> String {
    let mut clean = word
        .to_lowercase()
        .replace(['\'', '’'], "")
        .replace("ck", "k");
    // replace c([eiy]) -> s$1
    let mut ceiy = String::with_capacity(clean.len());
    let chars: Vec<char> = clean.chars().collect();
    for i in 0..chars.len() {
        if chars[i] == 'c' && i + 1 < chars.len() && matches!(chars[i + 1], 'e' | 'i' | 'y') {
            ceiy.push('s');
        } else {
            ceiy.push(chars[i]);
        }
    }
    clean = ceiy
        .replace('g', "ɡ")
        .replace('q', "k")
        .replace('x', "ks");
    if clean.is_empty() {
        return String::new();
    }
    let mapped = clean
        .replace("sh", "ʃ")
        .replace("ch", "tʃ")
        .replace("ph", "f")
        .replace("th", "t")
        .replace('j', "z");

    let is_v = |c: char| matches!(c, 'a' | 'e' | 'i' | 'o' | 'u' | 'y');
    let mut syllables: Vec<String> = Vec::new();
    let mut curr = String::new();
    for ch in mapped.chars() {
        curr.push(ch);
        if is_v(ch) {
            syllables.push(std::mem::take(&mut curr));
        }
    }
    if !curr.is_empty() {
        if let Some(last) = syllables.last_mut() {
            last.push_str(&curr);
        } else {
            syllables.push(curr);
        }
    }

    let out: Vec<String> = syllables
        .into_iter()
        .map(|syl| {
            if let Some(idx) = syl.find(is_v) {
                format!("{}ˈ{}", &syl[..idx], &syl[idx..])
            } else {
                syl
            }
        })
        .collect();
    out.join(" ")
}

#[inline]
fn format_syllable(initial: &str, nucleus: &str, final_cons: &str, tone: u8) -> String {
    let tone_str = match tone {
        2 => "2",
        3 => "ɜ",
        4 => "4",
        5 => "5",
        6 => "6",
        _ => "",
    };
    format!("{initial}ˈ{nucleus}{tone_str}{final_cons}")
}

fn phonemize_word(word: &str) -> String {
    if !is_vietnamese_syllable(word) {
        return syllabify_foreign_word(word);
    }

    let mut tone = 1u8;
    let mut base = String::with_capacity(word.len());
    for ch in word.chars() {
        if let Some((b, t)) = decompose_tone_char(ch) {
            base.push(b);
            if t > 1 {
                tone = t;
            }
        } else {
            base.push(ch);
        }
    }
    if base.is_empty() {
        return word.to_string();
    }

    let mut initial = String::new();
    let mut rest: &str = base.as_str();

    if let Some(r) = rest.strip_prefix("ngh") {
        initial.push('ŋ');
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ng") {
        initial.push('ŋ');
        rest = r;
    } else if let Some(r) = rest.strip_prefix("nh") {
        initial.push('ɲ');
        rest = r;
    } else if let Some(r) = rest.strip_prefix("th") {
        initial.push('t');
        rest = r;
    } else if let Some(r) = rest.strip_prefix("tr") {
        initial.push_str("tʃ");
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ch") {
        initial.push_str("tʃ");
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ph") {
        initial.push('f');
        rest = r;
    } else if let Some(r) = rest.strip_prefix("kh") {
        initial.push('x');
        rest = r;
    } else if let Some(r) = rest.strip_prefix("gh") {
        initial.push('ɣ');
        rest = r;
    } else if rest == "gi" {
        initial.push('z');
        rest = "";
    } else if let Some(r) = rest.strip_prefix("giê") {
        initial.push('z');
        // preserve "iê"
        let keep_offset = 'g'.len_utf8();
        rest = &rest[keep_offset..];
        let _ = r;
    } else if rest.starts_with("gi")
        && rest.chars().nth(2).is_some_and(is_vowel_char)
    {
        initial.push('z');
        rest = &rest[2..];
    } else if rest.starts_with("gin") {
        initial.push('z');
        rest = &rest[1..];
    } else if let Some(r) = rest.strip_prefix("qu") {
        initial.push_str("kw");
        rest = r;
    } else if let Some(r) = rest.strip_prefix('đ') {
        initial.push('ɗ');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('g') {
        initial.push('ɣ');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('d') {
        initial.push('z');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('r') {
        initial.push('ɹ');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('t') {
        initial.push_str("t̪");
        rest = r;
    } else if let Some(r) = rest.strip_prefix('x') {
        initial.push('s');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('s') {
        initial.push('s');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('c').or_else(|| rest.strip_prefix('k')) {
        initial.push('k');
        rest = r;
    } else if let Some(ch) = rest.chars().next() {
        if !is_vowel_char(ch) {
            initial.push(ch);
            rest = &rest[ch.len_utf8()..];
        }
    }

    if rest.is_empty() {
        return if initial == "z" && base.starts_with("gi") {
            format_syllable(&initial, "i", "", tone)
        } else {
            initial
        };
    }

    match rest {
        "anh" => return format_syllable(&initial, "e-", "ɲ", tone),
        "ach" => return format_syllable(&initial, "e-", "c", tone),
        "oanh" => return format_syllable(&format!("{initial}w"), "e-", "ɲ", tone),
        "oach" => return format_syllable(&format!("{initial}w"), "e-", "c", tone),
        "oa" => return format_syllable(&format!("{initial}w"), "aː", "", tone),
        "oe" => return format_syllable(&format!("{initial}w"), "ɛ", "", tone),
        "uê" => return format_syllable(&format!("{initial}w"), "e", "", tone),
        "uy" => return format_syllable(&format!("{initial}w"), "i", "", tone),
        "uơ" => return format_syllable(&format!("{initial}w"), "əː", "", tone),
        _ => {}
    }

    let mut glide = "";
    if ["oa", "oe", "oă", "uê", "uy", "uâ"]
        .iter()
        .any(|p| rest.starts_with(p))
        && rest.chars().count() >= 2
    {
        glide = "w";
        if let Some(first_ch) = rest.chars().next() {
            rest = &rest[first_ch.len_utf8()..];
        }
    }

    let mut nucleus = String::new();
    let mut final_cons = "";

    if let Some(r) = rest
        .strip_prefix("iê")
        .or_else(|| rest.strip_prefix("yê"))
        .or_else(|| rest.strip_prefix("ia"))
        .or_else(|| rest.strip_prefix("ya"))
    {
        nucleus.push_str("iɛ");
        rest = r;
    } else if let Some(r) = rest.strip_prefix("uô").or_else(|| rest.strip_prefix("ua")) {
        nucleus.push_str("uə");
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ươ").or_else(|| rest.strip_prefix("ưa")) {
        nucleus.push_str("yə");
        rest = r;
    } else if let Some(r) = rest.strip_prefix("uơ") {
        nucleus.push_str("əː");
        glide = "w";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ai") {
        nucleus.push_str("aː");
        final_cons = "j";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ay") {
        nucleus.push('a');
        final_cons = "j";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ây") {
        nucleus.push_str("əɪ");
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ao") {
        nucleus.push_str("aː");
        final_cons = "w";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("au") {
        nucleus.push('a');
        final_cons = "w";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("âu") {
        nucleus.push('ə');
        final_cons = "w";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ơi") {
        nucleus.push_str("əː");
        final_cons = "j";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ôi") {
        nucleus.push('o');
        final_cons = "j";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ui") {
        nucleus.push('u');
        final_cons = "j";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("ưi") {
        nucleus.push('y');
        final_cons = "j";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("êu") {
        nucleus.push('e');
        final_cons = "w";
        rest = r;
    } else if let Some(r) = rest.strip_prefix("iu") {
        nucleus.push('i');
        final_cons = "w";
        rest = r;
    } else if let Some(r) = rest.strip_prefix('ă') {
        nucleus.push('a');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('â') {
        nucleus.push('ə');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('ê') {
        nucleus.push('e');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('ô') {
        nucleus.push('o');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('ơ') {
        nucleus.push_str("əː");
        rest = r;
    } else if let Some(r) = rest.strip_prefix('ư') {
        nucleus.push('y');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('e') {
        nucleus.push('ɛ');
        rest = r;
    } else if let Some(r) = rest.strip_prefix("oo") {
        nucleus.push('ɔ');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('o') {
        nucleus.push('ɔ');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('i').or_else(|| rest.strip_prefix('y')) {
        nucleus.push('i');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('u') {
        nucleus.push('u');
        rest = r;
    } else if let Some(r) = rest.strip_prefix('a') {
        nucleus.push_str("aː");
        rest = r;
    } else if let Some(ch) = rest.chars().next() {
        nucleus.push(ch);
        rest = &rest[ch.len_utf8()..];
    }

    if final_cons.is_empty() && !rest.is_empty() {
        final_cons = match rest {
            "nh" => "ɲ",
            "ng" => "ŋ",
            "ch" => "c",
            "c" => if nucleus == "ɔ" || nucleus == "o" { "k" } else { "c" },
            "t" => "t̪",
            "p" => "p",
            "m" => "m",
            "n" => "n",
            "i" | "y" => "j",
            "o" | "u" => "w",
            _ => "",
        };
    }

    let combined_initial = format!("{initial}{glide}");
    format_syllable(&combined_initial, &nucleus, final_cons, tone)
}

fn expand_percent_slash_chapter_decimal(s: &str) -> String {
    // Pass A: (\d+)\s*% -> $1 phần trăm  and  (\d+)/(\d+) -> $1 trên $2
    let bytes = s.as_bytes();
    let mut pass1 = String::with_capacity(s.len() + 32);
    let mut i = 0;
    while i < bytes.len() {
        if bytes[i].is_ascii_digit() {
            let start = i;
            while i < bytes.len() && bytes[i].is_ascii_digit() {
                i += 1;
            }
            let num = &s[start..i];
            // check \s*%
            let mut j = i;
            while j < bytes.len() && bytes[j].is_ascii_whitespace() {
                j += 1;
            }
            if j < bytes.len() && bytes[j] == b'%' {
                pass1.push_str(num);
                pass1.push_str(" phần trăm");
                i = j + 1;
                continue;
            }
            if i < bytes.len() && bytes[i] == b'/' && i + 1 < bytes.len() && bytes[i + 1].is_ascii_digit() {
                let d2_start = i + 1;
                let mut d2_end = d2_start;
                while d2_end < bytes.len() && bytes[d2_end].is_ascii_digit() {
                    d2_end += 1;
                }
                pass1.push_str(num);
                pass1.push_str(" trên ");
                pass1.push_str(&s[d2_start..d2_end]);
                i = d2_end;
                continue;
            }
            pass1.push_str(num);
        } else {
            let ch = s[i..].chars().next().unwrap();
            pass1.push(ch);
            i += ch.len_utf8();
        }
    }

    // Pass B: (?i)Chương\s+(\d+)\s*: -> Chương $1, 
    let mut pass2 = String::with_capacity(pass1.len() + 16);
    let chars: Vec<(usize, char)> = pass1.char_indices().collect();
    let mut ci = 0;
    while ci < chars.len() {
        let byte_pos = chars[ci].0;
        let rem = &pass1[byte_pos..];
        if rem.len() >= "Chương".len() && rem.to_lowercase().starts_with("chương") {
            let after_kw = byte_pos + rem.chars().take(6).map(char::len_utf8).sum::<usize>();
            let mut cursor = after_kw;
            while cursor < pass1.len() && pass1[cursor..].starts_with(|c: char| c.is_whitespace()) {
                cursor += pass1[cursor..].chars().next().unwrap().len_utf8();
            }
            if cursor > after_kw && pass1.as_bytes().get(cursor).is_some_and(u8::is_ascii_digit) {
                let d_start = cursor;
                while pass1.as_bytes().get(cursor).is_some_and(u8::is_ascii_digit) {
                    cursor += 1;
                }
                let d_str = &pass1[d_start..cursor];
                let mut colon = cursor;
                while colon < pass1.len() && pass1[colon..].starts_with(|c: char| c.is_whitespace()) {
                    colon += pass1[colon..].chars().next().unwrap().len_utf8();
                }
                if pass1.as_bytes().get(colon) == Some(&b':') {
                    pass2.push_str("Chương ");
                    pass2.push_str(d_str);
                    pass2.push_str(", ");
                    let next_b = colon + 1;
                    while ci < chars.len() && chars[ci].0 < next_b {
                        ci += 1;
                    }
                    continue;
                }
            }
        }
        pass2.push(chars[ci].1);
        ci += 1;
    }

    // Pass C: (\d+)\s*[.,]\s*(\d+) -> $1 phẩy $2
    let pb = pass2.as_bytes();
    let mut pass3 = String::with_capacity(pass2.len() + 16);
    let mut k = 0;
    while k < pb.len() {
        if pb[k].is_ascii_digit() {
            let start = k;
            while k < pb.len() && pb[k].is_ascii_digit() {
                k += 1;
            }
            let num1 = &pass2[start..k];
            let mut j = k;
            while j < pb.len() && pb[j].is_ascii_whitespace() {
                j += 1;
            }
            if j < pb.len() && (pb[j] == b'.' || pb[j] == b',') {
                let mut m = j + 1;
                while m < pb.len() && pb[m].is_ascii_whitespace() {
                    m += 1;
                }
                if m < pb.len() && pb[m].is_ascii_digit() {
                    let d2_start = m;
                    while m < pb.len() && pb[m].is_ascii_digit() {
                        m += 1;
                    }
                    pass3.push_str(num1);
                    pass3.push_str(" phẩy ");
                    pass3.push_str(&pass2[d2_start..m]);
                    k = m;
                    continue;
                }
            }
            pass3.push_str(num1);
        } else {
            let ch = pass2[k..].chars().next().unwrap();
            pass3.push(ch);
            k += ch.len_utf8();
        }
    }
    pass3
}

fn expand_word_boundaries(text: &str) -> String {
    // Expand \b\d+\b numbers, then \b[A-Z]{2,5}\b acronyms
    let mut step1 = String::with_capacity(text.len() + 32);
    let mut iter = text.char_indices().peekable();
    let mut prev_is_word = false;

    while let Some((idx, ch)) = iter.next() {
        if ch.is_ascii_digit() && !prev_is_word {
            let mut end = idx + 1;
            while let Some(&(n_idx, n_ch)) = iter.peek() {
                if n_ch.is_ascii_digit() {
                    end = n_idx + 1;
                    iter.next();
                } else {
                    break;
                }
            }
            let next_is_word = iter
                .peek()
                .is_some_and(|&(_, nc)| nc.is_alphanumeric() || nc == '_');
            let slice = &text[idx..end];
            if !next_is_word {
                if let Ok(val) = slice.parse::<u64>() {
                    step1.push_str(&natural_number_to_vi(val));
                } else {
                    step1.push_str(slice);
                }
            } else {
                step1.push_str(slice);
            }
            prev_is_word = true;
            continue;
        }
        step1.push(ch);
        prev_is_word = ch.is_alphanumeric() || ch == '_';
    }

    let mut step2 = String::with_capacity(step1.len() + 16);
    let mut iter2 = step1.char_indices().peekable();
    let mut prev_word = false;
    while let Some((idx, ch)) = iter2.next() {
        if ch.is_ascii_uppercase() && !prev_word {
            let mut end = idx + 1;
            while let Some(&(n_idx, n_ch)) = iter2.peek() {
                if n_ch.is_ascii_uppercase() {
                    end = n_idx + 1;
                    iter2.next();
                } else {
                    break;
                }
            }
            let next_word = iter2
                .peek()
                .is_some_and(|&(_, nc)| nc.is_alphanumeric() || nc == '_');
            let tok = &step1[idx..end];
            if !next_word && (2..=5).contains(&tok.len()) && !is_read_as_word_acronym(tok) {
                let spelled: Vec<&str> = tok.chars().filter_map(acronym_spellout).collect();
                step2.push_str(&spelled.join(" "));
            } else {
                step2.push_str(tok);
            }
            prev_word = true;
            continue;
        }
        step2.push(ch);
        prev_word = ch.is_alphanumeric() || ch == '_';
    }
    step2
}

fn normalize_punctuation_stage(s: &str) -> String {
    // 1. (?:\s*\.\s*){2,}|\u2026+ -> ", "
    let mut step = String::with_capacity(s.len());
    let mut idx = 0;
    while idx < s.len() {
        let rest = &s[idx..];
        let ch = rest.chars().next().unwrap();
        if ch == '…' {
            while idx < s.len() && s[idx..].starts_with('…') {
                idx += '…'.len_utf8();
            }
            step.push_str(", ");
            continue;
        }
        if ch.is_whitespace() || ch == '.' {
            let mut scan = idx;
            let mut dots = 0usize;
            while scan < s.len() {
                let c = s[scan..].chars().next().unwrap();
                if c == '.' {
                    dots += 1;
                    scan += 1;
                } else if c.is_whitespace() {
                    scan += c.len_utf8();
                } else {
                    break;
                }
            }
            if dots >= 2 {
                step.push_str(", ");
                idx = scan;
                continue;
            }
        }
        step.push(ch);
        idx += ch.len_utf8();
    }

    // 2. Collapse comma next to punctuation marks and redundant commas before bracket/semicolon substitution
    let mut out = step;
    for p in ["!", "?", ".", ";", ":", "—", "–"] {
        while out.contains(&format!(", {p}")) || out.contains(&format!(",{p}")) || out.contains(&format!("{p} ,")) {
            out = out
                .replace(&format!(", {p}"), p)
                .replace(&format!(",{p}"), p)
                .replace(&format!("{p} ,"), p)
                .replace(&format!("{p},"), p);
        }
    }
    while out.contains(", ,") {
        out = out.replace(", ,", ", ");
    }
    while out.contains(",,") {
        out = out.replace(",,", ", ");
    }

    let mut s2 = out
        .replace('—', " - ")
        .replace('–', " - ")
        .replace('·', ", ")
        .replace('•', ", ")
        .replace('_', " ")
        .replace(['“', '”', '"', '‘', '’', '\''], " ")
        .replace([';', ':'], ", ")
        .replace(['(', ')', '[', ']', '{', '}'], ", ");

    let chars: Vec<char> = s2.chars().collect();
    let mut hyphen_fixed = String::with_capacity(s2.len());
    for i in 0..chars.len() {
        if chars[i] == '-'
            && i > 0
            && chars[i - 1].is_alphabetic()
            && i + 1 < chars.len()
            && chars[i + 1].is_alphabetic()
        {
            hyphen_fixed.push(' ');
        } else {
            hyphen_fixed.push(chars[i]);
        }
    }
    s2 = hyphen_fixed;
    s2
}

#[inline]
fn is_punct_token_char(ch: char) -> bool {
    matches!(ch, '.' | ',' | '!' | '?' | '-' | '·' | '•')
}

pub fn phonemize_rule_based(text: &str) -> String {
    if text.trim().is_empty() {
        return String::new();
    }

    let s = text
        .replace("[cười]", "①")
        .replace("[chuckle]", "①")
        .replace("[thở dài]", "②")
        .replace("[sigh]", "②")
        .replace("[hắng giọng]", "③")
        .replace("[clear throat]", "③")
        .replace("<|emotion_1|>", "①")
        .replace("<|emotion_2|>", "②")
        .replace("<|emotion_3|>", "③");

    let s = expand_percent_slash_chapter_decimal(&s);
    let s = expand_word_boundaries(&s);
    let s = normalize_punctuation_stage(&s);

    let mut out_tokens: Vec<String> = Vec::new();
    for raw_word in s.split_whitespace() {
        let mut w = raw_word;
        let mut prefix = String::new();
        let mut suffix = String::new();

        while let Some(first) = w.chars().next() {
            if is_punct_token_char(first) {
                prefix.push(first);
                w = &w[first.len_utf8()..];
            } else {
                break;
            }
        }
        while let Some(last) = w.chars().next_back() {
            if is_punct_token_char(last) {
                suffix.insert(0, last);
                w = &w[..w.len() - last.len_utf8()];
            } else {
                break;
            }
        }

        if !prefix.is_empty() {
            out_tokens.push(prefix);
        }
        if !w.is_empty() {
            if matches!(w, "①" | "②" | "③" | "-" | "." | "," | "!" | "?") {
                out_tokens.push(w.to_string());
            } else {
                out_tokens.push(phonemize_word(&w.to_lowercase()));
            }
        }
        if !suffix.is_empty() {
            out_tokens.push(suffix);
        }
    }

    let mut result = out_tokens.join(" ");
    result = result
        .replace(" .", ".")
        .replace(" ,", ",")
        .replace(" !", "!")
        .replace(" ?", "?");
    let collapsed: Vec<&str> = result.split_whitespace().collect();
    collapsed.join(" ").replace('ˌ', "ˈ")
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn vietnamese_syllables_and_err_0091_0092() {
        let out = phonemize_rule_based("Liên tục [cười] Chuyện gì... thế?");
        assert!(out.contains("lˈiɛn"));
        assert!(out.contains("t̪ˈu6c"));
        assert!(out.contains("①"));
        assert!(out.contains("zˈi2,"));
        assert!(!out.contains('ˌ'));
    }

    #[test]
    fn anh_ach_and_numbers_match() {
        let out = phonemize_rule_based("Chương 1: Tăng 10% chiến tranh");
        assert!(out.contains("tʃˈyəŋ mˈo6t̪,"));
        assert!(out.contains("mˈyə2j"));
        assert!(out.contains("tʃˈe-ɲ"));
    }
}
