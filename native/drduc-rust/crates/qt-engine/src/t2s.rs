//! Traditional-to-Simplified Chinese converter matching `ChineseUtils.t2s` + `fixT2sDict`.

use std::borrow::Cow;
use std::collections::HashMap;
use std::sync::OnceLock;

const T2S_TABLE_RAW: &str = include_str!("t2s_table.txt");

/// Exact exclude list from `app/src/main/java/io/legado/app/utils/ChineseUtils.kt`.
const EXCLUDE_KEYS: &[&str] = &[
    "槃",
    "划槳",
    "列根",
    "雪梨",
    "雪糕",
    "多士",
    "起司",
    "芝士",
    "沙芬",
    "母音",
    "华乐",
    "民乐",
    "晶元",
    "晶片",
    "映像",
    "明覆",
    "明瞭",
    "新力",
    "新喻",
    "零錢",
    "零钱",
    "離線",
    "碟片",
    "模組",
    "桌球",
    "案頭",
    "機車",
    "電漿",
    "鳳梨",
    "魔戒",
    "載入",
    "菲林",
    "整合",
    "變數",
    "解碼",
    "散钱",
    "插水",
    "房屋",
    "房价",
    "快取",
    "德士",
    "建立",
    "常式",
    "席丹",
    "布殊",
    "布希",
    "巴哈",
    "巨集",
    "夜学",
    "向量",
    "半形",
    "加彭",
    "列印",
    "函式",
    "全形",
    "光碟",
    "介面",
    "乳酪",
    "沈船",
    "永珍",
    "演化",
    "牛油",
    "相容",
    "磁碟",
    "規則",
    "酵素",
    "雷根",
    "饭盒",
    "路易斯",
    "非同步",
    "出租车",
    "周杰倫",
    "马铃薯",
    "馬鈴薯",
    "機械人",
    "電單車",
    "電扶梯",
    "音效卡",
    "飆車族",
    "點陣圖",
    "個入球",
    "顆進球",
    "沃尓沃",
    "晶片集",
    "斯瓦巴",
    "斜角巷",
    "战列舰",
    "快速面",
    "希特拉",
    "太空梭",
    "吐瓦魯",
    "吉布堤",
    "吉布地",
    "史太林",
    "南冰洋",
    "区域网",
    "波札那",
    "解析度",
    "酷洛米",
    "金夏沙",
    "魔獸紀元",
    "高空彈跳",
    "铁达尼号",
    "太空战士",
    "埃及妖后",
    "吉里巴斯",
    "附加元件",
    "魔鬼終結者",
    "純文字檔案",
    "奇幻魔法Melody",
    "列支敦斯登",
];

struct T2sDictionary {
    single_char: HashMap<char, &'static str>,
    multi_char: HashMap<char, Vec<(&'static str, &'static str)>>,
}

static T2S_DICT: OnceLock<T2sDictionary> = OnceLock::new();

fn dictionary() -> &'static T2sDictionary {
    T2S_DICT.get_or_init(|| {
        let mut single_char = HashMap::with_capacity(4096);
        let mut multi_char: HashMap<char, Vec<(&'static str, &'static str)>> =
            HashMap::with_capacity(2048);

        for line in T2S_TABLE_RAW.lines() {
            let line = line.trim();
            if line.is_empty() || line.starts_with('#') {
                continue;
            }
            let Some((key, val)) = line.split_once('=') else {
                continue;
            };
            if key.is_empty() || EXCLUDE_KEYS.contains(&key) {
                continue;
            }
            let mut chars = key.chars();
            let Some(first) = chars.next() else {
                continue;
            };
            if chars.next().is_none() {
                single_char.insert(first, val);
            } else {
                multi_char.entry(first).or_default().push((key, val));
            }
        }
        for list in multi_char.values_mut() {
            list.sort_by(|a, b| b.0.len().cmp(&a.0.len()));
        }
        T2sDictionary {
            single_char,
            multi_char,
        }
    })
}

/// Converts Traditional Chinese in `text` to Simplified Chinese using greedy longest-match,
/// matching `ChineseUtils.t2s` behavior with `fixT2sDict` exclusions.
pub fn to_simplified(text: &str) -> Cow<'_, str> {
    if text.is_empty() {
        return Cow::Borrowed(text);
    }
    let dict = dictionary();
    let bytes = text.as_bytes();
    let len = bytes.len();
    let mut i = 0;
    let mut out: Option<String> = None;

    while i < len {
        // Fast ASCII pass when no multi-char keys start with this ASCII byte.
        if bytes[i] < 0x80 {
            let ch = bytes[i] as char;
            if let Some(candidates) = dict.multi_char.get(&ch) {
                if let Some((key, val)) = candidates.iter().find(|&&(k, _)| text[i..].starts_with(k)) {
                    let buf = out.get_or_insert_with(|| {
                        let mut s = String::with_capacity(len);
                        s.push_str(&text[..i]);
                        s
                    });
                    buf.push_str(val);
                    i += key.len();
                    continue;
                }
            }
            if let Some(buf) = out.as_mut() {
                buf.push(ch);
            }
            i += 1;
            continue;
        }

        let ch = text[i..].chars().next().unwrap();
        let ch_len = ch.len_utf8();

        if let Some(candidates) = dict.multi_char.get(&ch) {
            if let Some((key, val)) = candidates.iter().find(|&&(k, _)| text[i..].starts_with(k)) {
                let buf = out.get_or_insert_with(|| {
                    let mut s = String::with_capacity(len);
                    s.push_str(&text[..i]);
                    s
                });
                buf.push_str(val);
                i += key.len();
                continue;
            }
        }

        if let Some(&mapped) = dict.single_char.get(&ch) {
            let buf = out.get_or_insert_with(|| {
                let mut s = String::with_capacity(len);
                s.push_str(&text[..i]);
                s
            });
            buf.push_str(mapped);
        } else if let Some(buf) = out.as_mut() {
            buf.push(ch);
        }
        i += ch_len;
    }

    match out {
        Some(s) => Cow::Owned(s),
        None => Cow::Borrowed(text),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn converts_traditional_and_respects_exclusions() {
        assert_eq!(to_simplified("萬剑歸宗").as_ref(), "万剑归宗");
        assert_eq!(
            to_simplified("第一卷 第百二十四章 萬剑歸宗").as_ref(),
            "第一卷 第百二十四章 万剑归宗"
        );
        // "槃" is in EXCLUDE_KEYS
        assert_eq!(to_simplified("涅槃").as_ref(), "涅槃");
    }
}
