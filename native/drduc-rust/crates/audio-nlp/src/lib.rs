//! Audio DSP (Mel-80, PCM normalization) & NLP/TTS tokenizers (Phase 03).

pub fn crate_ready() -> bool {
    true
}

#[cfg(test)]
mod tests {
    #[test]
    fn sanity() {
        assert!(super::crate_ready());
    }
}
