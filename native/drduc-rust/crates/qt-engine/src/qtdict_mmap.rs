//! Zero-copy QTDCT001 binary dictionary reader (mmap file or DirectByteBuffer slice).
//!
//! Layout (`QTDCT001`, little-endian):
//! - `0..8`: `"QTDCT001"`
//! - `8..12`: format_version (`u32`, must be `1`)
//! - `12..16`: bucket_count (`u32`, power of two, `> 0`)
//! - `16..20`: entry_count (`u32`, `1 <= entry_count < bucket_count`)
//! - `20..24`: max_source_chars (`u32`, `1..=0xFFFF`)
//! - `24..28`: blob_offset (`u32`, `== 32 + bucket_count * 4`)
//! - `32..blob_offset`: `bucket_count` little-endian `u32` offsets (`0` = empty bucket)
//! - At each entry offset:
//!   - `+0..4`: `i32` FNV-1a 32-bit hash over UTF-16LE lowercase BMP code units
//!   - `+4..6`: `u16` source_length (in UTF-16 `Char` units)
//!   - `+6..8`: `u16` type (`1 = NAME`, `2 = PRONOUN`, `else = VIETPHRASE`)
//!   - `+8..12`: `i32` target_length (UTF-8 byte length)
//!   - `+12..+12 + source_length * 2`: UTF-16LE source code units
//!   - `+12 + source_length * 2 .. + target_length`: UTF-8 target bytes

use memmap2::Mmap;
use std::any::Any;
use std::borrow::Cow;
use std::fs::File;
use std::io::Read;
use std::path::Path;
use std::sync::Arc;

use crate::types::{
    clean_quick_dictionary_target_cow, is_definition_like_quick_dictionary_target, lowercase_u16,
    quick_dictionary_target_score, FNV_OFFSET_BASIS_I32, FNV_PRIME_I32, QT2020_SOURCE_PRIORITY,
    QuickDictType, TermMatch, TermSourceQuality,
};

const HEADER_SIZE: usize = 32;
const ENTRY_HEADER_SIZE: usize = 12;
const TYPE_OFFSET: usize = 6;
const TARGET_LENGTH_OFFSET: usize = 8;
const FORMAT_VERSION_OFFSET: usize = 8;
const BUCKET_COUNT_OFFSET: usize = 12;
const ENTRY_COUNT_OFFSET: usize = 16;
const MAX_SOURCE_CHARS_OFFSET: usize = 20;
const BLOB_OFFSET_OFFSET: usize = 24;
const FORMAT_VERSION: u32 = 1;
const MAX_TARGET_BYTES: usize = 1 << 20;
const MMAP_SAFE_THRESHOLD_BYTES: u64 = 512 * 1024 * 1024;
const MAGIC: &[u8; 8] = b"QTDCT001";

enum DictBacking {
    Mmap(Mmap),
    Owned(Vec<u8>),
    /// Raw memory pointer backed by an external `GlobalRef` (e.g., JVM `DirectByteBuffer`).
    DirectSlice {
        ptr: *const u8,
        len: usize,
        _owner: Arc<dyn Any + Send + Sync>,
    },
}

// SAFETY: `DirectSlice` points to immutable memory owned by `_owner` (`GlobalRef` to JVM ByteBuffer)
// which outlives `DictBacking`. No mutable aliasing occurs anywhere.
unsafe impl Send for DictBacking {}
unsafe impl Sync for DictBacking {}

impl DictBacking {
    #[inline]
    fn as_slice(&self) -> &[u8] {
        match self {
            DictBacking::Mmap(m) => m.as_ref(),
            DictBacking::Owned(v) => v.as_slice(),
            DictBacking::DirectSlice { ptr, len, .. } => unsafe {
                std::slice::from_raw_parts(*ptr, *len)
            },
        }
    }
}

pub struct QtDictMmap {
    backing: DictBacking,
    bucket_count: usize,
    max_source_chars: usize,
    first_source_chars: Box<[bool; 65536]>,
    lengths_mask_by_first_char: Box<[u64; 65536]>,
}

impl QtDictMmap {
    pub fn open_file(path: &Path) -> Result<Self, String> {
        let mut file = File::open(path).map_err(|e| format!("open qtdict failed: {e}"))?;
        let metadata = file
            .metadata()
            .map_err(|e| format!("stat qtdict failed: {e}"))?;
        let len = metadata.len();
        if len < HEADER_SIZE as u64 {
            return Err("QT2020 index is truncated".to_string());
        }
        let backing = if len <= MMAP_SAFE_THRESHOLD_BYTES {
            // SAFETY: File is opened read-only and never mutated concurrently by DrDucBook while loaded.
            let mmap = unsafe { Mmap::map(&file) }
                .map_err(|e| format!("mmap qtdict failed: {e}"))?;
            DictBacking::Mmap(mmap)
        } else {
            let mut buf = Vec::new();
            file.read_to_end(&mut buf)
                .map_err(|e| format!("read qtdict failed: {e}"))?;
            DictBacking::Owned(buf)
        };
        Self::from_backing(backing)
    }

    pub fn from_owned_bytes(bytes: Vec<u8>) -> Result<Self, String> {
        Self::from_backing(DictBacking::Owned(bytes))
    }

    /// # Safety
    /// `ptr..ptr+len` must point to valid, immutable, aligned-enough bytes representing a
    /// `QTDCT001` table for as long as `owner` lives.
    pub unsafe fn from_direct_slice(
        ptr: *const u8,
        len: usize,
        owner: Arc<dyn Any + Send + Sync>,
    ) -> Result<Self, String> {
        if ptr.is_null() || len < HEADER_SIZE {
            return Err("Invalid DirectByteBuffer for QTDCT001".to_string());
        }
        Self::from_backing(DictBacking::DirectSlice {
            ptr,
            len,
            _owner: owner,
        })
    }

    fn from_backing(backing: DictBacking) -> Result<Self, String> {
        let data = backing.as_slice();
        validate_qtdict_bytes(data)?;
        let bucket_count = read_u32_le(data, BUCKET_COUNT_OFFSET) as usize;
        let max_source_chars = read_u32_le(data, MAX_SOURCE_CHARS_OFFSET) as usize;

        let mut first_chars = vec![false; 65536].into_boxed_slice();
        let mut lengths_mask = vec![0u64; 65536].into_boxed_slice();

        for bucket in 0..bucket_count {
            let entry_offset = read_u32_le(data, HEADER_SIZE + bucket * 4) as usize;
            if entry_offset != 0 {
                if entry_offset + ENTRY_HEADER_SIZE > data.len() {
                    return Err("Corrupt entry offset in QTDCT001".to_string());
                }
                let source_length = read_u16_le(data, entry_offset + 4) as usize;
                if source_length > 0 {
                    let source_offset = entry_offset + ENTRY_HEADER_SIZE;
                    if source_offset + 2 > data.len() {
                        return Err("Corrupt source slice in QTDCT001".to_string());
                    }
                    let first_u16 = read_u16_le(data, source_offset);
                    let char_code = lowercase_u16(first_u16) as usize;
                    first_chars[char_code] = true;
                    if source_length < 63 {
                        lengths_mask[char_code] |= 1u64 << source_length;
                    } else {
                        lengths_mask[char_code] |= 1u64 << 62;
                    }
                }
            }
        }

        let first_source_chars: Box<[bool; 65536]> = first_chars
            .try_into()
            .map_err(|_| "box conversion failed".to_string())?;
        let lengths_mask_by_first_char: Box<[u64; 65536]> = lengths_mask
            .try_into()
            .map_err(|_| "box conversion failed".to_string())?;

        Ok(Self {
            backing,
            bucket_count,
            max_source_chars,
            first_source_chars,
            lengths_mask_by_first_char,
        })
    }

    pub fn max_source_chars(&self) -> usize {
        self.max_source_chars
    }

    pub fn all_matches_at_u16<'a>(
        &'a self,
        text_u16: &[u16],
        offset: usize,
        hash_scratch: &mut Vec<i32>,
        out: &mut Vec<TermMatch<'a>>,
    ) {
        let remaining = text_u16.len().saturating_sub(offset);
        let available = remaining.min(self.max_source_chars);
        if available == 0 {
            return;
        }
        let first_code = lowercase_u16(text_u16[offset]) as usize;
        if !self.first_source_chars[first_code] {
            return;
        }
        let length_mask = self.lengths_mask_by_first_char[first_code];
        if length_mask == 0 {
            return;
        }

        hash_scratch.clear();
        let mut hash = FNV_OFFSET_BASIS_I32;
        for length in 1..=available {
            let c = lowercase_u16(text_u16[offset + length - 1]) as i32;
            hash = (hash ^ c).wrapping_mul(FNV_PRIME_I32);
            hash_scratch.push(hash);
        }

        for length in (1..=available).rev() {
            if length < 63 && (length_mask & (1u64 << length)) == 0 {
                continue;
            }
            let h = hash_scratch[length - 1];
            if let Some(entry_offset) = self.find_entry(text_u16, offset, length, h) {
                if let Some((dict_type, source_quality, target_cow)) =
                    self.read_entry_payload(entry_offset, length)
                {
                    let source = Cow::Owned(crate::types::decode_u16_slice(
                        &text_u16[offset..offset + length],
                    ));
                    let target_score = quick_dictionary_target_score(target_cow.as_ref());
                    let is_def_like = is_definition_like_quick_dictionary_target(target_cow.as_ref());
                    out.push(TermMatch {
                        start: offset,
                        end_exclusive: offset + length,
                        source,
                        target: target_cow,
                        dict_type,
                        source_priority: QT2020_SOURCE_PRIORITY,
                        project_owned: false,
                        runtime_pos: None,
                        source_quality,
                        target_score,
                        is_def_like,
                    });
                }
            }
        }
    }

    pub fn contains_exact_u16(&self, key_u16: &[u16]) -> bool {
        if key_u16.is_empty() || key_u16.len() > self.max_source_chars {
            return false;
        }
        let hash = fnv1a_u16_lower(key_u16);
        self.find_entry(key_u16, 0, key_u16.len(), hash).is_some()
    }

    pub fn reviewed_name_at_u16<'a>(
        &'a self,
        key_u16: &[u16],
    ) -> Option<(Cow<'a, str>, QuickDictType)> {
        if key_u16.is_empty() || key_u16.len() > self.max_source_chars {
            return None;
        }
        let first_code = lowercase_u16(key_u16[0]) as usize;
        if !self.first_source_chars[first_code] {
            return None;
        }
        let hash = fnv1a_u16_lower(key_u16);
        let entry_offset = self.find_entry(key_u16, 0, key_u16.len(), hash)?;
        let (dict_type, _sq, target) = self.read_entry_payload(entry_offset, key_u16.len())?;
        if dict_type == QuickDictType::Name && !target.trim().is_empty() {
            Some((target, dict_type))
        } else {
            None
        }
    }

    #[inline]
    fn find_entry(&self, text_u16: &[u16], offset: usize, source_len: usize, hash: i32) -> Option<usize> {
        let data = self.backing.as_slice();
        let mask = self.bucket_count - 1;
        let mut bucket = (hash as usize) & mask;
        for _ in 0..self.bucket_count {
            let entry_offset = read_u32_le(data, HEADER_SIZE + bucket * 4) as usize;
            if entry_offset == 0 {
                return None;
            }
            if self.entry_matches(data, entry_offset, text_u16, offset, source_len, hash) {
                return Some(entry_offset);
            }
            bucket = (bucket + 1) & mask;
        }
        None
    }

    #[inline]
    fn entry_matches(
        &self,
        data: &[u8],
        entry_offset: usize,
        text_u16: &[u16],
        offset: usize,
        source_len: usize,
        hash: i32,
    ) -> bool {
        if entry_offset + ENTRY_HEADER_SIZE > data.len() {
            return false;
        }
        let stored_hash = read_i32_le(data, entry_offset);
        if stored_hash != hash {
            return false;
        }
        let stored_len = read_u16_le(data, entry_offset + 4) as usize;
        if stored_len != source_len {
            return false;
        }
        let source_offset = entry_offset + ENTRY_HEADER_SIZE;
        let needed_end = source_offset + source_len * 2;
        if needed_end > data.len() {
            return false;
        }
        for i in 0..source_len {
            let stored_u16 = read_u16_le(data, source_offset + i * 2);
            if stored_u16 != lowercase_u16(text_u16[offset + i]) {
                return false;
            }
        }
        true
    }

    fn read_entry_payload<'a>(
        &'a self,
        entry_offset: usize,
        source_len: usize,
    ) -> Option<(QuickDictType, TermSourceQuality, Cow<'a, str>)> {
        let data = self.backing.as_slice();
        let type_code = read_u16_le(data, entry_offset + TYPE_OFFSET);
        let dict_type = match type_code {
            1 => QuickDictType::Name,
            2 => QuickDictType::Pronoun,
            _ => QuickDictType::VietPhrase,
        };
        let source_quality = if dict_type == QuickDictType::Name {
            TermSourceQuality::CatalogName
        } else {
            TermSourceQuality::Legacy
        };
        let target_len = read_i32_le(data, entry_offset + TARGET_LENGTH_OFFSET);
        if target_len < 0 || (target_len as usize) > MAX_TARGET_BYTES {
            return None;
        }
        let target_start = entry_offset + ENTRY_HEADER_SIZE + source_len * 2;
        let target_end = target_start + target_len as usize;
        if target_end > data.len() {
            return None;
        }
        let raw_str = std::str::from_utf8(&data[target_start..target_end]).ok()?;
        let cleaned = clean_quick_dictionary_target_cow(raw_str);
        Some((dict_type, source_quality, cleaned))
    }
}

#[inline]
pub fn fnv1a_u16_lower(u16s: &[u16]) -> i32 {
    let mut hash = FNV_OFFSET_BASIS_I32;
    for &u in u16s {
        hash = (hash ^ (lowercase_u16(u) as i32)).wrapping_mul(FNV_PRIME_I32);
    }
    hash
}

fn validate_qtdict_bytes(data: &[u8]) -> Result<(), String> {
    if data.len() < HEADER_SIZE {
        return Err("QT2020 index is truncated".to_string());
    }
    if &data[0..8] != MAGIC {
        return Err("Invalid QT2020 index magic".to_string());
    }
    if read_u32_le(data, FORMAT_VERSION_OFFSET) != FORMAT_VERSION {
        return Err("Unsupported QT2020 index format".to_string());
    }
    let bucket_count = read_u32_le(data, BUCKET_COUNT_OFFSET) as usize;
    let entry_count = read_u32_le(data, ENTRY_COUNT_OFFSET) as usize;
    let max_source_chars = read_u32_le(data, MAX_SOURCE_CHARS_OFFSET) as usize;
    let blob_offset = read_u32_le(data, BLOB_OFFSET_OFFSET) as usize;

    if bucket_count == 0 || !bucket_count.is_power_of_two() {
        return Err("Invalid bucket_count in QTDCT001".to_string());
    }
    if entry_count == 0 || entry_count >= bucket_count {
        return Err("Invalid entry_count in QTDCT001".to_string());
    }
    if max_source_chars == 0 || max_source_chars > 0xFFFF {
        return Err("Invalid max_source_chars in QTDCT001".to_string());
    }
    if blob_offset != HEADER_SIZE + bucket_count * 4 || blob_offset >= data.len() {
        return Err("Invalid blob_offset in QTDCT001".to_string());
    }
    Ok(())
}

#[inline]
fn read_u16_le(data: &[u8], off: usize) -> u16 {
    u16::from_le_bytes([data[off], data[off + 1]])
}

#[inline]
fn read_u32_le(data: &[u8], off: usize) -> u32 {
    u32::from_le_bytes([data[off], data[off + 1], data[off + 2], data[off + 3]])
}

#[inline]
fn read_i32_le(data: &[u8], off: usize) -> i32 {
    i32::from_le_bytes([data[off], data[off + 1], data[off + 2], data[off + 3]])
}

#[cfg(test)]
pub(crate) fn build_test_qtdict(entries: &[(&str, &str, u16)]) -> Vec<u8> {
    let bucket_count = (entries.len() * 2).next_power_of_two().max(8);
    let blob_offset = HEADER_SIZE + bucket_count * 4;
    let mut buf = vec![0u8; blob_offset];
    buf[0..8].copy_from_slice(MAGIC);
    buf[FORMAT_VERSION_OFFSET..FORMAT_VERSION_OFFSET + 4].copy_from_slice(&FORMAT_VERSION.to_le_bytes());
    buf[BUCKET_COUNT_OFFSET..BUCKET_COUNT_OFFSET + 4].copy_from_slice(&(bucket_count as u32).to_le_bytes());
    buf[ENTRY_COUNT_OFFSET..ENTRY_COUNT_OFFSET + 4].copy_from_slice(&(entries.len() as u32).to_le_bytes());
    let max_chars = entries
        .iter()
        .map(|(s, _, _)| s.encode_utf16().count())
        .max()
        .unwrap_or(1) as u32;
    buf[MAX_SOURCE_CHARS_OFFSET..MAX_SOURCE_CHARS_OFFSET + 4].copy_from_slice(&max_chars.to_le_bytes());
    buf[BLOB_OFFSET_OFFSET..BLOB_OFFSET_OFFSET + 4].copy_from_slice(&(blob_offset as u32).to_le_bytes());

    let mask = bucket_count - 1;
    for &(source, target, entry_type) in entries {
        let lower_u16: Vec<u16> = source.encode_utf16().map(lowercase_u16).collect();
        let hash = fnv1a_u16_lower(&lower_u16);
        let mut bucket = (hash as usize) & mask;
        loop {
            let bucket_pos = HEADER_SIZE + bucket * 4;
            let cur = u32::from_le_bytes(buf[bucket_pos..bucket_pos + 4].try_into().unwrap());
            if cur == 0 {
                let entry_offset = buf.len() as u32;
                buf[bucket_pos..bucket_pos + 4].copy_from_slice(&entry_offset.to_le_bytes());
                break;
            }
            bucket = (bucket + 1) & mask;
        }
        let target_bytes = target.as_bytes();
        buf.extend_from_slice(&hash.to_le_bytes());
        buf.extend_from_slice(&(lower_u16.len() as u16).to_le_bytes());
        buf.extend_from_slice(&entry_type.to_le_bytes());
        buf.extend_from_slice(&(target_bytes.len() as i32).to_le_bytes());
        for &u in &lower_u16 {
            buf.extend_from_slice(&u.to_le_bytes());
        }
        buf.extend_from_slice(target_bytes);
    }
    buf
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn reads_qtdict_binary_zero_copy_with_fnv1a_utf16le() {
        let raw = build_test_qtdict(&[
            ("苏晓", "Tô Hiểu/tên khác", 1),
            ("天骄", "thiên kiêu", 0),
            ("天骄陨落", "thiên kiêu vẫn lạc", 0),
        ]);
        let dict = QtDictMmap::from_owned_bytes(raw).expect("valid qtdict");
        let text: Vec<u16> = "天骄陨落与苏晓".encode_utf16().collect();
        let mut scratch = Vec::new();
        let mut matches = Vec::new();
        dict.all_matches_at_u16(&text, 0, &mut scratch, &mut matches);
        assert_eq!(matches.len(), 2);
        assert_eq!(matches[0].target.as_ref(), "thiên kiêu vẫn lạc");
        assert_eq!(matches[1].target.as_ref(), "thiên kiêu");

        matches.clear();
        dict.all_matches_at_u16(&text, 5, &mut scratch, &mut matches);
        assert_eq!(matches.len(), 1);
        assert_eq!(matches[0].dict_type, QuickDictType::Name);
        assert_eq!(matches[0].target.as_ref(), "Tô Hiểu");
    }
}
