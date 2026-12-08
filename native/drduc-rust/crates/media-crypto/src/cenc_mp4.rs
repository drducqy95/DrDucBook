use std::fs::{self, OpenOptions};
use std::io::{self, Read, Seek, SeekFrom, Write};
use std::path::Path;

use aes::Aes128;
use ctr::cipher::{KeyIvInit, StreamCipher};
use memmap2::MmapMut;

type Aes128Ctr = ctr::Ctr128BE<Aes128>;

const MAX_IN_MEMORY_MMAP_BYTES: u64 = 512 * 1024 * 1024;
const MAX_BOX_COUNT_SANITY: usize = 5_000_000;

#[inline]
fn read_be_u16(buf: &[u8], off: usize) -> Option<u16> {
    let slice = buf.get(off..off + 2)?;
    Some(u16::from_be_bytes([slice[0], slice[1]]))
}

#[inline]
fn read_be_u32(buf: &[u8], off: usize) -> Option<u32> {
    let slice = buf.get(off..off + 4)?;
    Some(u32::from_be_bytes([slice[0], slice[1], slice[2], slice[3]]))
}

#[inline]
fn read_be_u64(buf: &[u8], off: usize) -> Option<u64> {
    let slice = buf.get(off..off + 8)?;
    Some(u64::from_be_bytes([
        slice[0], slice[1], slice[2], slice[3], slice[4], slice[5], slice[6], slice[7],
    ]))
}

fn find_box(buf: &[u8], start: usize, end: usize, tag: &[u8; 4]) -> Option<(usize, usize)> {
    let limit = end.min(buf.len());
    let mut pos = start;
    while pos + 8 <= limit {
        let raw_size = read_be_u32(buf, pos)?;
        let (header_len, box_size) = if raw_size == 1 {
            let ext = read_be_u64(buf, pos + 8)? as usize;
            (16usize, ext)
        } else {
            (8usize, raw_size as usize)
        };
        if box_size < header_len || pos.saturating_add(box_size) > limit {
            break;
        }
        if buf.get(pos + 4..pos + 8) == Some(tag.as_slice()) {
            return Some((pos, pos + box_size));
        }
        pos += box_size;
    }
    None
}

fn hex_nibble(b: u8) -> Option<u8> {
    match b {
        b'0'..=b'9' => Some(b - b'0'),
        b'a'..=b'f' => Some(b - b'a' + 10),
        b'A'..=b'F' => Some(b - b'A' + 10),
        _ => None,
    }
}

fn normalize_hex(input: &str) -> String {
    input
        .trim()
        .bytes()
        .filter(|&b| b != b'-')
        .map(|b| b.to_ascii_lowercase() as char)
        .collect()
}

fn hex_to_16_bytes(hex: &str) -> Option<[u8; 16]> {
    let clean = normalize_hex(hex);
    let bytes = clean.as_bytes();
    if bytes.len() != 32 {
        return None;
    }
    let mut out = [0u8; 16];
    for i in 0..16 {
        let hi = hex_nibble(bytes[i * 2])?;
        let lo = hex_nibble(bytes[i * 2 + 1])?;
        out[i] = (hi << 4) | lo;
    }
    Some(out)
}

fn bytes_to_hex_32(bytes: &[u8]) -> String {
    use std::fmt::Write;
    let mut s = String::with_capacity(bytes.len() * 2);
    for b in bytes {
        let _ = write!(&mut s, "{b:02x}");
    }
    s
}

pub fn extract_key(drm_keys: &str, default_kid_hex: Option<&str>) -> Option<[u8; 16]> {
    if drm_keys.trim().is_empty() {
        return None;
    }
    let mut pairs: Vec<(String, String)> = Vec::new();
    for raw_pair in drm_keys.split([',', ';']) {
        let trimmed = raw_pair.trim();
        if trimmed.is_empty() {
            continue;
        }
        let parts: Vec<&str> = trimmed.split(':').collect();
        if parts.len() >= 2 {
            pairs.push((normalize_hex(parts[0]), normalize_hex(parts[1])));
        } else if parts.len() == 1 && normalize_hex(parts[0]).len() == 32 {
            pairs.push((String::new(), normalize_hex(parts[0])));
        }
    }
    if pairs.is_empty() {
        return None;
    }
    let selected = match default_kid_hex.map(normalize_hex).filter(|s| !s.is_empty()) {
        Some(target_kid) => pairs
            .iter()
            .find(|(kid, _)| *kid == target_kid)
            .map(|(_, key)| key.as_str())
            .unwrap_or_else(|| pairs[0].1.as_str()),
        None => pairs[0].1.as_str(),
    };
    hex_to_16_bytes(selected)
}

#[derive(Clone, Debug)]
struct Subsample {
    clear_bytes: u16,
    enc_bytes: u32,
}

#[derive(Clone, Debug)]
struct SampleDecryptPlan {
    offset: u64,
    size: u32,
    iv: [u8; 16],
    subsamples: Option<Vec<Subsample>>,
}

struct TrackPlan {
    samples: Vec<SampleDecryptPlan>,
    key: [u8; 16],
}

fn parse_stsd_cenc_info(
    moov: &mut [u8],
    stsd_start: usize,
    stsd_end: usize,
) -> (Option<String>, usize) {
    let mut default_kid_hex: Option<String> = None;
    let mut default_iv_size = 8usize;

    let Some(stsd_count) = read_be_u32(moov, stsd_start + 12) else {
        return (None, 8);
    };
    let mut entry_pos = stsd_start + 16;

    for _ in 0..stsd_count.min(64) {
        if entry_pos + 8 > stsd_end {
            break;
        }
        let Some(entry_size) = read_be_u32(moov, entry_pos).map(|v| v as usize) else {
            break;
        };
        if entry_size < 8 || entry_pos + entry_size > stsd_end {
            break;
        }
        let fmt = [
            moov[entry_pos + 4],
            moov[entry_pos + 5],
            moov[entry_pos + 6],
            moov[entry_pos + 7],
        ];
        let entry_end = entry_pos + entry_size;

        // Standard ISO-BMFF offsets: VisualSampleEntry (+86) / AudioSampleEntry (+36), plus +8 fallback.
        let child_starts: &[usize] = if &fmt == b"encv" {
            &[entry_pos + 86, entry_pos + 8]
        } else if &fmt == b"enca" {
            &[entry_pos + 36, entry_pos + 8]
        } else {
            &[entry_pos + 8]
        };

        if &fmt == b"encv" || &fmt == b"enca" {
            for &cstart in child_starts {
                if cstart + 8 > entry_end {
                    continue;
                }
                if let Some((sinf_start, sinf_end)) = find_box(moov, cstart, entry_end, b"sinf") {
                    if let Some((frma_start, frma_end)) =
                        find_box(moov, sinf_start + 8, sinf_end, b"frma")
                    {
                        if frma_end >= frma_start + 12 {
                            let orig = [
                                moov[frma_start + 8],
                                moov[frma_start + 9],
                                moov[frma_start + 10],
                                moov[frma_start + 11],
                            ];
                            moov[entry_pos + 4..entry_pos + 8].copy_from_slice(&orig);
                        }
                    }
                    if let Some((schi_start, schi_end)) =
                        find_box(moov, sinf_start + 8, sinf_end, b"schi")
                    {
                        if let Some((tenc_start, tenc_end)) =
                            find_box(moov, schi_start + 8, schi_end, b"tenc")
                        {
                            if tenc_end >= tenc_start + 32 {
                                let iv_size = moov[tenc_start + 15] as usize;
                                if iv_size == 8 || iv_size == 16 {
                                    default_iv_size = iv_size;
                                }
                                default_kid_hex =
                                    Some(bytes_to_hex_32(&moov[tenc_start + 16..tenc_start + 32]));
                            }
                        }
                    }
                    break;
                }
            }
        }
        entry_pos += entry_size;
    }

    // Compatibility check if a producer placed `tenc` directly under `stsd`.
    if default_kid_hex.is_none() && stsd_end >= stsd_start + 8 {
        if let Some((tenc_start, tenc_end)) = find_box(moov, stsd_start + 8, stsd_end, b"tenc") {
            if tenc_end >= tenc_start + 28 {
                let iv_size = moov[tenc_start + 11] as usize;
                if iv_size == 8 || iv_size == 16 {
                    default_iv_size = iv_size;
                }
                default_kid_hex = Some(bytes_to_hex_32(&moov[tenc_start + 12..tenc_start + 28]));
            }
        }
    }

    (default_kid_hex, default_iv_size)
}

fn parse_track(
    moov: &mut [u8],
    trak_start: usize,
    trak_end: usize,
    drm_keys: &str,
) -> Option<TrackPlan> {
    let (mdia_start, mdia_end) = find_box(moov, trak_start, trak_end, b"mdia")?;
    let (minf_start, minf_end) = find_box(moov, mdia_start + 8, mdia_end, b"minf")?;
    let (stbl_start, stbl_end) = find_box(moov, minf_start + 8, minf_end, b"stbl")?;

    let (stsd_start, stsd_end) = find_box(moov, stbl_start + 8, stbl_end, b"stsd")?;
    let (stsz_start, stsz_end) = find_box(moov, stbl_start + 8, stbl_end, b"stsz")?;
    let (senc_start, senc_end) = find_box(moov, stbl_start + 8, stbl_end, b"senc")?;
    let (stsc_start, stsc_end) = find_box(moov, stbl_start + 8, stbl_end, b"stsc")?;

    let (default_kid_hex, default_iv_size) = parse_stsd_cenc_info(moov, stsd_start, stsd_end);
    let key = extract_key(drm_keys, default_kid_hex.as_deref())?;

    // Chunk offsets (`stco` 32-bit or `co64` 64-bit)
    let chunk_offsets: Vec<u64> =
        if let Some((stco_start, stco_end)) = find_box(moov, stbl_start + 8, stbl_end, b"stco") {
            let count = read_be_u32(moov, stco_start + 12)? as usize;
            if count > MAX_BOX_COUNT_SANITY || stco_start + 16 + count * 4 > stco_end {
                return None;
            }
            (0..count)
                .filter_map(|i| read_be_u32(moov, stco_start + 16 + i * 4).map(u64::from))
                .collect()
        } else if let Some((co64_start, co64_end)) =
            find_box(moov, stbl_start + 8, stbl_end, b"co64")
        {
            let count = read_be_u32(moov, co64_start + 12)? as usize;
            if count > MAX_BOX_COUNT_SANITY || co64_start + 16 + count * 8 > co64_end {
                return None;
            }
            (0..count)
                .filter_map(|i| read_be_u64(moov, co64_start + 16 + i * 8))
                .collect()
        } else {
            return None;
        };

    // `stsc` (sample-to-chunk)
    let stsc_count = read_be_u32(moov, stsc_start + 12)? as usize;
    if stsc_count == 0 || stsc_count > MAX_BOX_COUNT_SANITY || stsc_start + 16 + stsc_count * 12 > stsc_end {
        return None;
    }
    let mut first_chunk = Vec::with_capacity(stsc_count);
    let mut samples_per_chunk = Vec::with_capacity(stsc_count);
    for i in 0..stsc_count {
        first_chunk.push(read_be_u32(moov, stsc_start + 16 + i * 12)? as usize);
        samples_per_chunk.push(read_be_u32(moov, stsc_start + 20 + i * 12)? as usize);
    }

    // `stsz` (sample sizes)
    let uniform_size = read_be_u32(moov, stsz_start + 12)?;
    let sample_count = read_be_u32(moov, stsz_start + 16)? as usize;
    if sample_count > MAX_BOX_COUNT_SANITY {
        return None;
    }
    let sample_sizes: Vec<u32> = if uniform_size != 0 {
        vec![uniform_size; sample_count]
    } else {
        if stsz_start + 20 + sample_count * 4 > stsz_end {
            return None;
        }
        (0..sample_count)
            .filter_map(|i| read_be_u32(moov, stsz_start + 20 + i * 4))
            .collect()
    };

    // Compute sample byte offsets
    let mut sample_offsets = Vec::with_capacity(sample_count);
    let mut current_chunk = 0usize;
    let mut stsc_idx = 0usize;
    let mut samples_left_in_chunk = 0usize;
    let mut current_offset = 0u64;

    for &size in &sample_sizes {
        if samples_left_in_chunk == 0 {
            while stsc_idx + 1 < stsc_count && current_chunk + 1 >= first_chunk[stsc_idx + 1] {
                stsc_idx += 1;
            }
            samples_left_in_chunk = samples_per_chunk[stsc_idx];
            current_offset = *chunk_offsets.get(current_chunk)?;
            current_chunk += 1;
        }
        sample_offsets.push(current_offset);
        current_offset = current_offset.saturating_add(u64::from(size));
        samples_left_in_chunk -= 1;
    }

    // `senc` (sample encryption box)
    let senc_flags = read_be_u32(moov, senc_start + 8)? & 0x00FF_FFFF;
    let senc_count = read_be_u32(moov, senc_start + 12)? as usize;
    let has_subsamples = (senc_flags & 0x02) != 0;
    let mut senc_pos = senc_start + 16;

    let total_samples = sample_count.min(senc_count);
    let mut plans = Vec::with_capacity(total_samples);

    for i in 0..total_samples {
        if senc_pos + default_iv_size > senc_end {
            break;
        }
        let mut iv = [0u8; 16];
        iv[..default_iv_size].copy_from_slice(&moov[senc_pos..senc_pos + default_iv_size]);
        senc_pos += default_iv_size;

        let subsamples = if has_subsamples {
            let sub_count = read_be_u16(moov, senc_pos)? as usize;
            senc_pos += 2;
            let mut subs = Vec::with_capacity(sub_count);
            for _ in 0..sub_count {
                if senc_pos + 6 > senc_end {
                    break;
                }
                let clear_bytes = read_be_u16(moov, senc_pos)?;
                let enc_bytes = read_be_u32(moov, senc_pos + 2)?;
                senc_pos += 6;
                subs.push(Subsample {
                    clear_bytes,
                    enc_bytes,
                });
            }
            Some(subs)
        } else {
            None
        };

        plans.push(SampleDecryptPlan {
            offset: sample_offsets[i],
            size: sample_sizes[i],
            iv,
            subsamples,
        });
    }

    if plans.is_empty() {
        return None;
    }

    Some(TrackPlan { samples: plans, key })
}

fn find_top_level_moov(file: &mut fs::File, file_len: u64) -> io::Result<Option<(u64, usize)>> {
    let mut pos = 0u64;
    let mut hdr = [0u8; 16];
    while pos + 8 <= file_len {
        file.seek(SeekFrom::Start(pos))?;
        file.read_exact(&mut hdr[..8])?;
        let raw_size = u32::from_be_bytes([hdr[0], hdr[1], hdr[2], hdr[3]]) as u64;
        let tag = [hdr[4], hdr[5], hdr[6], hdr[7]];
        let (hdr_len, box_size) = if raw_size == 1 {
            if pos + 16 > file_len {
                break;
            }
            file.read_exact(&mut hdr[8..16])?;
            let ext = u64::from_be_bytes([
                hdr[8], hdr[9], hdr[10], hdr[11], hdr[12], hdr[13], hdr[14], hdr[15],
            ]);
            (16u64, ext)
        } else if raw_size == 0 {
            (8u64, file_len - pos)
        } else {
            (8u64, raw_size)
        };
        if box_size < hdr_len || pos + box_size > file_len {
            break;
        }
        if &tag == b"moov" {
            let moov_len = usize::try_from(box_size)
                .map_err(|_| io::Error::new(io::ErrorKind::InvalidData, "moov exceeds usize"))?;
            return Ok(Some((pos, moov_len)));
        }
        pos += box_size;
    }
    Ok(None)
}

fn apply_track_plans_to_slice(data: &mut [u8], plans: &[TrackPlan]) {
    for track in plans {
        for sample in &track.samples {
            let Ok(mut cipher) = Aes128Ctr::new_from_slices(&track.key, &sample.iv) else {
                continue;
            };
            match &sample.subsamples {
                Some(subs) => {
                    let mut cursor = sample.offset as usize;
                    for sub in subs {
                        cursor = cursor.saturating_add(sub.clear_bytes as usize);
                        let enc_len = sub.enc_bytes as usize;
                        if enc_len > 0 {
                            if let Some(target) = data.get_mut(cursor..cursor + enc_len) {
                                cipher.apply_keystream(target);
                            }
                            cursor = cursor.saturating_add(enc_len);
                        }
                    }
                }
                None => {
                    let start = sample.offset as usize;
                    let len = sample.size as usize;
                    if len > 0 {
                        if let Some(target) = data.get_mut(start..start + len) {
                            cipher.apply_keystream(target);
                        }
                    }
                }
            }
        }
    }
}

fn apply_track_plans_via_file(file: &mut fs::File, file_len: u64, plans: &[TrackPlan]) -> io::Result<()> {
    let mut scratch = Vec::<u8>::with_capacity(65_536);
    for track in plans {
        for sample in &track.samples {
            let Ok(mut cipher) = Aes128Ctr::new_from_slices(&track.key, &sample.iv) else {
                continue;
            };
            match &sample.subsamples {
                Some(subs) => {
                    let mut cursor = sample.offset;
                    for sub in subs {
                        cursor = cursor.saturating_add(u64::from(sub.clear_bytes));
                        let enc_len = sub.enc_bytes as usize;
                        if enc_len > 0 && cursor + enc_len as u64 <= file_len {
                            scratch.resize(enc_len, 0);
                            file.seek(SeekFrom::Start(cursor))?;
                            file.read_exact(&mut scratch)?;
                            cipher.apply_keystream(&mut scratch);
                            file.seek(SeekFrom::Start(cursor))?;
                            file.write_all(&scratch)?;
                            cursor = cursor.saturating_add(enc_len as u64);
                        }
                    }
                }
                None => {
                    let start = sample.offset;
                    let len = sample.size as usize;
                    if len > 0 && start + len as u64 <= file_len {
                        scratch.resize(len, 0);
                        file.seek(SeekFrom::Start(start))?;
                        file.read_exact(&mut scratch)?;
                        cipher.apply_keystream(&mut scratch);
                        file.seek(SeekFrom::Start(start))?;
                        file.write_all(&scratch)?;
                    }
                }
            }
        }
    }
    Ok(())
}

/// Parses CENC atoms (`moov -> trak -> ... -> stsd/senc/stsz/stco/co64`) and decrypts ClearKey
/// AES-128-CTR progressive MP4 files in a single native call.
pub fn decrypt_cenc_mp4_file(input_path: &Path, output_path: &Path, drm_keys: &str) -> bool {
    let Ok(mut in_file) = fs::File::open(input_path) else {
        return false;
    };
    let Ok(meta) = in_file.metadata() else {
        return false;
    };
    let file_len = meta.len();
    if file_len < 16 {
        return false;
    }

    let Ok(Some((moov_offset, moov_size))) = find_top_level_moov(&mut in_file, file_len) else {
        return false;
    };
    let mut moov_buf = vec![0u8; moov_size];
    if in_file.seek(SeekFrom::Start(moov_offset)).is_err()
        || in_file.read_exact(&mut moov_buf).is_err()
    {
        return false;
    }

    let mut plans = Vec::new();
    let mut curr = 8usize;
    while curr + 8 <= moov_size {
        let Some(box_size) = read_be_u32(&moov_buf, curr).map(|v| v as usize) else {
            break;
        };
        if box_size < 8 || curr + box_size > moov_size {
            break;
        }
        if &moov_buf[curr + 4..curr + 8] == b"trak" {
            if let Some(plan) = parse_track(&mut moov_buf, curr + 8, curr + box_size, drm_keys) {
                plans.push(plan);
            }
        }
        curr += box_size;
    }

    if plans.is_empty() {
        return false;
    }

    if fs::copy(input_path, output_path).is_err() {
        return false;
    }

    let Ok(mut out_file) = OpenOptions::new().read(true).write(true).open(output_path) else {
        return false;
    };

    // Write back patched `moov` (e.g., encv -> avc1/hvc1, enca -> mp4a).
    if out_file.seek(SeekFrom::Start(moov_offset)).is_err()
        || out_file.write_all(&moov_buf).is_err()
    {
        return false;
    }

    // Use zero-copy READ_WRITE mmap on 64-bit / moderate files; stream on huge files / 32-bit targets.
    if file_len <= MAX_IN_MEMORY_MMAP_BYTES && usize::try_from(file_len).is_ok() {
        // SAFETY: Output file was exclusively copied by this call; mapping spans [0..file_len) once.
        if let Ok(mut mmap) = unsafe { MmapMut::map_mut(&out_file) } {
            apply_track_plans_to_slice(&mut mmap, &plans);
            return mmap.flush().is_ok();
        }
    }

    apply_track_plans_via_file(&mut out_file, file_len, &plans).is_ok() && out_file.flush().is_ok()
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::time::{SystemTime, UNIX_EPOCH};

    fn make_box(tag: &[u8; 4], payload: &[u8]) -> Vec<u8> {
        let len = (8 + payload.len()) as u32;
        let mut out = Vec::with_capacity(len as usize);
        out.extend_from_slice(&len.to_be_bytes());
        out.extend_from_slice(tag);
        out.extend_from_slice(payload);
        out
    }

    fn make_full_box(tag: &[u8; 4], version: u8, flags: u32, payload: &[u8]) -> Vec<u8> {
        let mut body = Vec::with_capacity(4 + payload.len());
        let vf = ((u32::from(version)) << 24) | (flags & 0x00FF_FFFF);
        body.extend_from_slice(&vf.to_be_bytes());
        body.extend_from_slice(payload);
        make_box(tag, &body)
    }

    fn build_synthetic_cenc_mp4(key: [u8; 16], kid: [u8; 16], iv: [u8; 8], plain_sample: &[u8], clear_prefix: usize) -> Vec<u8> {
        // Encrypt mdat sample
        let mut full_iv = [0u8; 16];
        full_iv[..8].copy_from_slice(&iv);
        let mut mdat_payload = plain_sample.to_vec();
        let mut cipher = Aes128Ctr::new_from_slices(&key, &full_iv).unwrap();
        cipher.apply_keystream(&mut mdat_payload[clear_prefix..]);

        let ftyp = make_box(b"ftyp", b"isom\x00\x00\x02\x00isommp41");
        let mdat = make_box(b"mdat", &mdat_payload);
        let sample_offset = (ftyp.len() + 8) as u32;

        // Build VisualSampleEntry `encv` (78 bytes header + sinf)
        let mut frma_payload = Vec::new();
        frma_payload.extend_from_slice(b"avc1");
        let frma = make_box(b"frma", &frma_payload);

        let mut tenc_payload = vec![0u8; 20];
        tenc_payload[2] = 1; // isEncrypted
        tenc_payload[3] = 8; // default_Per_Sample_IV_Size
        tenc_payload[4..20].copy_from_slice(&kid);
        let tenc = make_full_box(b"tenc", 0, 0, &tenc_payload);
        let schi = make_box(b"schi", &tenc);
        let mut sinf_body = frma;
        sinf_body.extend_from_slice(&schi);
        let sinf = make_box(b"sinf", &sinf_body);

        let mut encv_body = vec![0u8; 78];
        encv_body[7] = 1; // data_reference_index
        encv_body.extend_from_slice(&sinf);
        let encv = make_box(b"encv", &encv_body);

        let mut stsd_payload = Vec::new();
        stsd_payload.extend_from_slice(&1u32.to_be_bytes());
        stsd_payload.extend_from_slice(&encv);
        let stsd = make_full_box(b"stsd", 0, 0, &stsd_payload);

        let mut stsc_payload = Vec::new();
        stsc_payload.extend_from_slice(&1u32.to_be_bytes());
        stsc_payload.extend_from_slice(&1u32.to_be_bytes());
        stsc_payload.extend_from_slice(&1u32.to_be_bytes());
        stsc_payload.extend_from_slice(&1u32.to_be_bytes());
        let stsc = make_full_box(b"stsc", 0, 0, &stsc_payload);

        let mut stsz_payload = Vec::new();
        stsz_payload.extend_from_slice(&(plain_sample.len() as u32).to_be_bytes());
        stsz_payload.extend_from_slice(&1u32.to_be_bytes());
        let stsz = make_full_box(b"stsz", 0, 0, &stsz_payload);

        let mut stco_payload = Vec::new();
        stco_payload.extend_from_slice(&1u32.to_be_bytes());
        stco_payload.extend_from_slice(&sample_offset.to_be_bytes());
        let stco = make_full_box(b"stco", 0, 0, &stco_payload);

        let mut senc_payload = Vec::new();
        senc_payload.extend_from_slice(&1u32.to_be_bytes()); // sample count
        senc_payload.extend_from_slice(&iv);
        senc_payload.extend_from_slice(&1u16.to_be_bytes()); // subsample count
        senc_payload.extend_from_slice(&(clear_prefix as u16).to_be_bytes());
        senc_payload.extend_from_slice(&((plain_sample.len() - clear_prefix) as u32).to_be_bytes());
        let senc = make_full_box(b"senc", 0, 0x02, &senc_payload);

        let mut stbl_body = stsd;
        stbl_body.extend_from_slice(&stsc);
        stbl_body.extend_from_slice(&stsz);
        stbl_body.extend_from_slice(&stco);
        stbl_body.extend_from_slice(&senc);
        let stbl = make_box(b"stbl", &stbl_body);
        let minf = make_box(b"minf", &stbl);
        let mdia = make_box(b"mdia", &minf);
        let trak = make_box(b"trak", &mdia);
        let moov = make_box(b"moov", &trak);

        let mut mp4 = ftyp;
        mp4.extend_from_slice(&mdat);
        mp4.extend_from_slice(&moov);
        mp4
    }

    #[test]
    fn decrypts_subsample_cenc_and_restores_avc1() {
        let key = [0x59u8; 16];
        let kid = [0x66u8; 16];
        let iv = [1u8, 2, 3, 4, 5, 6, 7, 8];
        let plain = b"\x00\x00\x00\x20\x65\x88clear_and_encrypted_nal_payload_bytes!!";
        let mp4 = build_synthetic_cenc_mp4(key, kid, iv, plain, 5);

        let nonce = SystemTime::now().duration_since(UNIX_EPOCH).unwrap().as_nanos();
        let in_path = std::env::temp_dir().join(format!("drduc_cenc_in_{nonce}.mp4"));
        let out_path = std::env::temp_dir().join(format!("drduc_cenc_out_{nonce}.mp4"));
        fs::write(&in_path, &mp4).unwrap();

        let drm_keys = format!("{}:{}", bytes_to_hex_32(&kid), bytes_to_hex_32(&key));
        assert!(decrypt_cenc_mp4_file(&in_path, &out_path, &drm_keys));

        let out_bytes = fs::read(&out_path).unwrap();
        let _ = fs::remove_file(&in_path);
        let _ = fs::remove_file(&out_path);

        assert_eq!(out_bytes.len(), mp4.len());
        // Sample inside mdat is restored to plain
        let mdat_pos = out_bytes.windows(4).position(|w| w == b"mdat").unwrap() + 4;
        assert_eq!(&out_bytes[mdat_pos..mdat_pos + plain.len()], plain);
        assert!(out_bytes.windows(4).any(|w| w == b"avc1"));
        assert!(!out_bytes.windows(4).any(|w| w == b"encv"));
    }
}
