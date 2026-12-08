//! Zero-heap QuickTranslator QTDCT001 engine, T2S, LuatNhan & DFA post-processor (Phase 04).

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
