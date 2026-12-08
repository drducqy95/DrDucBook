//! Coarse-grained JNI entrypoints for QuickTranslator Rust native core (`qt-engine`).

use std::any::Any;
use std::sync::Arc;

use jni::objects::{GlobalRef, JByteArray, JByteBuffer, JClass, JObject, JString};
use jni::sys::{jbyteArray, jint, jlong, jsize};
use jni::JNIEnv;

use crate::{ffi_guard, read_jstring};

struct DirectBufferOwner {
    _global_ref: GlobalRef,
}

unsafe impl Send for DirectBufferOwner {}
unsafe impl Sync for DirectBufferOwner {}

fn read_byte_array(env: &JNIEnv, arr: &JByteArray) -> Option<Vec<u8>> {
    if arr.is_null() {
        return Some(Vec::new());
    }
    let len = env.get_array_length(arr).ok()?;
    if len <= 0 {
        return Some(Vec::new());
    }
    let mut signed = vec![0i8; len as usize];
    env.get_byte_array_region(arr, 0, &mut signed).ok()?;
    let bytes = unsafe {
        std::slice::from_raw_parts(signed.as_ptr() as *const u8, signed.len()).to_vec()
    };
    Some(bytes)
}

fn new_byte_array(env: &JNIEnv, bytes: &[u8]) -> jbyteArray {
    let Ok(out) = env.new_byte_array(bytes.len() as jsize) else {
        return std::ptr::null_mut();
    };
    if !bytes.is_empty() {
        let signed =
            unsafe { std::slice::from_raw_parts(bytes.as_ptr() as *const i8, bytes.len()) };
        if env.set_byte_array_region(&out, 0, signed).is_err() {
            return std::ptr::null_mut();
        }
    }
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeQtOpenPackFromDirectBuffer(
    env: JNIEnv,
    _class: JClass,
    buffer: JByteBuffer,
    metadata_tsv_utf8: JByteArray,
) -> jlong {
    ffi_guard(0i64, || {
        let Some(meta_bytes) = read_byte_array(&env, &metadata_tsv_utf8) else {
            return 0;
        };
        let meta_str = String::from_utf8_lossy(&meta_bytes);

        if buffer.is_null() {
            return unsafe {
                qt_engine::open_pack_from_direct_buffer(std::ptr::null(), 0, None, &meta_str)
            }
            .unwrap_or(0);
        }

        let Ok(ptr) = env.get_direct_buffer_address(&buffer) else {
            return 0;
        };
        let Ok(cap) = env.get_direct_buffer_capacity(&buffer) else {
            return 0;
        };
        let obj: &JObject = &buffer;
        let Ok(gref) = env.new_global_ref(obj) else {
            return 0;
        };
        let owner: Arc<dyn Any + Send + Sync> = Arc::new(DirectBufferOwner { _global_ref: gref });
        unsafe { qt_engine::open_pack_from_direct_buffer(ptr, cap, Some(owner), &meta_str) }
            .unwrap_or(0)
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeQtOpenPackFromFile(
    mut env: JNIEnv,
    _class: JClass,
    file_path: JString,
    metadata_tsv_utf8: JByteArray,
) -> jlong {
    ffi_guard(0i64, || {
        let path_opt = if file_path.is_null() {
            None
        } else {
            read_jstring(&mut env, &file_path)
        };
        let Some(meta_bytes) = read_byte_array(&env, &metadata_tsv_utf8) else {
            return 0;
        };
        let meta_str = String::from_utf8_lossy(&meta_bytes);
        qt_engine::open_pack_from_file(path_opt.as_deref(), &meta_str).unwrap_or(0)
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeQtClosePack(
    _env: JNIEnv,
    _class: JClass,
    pack_handle: jlong,
) {
    ffi_guard((), || {
        qt_engine::close_pack(pack_handle);
    });
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeQtCompileProjectOverlay(
    env: JNIEnv,
    _class: JClass,
    pack_handle: jlong,
    project_terms_tsv_utf8: JByteArray,
    custom_phonetics_tsv_utf8: JByteArray,
) -> jlong {
    ffi_guard(0i64, || {
        let Some(terms_bytes) = read_byte_array(&env, &project_terms_tsv_utf8) else {
            return 0;
        };
        let Some(phonetics_bytes) = read_byte_array(&env, &custom_phonetics_tsv_utf8) else {
            return 0;
        };
        let terms_str = String::from_utf8_lossy(&terms_bytes);
        let phonetics_str = String::from_utf8_lossy(&phonetics_bytes);
        qt_engine::compile_project_overlay(pack_handle, &terms_str, &phonetics_str).unwrap_or(0)
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeQtFreeProjectOverlay(
    _env: JNIEnv,
    _class: JClass,
    overlay_handle: jlong,
) {
    ffi_guard((), || {
        qt_engine::free_overlay(overlay_handle);
    });
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeQtTranslateChapter(
    env: JNIEnv,
    _class: JClass,
    pack_handle: jlong,
    overlay_handle: jlong,
    raw_text_utf8: JByteArray,
    flags: jint,
) -> jbyteArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Some(pack) = qt_engine::get_pack(pack_handle) else {
            return std::ptr::null_mut();
        };
        let overlay = qt_engine::get_overlay(overlay_handle)
            .unwrap_or_else(|| Arc::new(qt_engine::ProjectOverlay::empty()));
        let Some(raw_bytes) = read_byte_array(&env, &raw_text_utf8) else {
            return std::ptr::null_mut();
        };
        let raw_str = String::from_utf8_lossy(&raw_bytes);
        let translated = qt_engine::translate_chapter(&pack, &overlay, &raw_str, flags);
        new_byte_array(&env, translated.as_bytes())
    })
}

/// Packs `[i32_le text_byte_len][utf8 text][flat_segments i32_le * N]` into one `ByteArray`
/// so a single JNI call transfers both text and exact UTF-16 `DisplaySourceSegment` spans.
#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeQtTranslateChapterMapped(
    env: JNIEnv,
    _class: JClass,
    pack_handle: jlong,
    overlay_handle: jlong,
    raw_text_utf8: JByteArray,
    flags: jint,
) -> jbyteArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Some(pack) = qt_engine::get_pack(pack_handle) else {
            return std::ptr::null_mut();
        };
        let overlay = qt_engine::get_overlay(overlay_handle)
            .unwrap_or_else(|| Arc::new(qt_engine::ProjectOverlay::empty()));
        let Some(raw_bytes) = read_byte_array(&env, &raw_text_utf8) else {
            return std::ptr::null_mut();
        };
        let raw_str = String::from_utf8_lossy(&raw_bytes);
        let mapped = qt_engine::translate_chapter_mapped(&pack, &overlay, &raw_str, flags);
        let text_bytes = mapped.text.as_bytes();
        let total_bytes = 4 + text_bytes.len() + mapped.flat_segments.len() * 4;
        let mut packed = Vec::with_capacity(total_bytes);
        packed.extend_from_slice(&(text_bytes.len() as i32).to_le_bytes());
        packed.extend_from_slice(text_bytes);
        for seg_val in mapped.flat_segments {
            packed.extend_from_slice(&seg_val.to_le_bytes());
        }
        new_byte_array(&env, &packed)
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeQtHanViet(
    env: JNIEnv,
    _class: JClass,
    pack_handle: jlong,
    overlay_handle: jlong,
    raw_text_utf8: JByteArray,
) -> jbyteArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Some(pack) = qt_engine::get_pack(pack_handle) else {
            return std::ptr::null_mut();
        };
        let overlay = qt_engine::get_overlay(overlay_handle)
            .unwrap_or_else(|| Arc::new(qt_engine::ProjectOverlay::empty()));
        let Some(raw_bytes) = read_byte_array(&env, &raw_text_utf8) else {
            return std::ptr::null_mut();
        };
        let raw_str = String::from_utf8_lossy(&raw_bytes);
        let out = qt_engine::han_viet(&pack, &overlay, &raw_str);
        new_byte_array(&env, out.as_bytes())
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeQtNormalizeRawChinese(
    env: JNIEnv,
    _class: JClass,
    raw_text_utf8: JByteArray,
) -> jbyteArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Some(raw_bytes) = read_byte_array(&env, &raw_text_utf8) else {
            return std::ptr::null_mut();
        };
        let raw_str = String::from_utf8_lossy(&raw_bytes);
        let out = qt_engine::normalize_raw_chinese_source(&raw_str);
        new_byte_array(&env, out.as_bytes())
    })
}
