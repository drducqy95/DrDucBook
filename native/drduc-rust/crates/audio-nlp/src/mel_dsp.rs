use std::f64::consts::PI;
use realfft::RealFftPlanner;

pub const N_MELS: usize = 80;
pub const N_FFT: usize = 512;
pub const HOP_LENGTH: usize = 160;
const F_MIN: f64 = 20.0;
const F_MAX: f64 = 8000.0;

#[inline]
fn hz_to_mel(hz: f64) -> f64 {
    2595.0 * (1.0 + hz / 700.0).log10()
}

#[inline]
fn mel_to_hz(mel: f64) -> f64 {
    700.0 * (10.0f64.powf(mel / 2595.0) - 1.0)
}

fn create_mel_filterbank(sample_rate: i32) -> Vec<Vec<f64>> {
    let n_bins = N_FFT / 2 + 1;
    let sr = if sample_rate > 0 { sample_rate as f64 } else { 16000.0 };
    let min_mel = hz_to_mel(F_MIN);
    let max_mel = hz_to_mel(F_MAX);

    let mut bin_points = [0usize; N_MELS + 2];
    for (i, slot) in bin_points.iter_mut().enumerate() {
        let mel = min_mel + (i as f64) * (max_mel - min_mel) / ((N_MELS + 1) as f64);
        let hz = mel_to_hz(mel);
        let bin = (((N_FFT + 1) as f64) * hz / sr) as isize;
        *slot = bin.clamp(0, (N_FFT / 2) as isize) as usize;
    }

    let mut filters = vec![vec![0.0f64; n_bins]; N_MELS];
    for m in 0..N_MELS {
        let left = bin_points[m];
        let center = bin_points[m + 1];
        let right = bin_points[m + 2];

        if center > left {
            let denom = (center - left) as f64;
            for k in left..center {
                filters[m][k] = (k - left) as f64 / denom;
            }
        }
        if right > center {
            let denom = (right - center) as f64;
            for k in center..right {
                filters[m][k] = (right - k) as f64 / denom;
            }
        }
    }
    filters
}

/// Computes the 80-channel Log-Mel Spectrogram matching `AudioFeatureExtractor.computeMelSpectrogram`.
pub fn compute_mel_spectrogram(samples: &[f32], sample_rate: i32) -> Vec<f32> {
    if samples.is_empty() {
        return vec![0.0f32; N_MELS];
    }

    let num_frames = (((samples.len() as isize) - (N_FFT as isize)) / (HOP_LENGTH as isize) + 1)
        .max(1) as usize;

    let mut window = [0.0f64; N_FFT];
    for (n, w) in window.iter_mut().enumerate() {
        *w = 0.5 - 0.5 * (2.0 * PI * (n as f64) / (N_FFT as f64)).cos();
    }

    let mel_filters = create_mel_filterbank(sample_rate);
    let mut planner = RealFftPlanner::<f64>::new();
    let r2c = planner.plan_fft_forward(N_FFT);

    let mut input_buf = r2c.make_input_vec();
    let mut spectrum = r2c.make_output_vec();
    let mut scratch = r2c.make_scratch_vec();
    let mut power_spec = [0.0f64; N_FFT / 2 + 1];
    let mut mel_data = vec![0.0f32; num_frames * N_MELS];

    for frame_idx in 0..num_frames {
        let start_sample = frame_idx * HOP_LENGTH;
        for n in 0..N_FFT {
            let sample_val = samples.get(start_sample + n).copied().unwrap_or(0.0) as f64;
            input_buf[n] = sample_val * window[n];
        }

        let _ = r2c.process_with_scratch(&mut input_buf, &mut spectrum, &mut scratch);

        for (k, c) in spectrum.iter().enumerate() {
            power_spec[k] = c.re * c.re + c.im * c.im;
        }

        let out_offset = frame_idx * N_MELS;
        for m in 0..N_MELS {
            let filter = &mel_filters[m];
            let mut energy = 0.0f64;
            for k in 0..=N_FFT / 2 {
                energy += power_spec[k] * filter[k];
            }
            mel_data[out_offset + m] = energy.max(1e-5).ln() as f32;
        }
    }

    // Zero-mean feature normalization per Mel channel across time frames
    for m in 0..N_MELS {
        let mut sum = 0.0f64;
        for t in 0..num_frames {
            sum += mel_data[t * N_MELS + m] as f64;
        }
        let mean = (sum / (num_frames as f64)) as f32;
        for t in 0..num_frames {
            mel_data[t * N_MELS + m] -= mean;
        }
    }

    mel_data
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn empty_samples_returns_single_zero_frame() {
        let out = compute_mel_spectrogram(&[], 16000);
        assert_eq!(out.len(), N_MELS);
        assert!(out.iter().all(|&v| v == 0.0));
    }

    #[test]
    fn sine_wave_mel_has_zero_mean_per_channel() {
        let sr = 16000;
        let samples: Vec<f32> = (0..3200)
            .map(|i| (2.0 * std::f32::consts::PI * 440.0 * (i as f32) / (sr as f32)).sin() * 0.5)
            .collect();
        let mel = compute_mel_spectrogram(&samples, sr);
        let frames = mel.len() / N_MELS;
        assert!(frames > 1);
        for m in 0..N_MELS {
            let mean: f32 = (0..frames).map(|t| mel[t * N_MELS + m]).sum::<f32>() / (frames as f32);
            assert!(mean.abs() < 1e-5, "Channel {m} mean not ~0: {mean}");
        }
    }
}
