/// Peak-normalizes `f32` PCM samples and quantizes to signed 16-bit PCM matching `AudiobookEncoder`.
pub fn normalize_pcm_to_i16(samples: &[f32]) -> Vec<i16> {
    if samples.is_empty() {
        return Vec::new();
    }
    let mut peak = 1.0f32;
    for &s in samples {
        let a = s.abs();
        if a > peak {
            peak = a;
        }
    }
    let inv_peak = 1.0f32 / peak;
    let scale = i16::MAX as f32;
    let mut out = Vec::with_capacity(samples.len());
    for &s in samples {
        let norm = (s * inv_peak).clamp(-1.0f32, 1.0f32);
        out.push((norm * scale) as i32 as i16);
    }
    out
}

/// Converts normalized `f32` PCM samples directly into Little-Endian 16-bit PCM bytes for WAV writing.
pub fn normalize_pcm_to_le_bytes(samples: &[f32]) -> Vec<u8> {
    let shorts = normalize_pcm_to_i16(samples);
    let mut out = Vec::with_capacity(shorts.len() * 2);
    for s in shorts {
        out.extend_from_slice(&s.to_le_bytes());
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn peak_normalization_clamps_spikes() {
        let input = [0.0f32, 0.5, -0.5, 2.0, -2.0];
        let out = normalize_pcm_to_i16(&input);
        assert_eq!(out, vec![0, 8191, -8191, 32767, -32767]);
    }
}
