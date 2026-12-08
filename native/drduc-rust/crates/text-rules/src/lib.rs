//! DictZip RFC-1952 random-access reader & Hybrid DFA ReplaceRules executor (Phase 05).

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
