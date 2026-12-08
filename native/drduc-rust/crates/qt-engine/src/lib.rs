//! Zero-heap QuickTranslator `QTDCT001` engine, T2S, LuatNhan & DFA post-processor (Phase 04).

pub mod lexical_dp;
pub mod luat_nhan;
pub mod mapped_utf16;
pub mod normalize;
pub mod overlay_trie;
pub mod post_polish;
pub mod qt2025_runtime;
pub mod qtdict_mmap;
pub mod t2s;
pub mod types;

use std::any::Any;
use std::path::Path;
use std::sync::Arc;

pub use mapped_utf16::{
    han_viet, translate_chapter, translate_chapter_mapped, FLAG_SKIP_NORMALIZE,
};
pub use normalize::normalize_raw_chinese_source;
pub use overlay_trie::{
    close_pack, free_overlay, get_overlay, get_pack, register_overlay, register_pack,
    ProjectOverlay, QtPack,
};
pub use qtdict_mmap::QtDictMmap;
pub use types::QtMappedOutput;

pub fn crate_ready() -> bool {
    true
}

pub fn open_pack_from_file(file_path: Option<&str>, metadata_tsv: &str) -> Result<i64, String> {
    let base_dict = match file_path {
        Some(p) if !p.trim().is_empty() => Some(QtDictMmap::open_file(Path::new(p))?),
        _ => None,
    };
    let pack = Arc::new(QtPack::from_parts(base_dict, metadata_tsv));
    Ok(register_pack(pack))
}

/// # Safety
/// `ptr..ptr+len` (when non-null) must remain valid and immutable for the lifetime of `owner`.
pub unsafe fn open_pack_from_direct_buffer(
    ptr: *const u8,
    len: usize,
    owner: Option<Arc<dyn Any + Send + Sync>>,
    metadata_tsv: &str,
) -> Result<i64, String> {
    let base_dict = match (ptr.is_null(), owner) {
        (false, Some(own)) if len > 0 => Some(QtDictMmap::from_direct_slice(ptr, len, own)?),
        _ => None,
    };
    let pack = Arc::new(QtPack::from_parts(base_dict, metadata_tsv));
    Ok(register_pack(pack))
}

pub fn compile_project_overlay(
    pack_handle: i64,
    project_terms_tsv: &str,
    custom_phonetics_tsv: &str,
) -> Result<i64, String> {
    let pack = get_pack(pack_handle).ok_or_else(|| "Invalid qtPackHandle".to_string())?;
    let overlay = Arc::new(ProjectOverlay::compile(
        &pack,
        project_terms_tsv,
        custom_phonetics_tsv,
    ));
    Ok(register_overlay(overlay))
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::qtdict_mmap::build_test_qtdict;

    #[test]
    fn full_pipeline_golden_differential_cases() {
        let dict_bytes = build_test_qtdict(&[
            ("苏晓", "Tô Hiểu", 1),
            ("冷冽", "lạnh lẽo", 0),
            ("目光", "ánh mắt", 0),
        ]);
        let base_dict = QtDictMmap::from_owned_bytes(dict_bytes).unwrap();
        let pack = Arc::new(QtPack::from_parts(Some(base_dict), ""));
        let pack_h = register_pack(pack.clone());
        let overlay_h = compile_project_overlay(pack_h, "", "").unwrap();
        let ov = get_overlay(overlay_h).unwrap();

        let t1 = translate_chapter(&pack, &ov, "冷冽的目光", 0);
        assert!(t1.to_lowercase().contains("ánh mắt lạnh lẽo"), "got: {t1}");
        assert!(!t1.to_lowercase().contains("của"), "got: {t1}");

        let ov_verb_h = compile_project_overlay(
            pack_h,
            "装有\tchứa\tVIETPHRASE\n衣冠\ty quan\tVIETPHRASE\n棺椁\tquan quách\tVIETPHRASE\n",
            "",
        )
        .unwrap();
        let ov_verb = get_overlay(ov_verb_h).unwrap();
        let t2 = translate_chapter(&pack, &ov_verb, "裝有衣冠的棺槨", 0);
        assert!(t2.to_lowercase().contains("quan quách chứa y quan"), "got: {t2}");
        free_overlay(ov_verb_h);

        let t3 = translate_chapter(&pack, &ov, "https://example.com/a1\r\n第一百二十四章 苏晓", 0);
        assert!(t3.contains("https://example.com/a1"), "got: {t3}");
        assert!(t3.contains("Chương 124"), "got: {t3}");
        assert!(t3.contains("Tô Hiểu"), "got: {t3}");

        let ov2_h = compile_project_overlay(
            pack_h,
            "诺亚·帕特\tNoah Pat\tNAME\n万剑归宗\tVạn Kiếm Quy Tông\tTERM\n忽略词\t\u{E620}QT_IGNORE\u{E621}\tIGNORE\n口谕\tkhẩu dụ\tVIETPHRASE\n",
            "",
        )
        .unwrap();
        let ov2 = get_overlay(ov2_h).unwrap();
        let t4 = translate_chapter(
            &pack,
            &ov2,
            "第一百二十四章 万剑归宗\r\n<usehtml><b>诺亚?帕特</b></usehtml>。蘇曉的口諭。冷冽的目光忽略词 https://drducbook.vn/test?a=1",
            0,
        );
        assert!(t4.contains("Chương 124"), "got: {t4}");
        assert!(t4.contains("Vạn Kiếm Quy Tông"), "got: {t4}");
        assert!(t4.contains("Noah Pat"), "got: {t4}");
        assert!(t4.to_lowercase().contains("khẩu dụ của tô hiểu"), "got: {t4}");
        assert!(t4.to_lowercase().contains("ánh mắt lạnh lẽo"), "got: {t4}");
        assert!(t4.contains("<usehtml><b>Noah Pat</b></usehtml>"), "got: {t4}");
        assert!(t4.contains("https://drducbook.vn/test?a=1"), "got: {t4}");

        free_overlay(ov2_h);
        free_overlay(overlay_h);
        close_pack(pack_h);
    }
}
