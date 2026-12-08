pub mod bpe;
pub mod mel_dsp;
pub mod pcm_norm;
pub mod vieneu_rules;
pub mod wordpiece;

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
