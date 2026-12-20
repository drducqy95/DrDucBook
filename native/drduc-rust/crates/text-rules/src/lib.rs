//! DictZip RFC-1952 random-access reader & Hybrid DFA ReplaceRules executor (P205 Phase 03).

pub mod dictzip;
pub mod replace_engine;

pub fn crate_ready() -> bool {
    true
}

#[cfg(test)]
mod tests {
    use super::dictzip::DictZipReader;
    use super::replace_engine::{
        decode_rules_binary, is_rust_compatible_rule, CompiledReplacePipeline, ReplaceRuleInput,
        RULE_FLAG_REGEX,
    };
    use std::io::Write;
    use std::path::PathBuf;

    fn write_synthetic_dictzip(path: &PathBuf, payload: &[u8], chlen: usize) {
        let chunks: Vec<Vec<u8>> = payload
            .chunks(chlen)
            .map(|c| miniz_oxide::deflate::compress_to_vec(c, 6))
            .collect();
        let chcnt = chunks.len();
        let slen = 6 + chcnt * 2;
        let xlen = 4 + slen;

        let mut f = std::fs::File::create(path).unwrap();
        // GZIP header with FEXTRA (0x04)
        f.write_all(&[0x1f, 0x8b, 0x08, 0x04, 0, 0, 0, 0, 0, 0x03]).unwrap();
        f.write_all(&(xlen as u16).to_le_bytes()).unwrap();
        f.write_all(b"RA").unwrap();
        f.write_all(&(slen as u16).to_le_bytes()).unwrap();
        f.write_all(&1u16.to_le_bytes()).unwrap(); // version 1
        f.write_all(&(chlen as u16).to_le_bytes()).unwrap();
        f.write_all(&(chcnt as u16).to_le_bytes()).unwrap();
        for c in &chunks {
            f.write_all(&(c.len() as u16).to_le_bytes()).unwrap();
        }
        for c in &chunks {
            f.write_all(c).unwrap();
        }
        f.flush().unwrap();
    }

    #[test]
    fn dictzip_random_access_and_cross_chunk_read() {
        let tmp = std::env::temp_dir().join("drduc_dictzip_unit_test.dict.dz");
        let payload: Vec<u8> = (0..10_000)
            .map(|i| b'A' + (i % 26) as u8)
            .collect();
        write_synthetic_dictzip(&tmp, &payload, 1024);

        let mut reader = DictZipReader::open(&tmp).unwrap();
        assert_eq!(reader.chlen, 1024);
        assert_eq!(reader.chcnt, 10);

        // Read across chunk boundary (chunk 0 -> chunk 2)
        let slice = reader.read_slice(900, 1500).unwrap();
        assert_eq!(&slice, &payload[900..2400]);

        // Re-read cached chunk (LRU hit)
        let cached = reader.read_slice(1024, 50).unwrap();
        assert_eq!(&cached, &payload[1024..1074]);

        let _ = std::fs::remove_file(&tmp);
    }

    #[test]
    fn replace_pipeline_batches_literals_preserves_order_and_rejects_unsupported() {
        let rules = vec![
            ReplaceRuleInput {
                pattern: "alpha".into(),
                replacement: "beta".into(),
                is_regex: false,
            },
            ReplaceRuleInput {
                pattern: "gamma".into(),
                replacement: "delta".into(),
                is_regex: false,
            },
            // Sequential dependency on earlier replacement "beta"
            ReplaceRuleInput {
                pattern: "beta".into(),
                replacement: "OMEGA".into(),
                is_regex: false,
            },
            ReplaceRuleInput {
                pattern: r"(\d+)章".into(),
                replacement: "Chương $1".into(),
                is_regex: true,
            },
        ];
        let pipeline = CompiledReplacePipeline::compile(&rules).unwrap();
        let res = pipeline.apply_with_matches("alpha gamma 12章");
        assert_eq!(res.text, "OMEGA delta Chương 12");
        assert_eq!(res.matched_indices, vec![0, 1, 2, 3]);

        let encoded = super::replace_engine::encode_apply_result_binary(&res);
        assert_eq!(u32::from_le_bytes(encoded[0..4].try_into().unwrap()), 4);
        assert_eq!(
            &encoded[4 + 4 * 4..],
            "OMEGA delta Chương 12".as_bytes()
        );

        let no_hit = pipeline.apply_with_matches("nothing matches here");
        assert_eq!(no_hit.text, "nothing matches here");
        assert!(no_hit.matched_indices.is_empty());

        assert!(!is_rust_compatible_rule("foo", "@js:result", false));
        assert!(!is_rust_compatible_rule(r"(?=foo)bar", "x", true));
        assert!(!is_rust_compatible_rule(r"(\w+)\s+\1", "$1", true));
        assert!(is_rust_compatible_rule(r"(\w+)", "$1!", true));
    }

    #[test]
    fn binary_rule_decoder_round_trips() {
        let mut buf = Vec::new();
        buf.extend_from_slice(&1u32.to_le_bytes());
        buf.extend_from_slice(&RULE_FLAG_REGEX.to_le_bytes());
        let pat = r"a\tb";
        let rep = "x\ny";
        buf.extend_from_slice(&(pat.len() as u32).to_le_bytes());
        buf.extend_from_slice(pat.as_bytes());
        buf.extend_from_slice(&(rep.len() as u32).to_le_bytes());
        buf.extend_from_slice(rep.as_bytes());

        let decoded = decode_rules_binary(&buf).unwrap();
        assert_eq!(decoded.len(), 1);
        assert!(decoded[0].is_regex);
        assert_eq!(decoded[0].pattern, pat);
        assert_eq!(decoded[0].replacement, rep);
    }
}
