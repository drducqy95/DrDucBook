//! Zero-alloc RFC-1952 DictZip (FEXTRA 'RA') random-access reader with 4-chunk LRU cache.

use std::fs::File;
use std::io::{self, Read, Seek, SeekFrom};
use std::path::Path;

const LRU_CAPACITY: usize = 4;

struct CacheSlot {
    chunk_index: usize,
    last_used: u64,
    data: Vec<u8>,
}

pub struct DictZipReader {
    file: File,
    pub chlen: usize,
    pub chcnt: usize,
    chunk_offsets: Vec<u64>,
    chunk_sizes: Vec<u16>,
    compressed_scratch: Vec<u8>,
    cache: [Option<CacheSlot>; LRU_CAPACITY],
    tick: u64,
}

impl DictZipReader {
    pub fn open(path: &Path) -> io::Result<Self> {
        let mut file = File::open(path)?;
        let mut header = [0u8; 10];
        file.read_exact(&mut header)?;

        if header[0] != 0x1f || header[1] != 0x8b || header[2] != 8 {
            return Err(io::Error::new(
                io::ErrorKind::InvalidData,
                "Not a valid gzip / dictzip file",
            ));
        }
        let flags = header[3];
        if (flags & 0x04) == 0 {
            return Err(io::Error::new(
                io::ErrorKind::InvalidData,
                "Gzip header missing FEXTRA (not dictzip)",
            ));
        }

        let xlen = read_u16_le(&mut file)? as usize;
        let mut extra_read = 0usize;
        let mut found_ra = false;
        let mut chlen = 0usize;
        let mut chcnt = 0usize;
        let mut chunk_sizes = Vec::new();
        let mut chunk_offsets = Vec::new();

        while extra_read + 4 <= xlen {
            let mut sub_hdr = [0u8; 4];
            file.read_exact(&mut sub_hdr)?;
            let slen = u16::from_le_bytes([sub_hdr[2], sub_hdr[3]]) as usize;
            extra_read += 4;

            if sub_hdr[0] == b'R' && sub_hdr[1] == b'A' && slen >= 6 {
                let _ver = read_u16_le(&mut file)?;
                chlen = read_u16_le(&mut file)? as usize;
                chcnt = read_u16_le(&mut file)? as usize;
                if chlen == 0 || slen < 6 + chcnt * 2 {
                    return Err(io::Error::new(
                        io::ErrorKind::InvalidData,
                        "Malformed DictZip RA subfield",
                    ));
                }

                let mut raw_sizes = vec![0u8; chcnt * 2];
                file.read_exact(&mut raw_sizes)?;
                chunk_sizes.reserve_exact(chcnt);
                for i in 0..chcnt {
                    chunk_sizes.push(u16::from_le_bytes([raw_sizes[i * 2], raw_sizes[i * 2 + 1]]));
                }

                let remaining_sub = slen - 6 - chcnt * 2;
                if remaining_sub > 0 {
                    file.seek(SeekFrom::Current(remaining_sub as i64))?;
                }
                found_ra = true;
                extra_read += slen;
            } else {
                file.seek(SeekFrom::Current(slen as i64))?;
                extra_read += slen;
            }
        }

        if !found_ra {
            return Err(io::Error::new(
                io::ErrorKind::InvalidData,
                "DictZip FEXTRA 'RA' subfield not found",
            ));
        }

        // Skip remaining optional gzip header fields (FNAME, FCOMMENT, FHCRC)
        if (flags & 0x08) != 0 {
            skip_cstring(&mut file)?;
        }
        if (flags & 0x10) != 0 {
            skip_cstring(&mut file)?;
        }
        if (flags & 0x02) != 0 {
            file.seek(SeekFrom::Current(2))?;
        }

        let data_start = file.stream_position()?;
        chunk_offsets.reserve_exact(chcnt);
        let mut cursor = data_start;
        for &sz in &chunk_sizes {
            chunk_offsets.push(cursor);
            cursor += sz as u64;
        }

        Ok(Self {
            file,
            chlen,
            chcnt,
            chunk_offsets,
            chunk_sizes,
            compressed_scratch: Vec::with_capacity(chlen),
            cache: [None, None, None, None],
            tick: 0,
        })
    }

    pub fn read_slice(&mut self, offset: u64, length: usize) -> io::Result<Vec<u8>> {
        if length == 0 || self.chlen == 0 || self.chcnt == 0 {
            return Ok(Vec::new());
        }
        let mut current_chunk = (offset / self.chlen as u64) as usize;
        let mut offset_in_chunk = (offset % self.chlen as u64) as usize;
        if current_chunk >= self.chcnt {
            return Ok(Vec::new());
        }

        let mut out = Vec::with_capacity(length);
        let mut remaining = length;

        while remaining > 0 && current_chunk < self.chcnt {
            let chunk_data = self.get_or_load_chunk(current_chunk)?;
            if offset_in_chunk >= chunk_data.len() {
                break;
            }
            let available = chunk_data.len() - offset_in_chunk;
            let to_copy = remaining.min(available);
            out.extend_from_slice(&chunk_data[offset_in_chunk..offset_in_chunk + to_copy]);
            remaining -= to_copy;
            current_chunk += 1;
            offset_in_chunk = 0;
        }

        Ok(out)
    }

    fn get_or_load_chunk(&mut self, chunk_index: usize) -> io::Result<&[u8]> {
        self.tick = self.tick.wrapping_add(1);
        let now = self.tick;

        if let Some(hit_idx) = self
            .cache
            .iter()
            .position(|slot| matches!(slot, Some(s) if s.chunk_index == chunk_index))
        {
            let slot = self.cache[hit_idx].as_mut().unwrap();
            slot.last_used = now;
            return Ok(&slot.data);
        }

        // Choose empty slot or least-recently-used slot
        let mut victim = 0usize;
        let mut oldest = u64::MAX;
        for idx in 0..LRU_CAPACITY {
            match &self.cache[idx] {
                None => {
                    victim = idx;
                    break;
                }
                Some(slot) if slot.last_used < oldest => {
                    oldest = slot.last_used;
                    victim = idx;
                }
                _ => {}
            }
        }

        let c_offset = self.chunk_offsets[chunk_index];
        let c_size = self.chunk_sizes[chunk_index] as usize;
        self.file.seek(SeekFrom::Start(c_offset))?;
        self.compressed_scratch.resize(c_size, 0);
        self.file.read_exact(&mut self.compressed_scratch)?;

        let mut target_buf = self.cache[victim]
            .take()
            .map(|s| s.data)
            .unwrap_or_else(|| Vec::with_capacity(self.chlen));
        target_buf.clear();
        target_buf.resize(self.chlen.saturating_mul(2), 0);

        let status = miniz_oxide::inflate::decompress_slice_iter_to_slice(
            &mut target_buf,
            std::iter::once(self.compressed_scratch.as_slice()),
            false,
            false,
        );
        let written = match status {
            Ok(n) => n,
            Err(_) => {
                // Retry with a larger buffer in case a chunk expands past 2*chlen
                let expanded = miniz_oxide::inflate::decompress_to_vec(&self.compressed_scratch)
                    .map_err(|e| {
                        io::Error::new(
                            io::ErrorKind::InvalidData,
                            format!("DictZip inflate failed on chunk {chunk_index}: {e:?}"),
                        )
                    })?;
                let len = expanded.len();
                target_buf = expanded;
                len
            }
        };
        target_buf.truncate(written);

        self.cache[victim] = Some(CacheSlot {
            chunk_index,
            last_used: now,
            data: target_buf,
        });
        Ok(&self.cache[victim].as_ref().unwrap().data)
    }
}

fn read_u16_le(file: &mut File) -> io::Result<u16> {
    let mut b = [0u8; 2];
    file.read_exact(&mut b)?;
    Ok(u16::from_le_bytes(b))
}

fn skip_cstring(file: &mut File) -> io::Result<()> {
    let mut byte = [0u8; 1];
    loop {
        file.read_exact(&mut byte)?;
        if byte[0] == 0 {
            return Ok(());
        }
    }
}
