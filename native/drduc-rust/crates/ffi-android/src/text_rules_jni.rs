use std::path::Path;
use std::sync::Mutex;

use jni::objects::{JByteArray, JClass, JString};
use jni::sys::{jbyteArray, jint, jlong};
use jni::JNIEnv;

use text_rules::dictzip::DictZipReader;
use text_rules::replace_engine::{
    decode_rules_binary, encode_apply_result_binary, CompiledReplacePipeline,
};

use crate::{ffi_guard, read_jstring};

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeDictZipMeta(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jni::sys::jintArray {
    ffi_guard(std::ptr::null_mut(), || {
        if handle == 0 {
            return std::ptr::null_mut();
        }
        let mutex = unsafe { &*(handle as *const Mutex<DictZipReader>) };
        let Ok(guard) = mutex.lock() else {
            return std::ptr::null_mut();
        };
        let meta = [guard.chlen as jint, guard.chcnt as jint];
        env.new_int_array(2)
            .and_then(|arr| {
                env.set_int_array_region(&arr, 0, &meta)?;
                Ok(arr.into_raw())
            })
            .unwrap_or(std::ptr::null_mut())
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeDictZipOpen(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
) -> jlong {
    ffi_guard(0i64, || {
        let Some(path_str) = read_jstring(&mut env, &path) else {
            return 0;
        };
        match DictZipReader::open(Path::new(&path_str)) {
            Ok(reader) => Box::into_raw(Box::new(Mutex::new(reader))) as jlong,
            Err(_) => 0,
        }
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeDictZipRead(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    offset: jlong,
    length: jint,
) -> jbyteArray {
    ffi_guard(std::ptr::null_mut(), || {
        if handle == 0 || offset < 0 || length <= 0 {
            return std::ptr::null_mut();
        }
        let mutex = unsafe { &*(handle as *const Mutex<DictZipReader>) };
        let Ok(mut guard) = mutex.lock() else {
            return std::ptr::null_mut();
        };
        match guard.read_slice(offset as u64, length as usize) {
            Ok(bytes) => env
                .byte_array_from_slice(&bytes)
                .map(|a| a.into_raw())
                .unwrap_or(std::ptr::null_mut()),
            Err(_) => std::ptr::null_mut(),
        }
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeDictZipClose(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    ffi_guard((), || {
        if handle != 0 {
            unsafe {
                drop(Box::from_raw(handle as *mut Mutex<DictZipReader>));
            }
        }
    });
}

/// Applies a binary-encoded batch of ReplaceRules using Aho-Corasick + linear-time DFA regex.
/// Returns `null` if any rule requires Java `Pattern` (lookaround/backref) or Rhino `@js:`.
#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeApplyReplaceRulesBatch(
    env: JNIEnv,
    _class: JClass,
    input_utf8: JByteArray,
    rules_binary: JByteArray,
) -> jbyteArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Ok(in_bytes) = env.convert_byte_array(&input_utf8) else {
            return std::ptr::null_mut();
        };
        let Ok(input_str) = std::str::from_utf8(&in_bytes) else {
            return std::ptr::null_mut();
        };
        let Ok(rule_bytes) = env.convert_byte_array(&rules_binary) else {
            return std::ptr::null_mut();
        };
        let Some(rules) = decode_rules_binary(&rule_bytes) else {
            return std::ptr::null_mut();
        };
        let Some(pipeline) = CompiledReplacePipeline::compile(&rules) else {
            return std::ptr::null_mut();
        };
        let out = pipeline.apply(input_str);
        env.byte_array_from_slice(out.as_bytes())
            .map(|a| a.into_raw())
            .unwrap_or(std::ptr::null_mut())
    })
}

/// Compiles a binary-encoded ReplaceRule span once and returns a thread-safe native handle.
/// Returns `0` if any rule is incompatible with Rust DFA / Aho-Corasick execution.
#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeCompileReplacePipeline(
    env: JNIEnv,
    _class: JClass,
    rules_binary: JByteArray,
) -> jlong {
    ffi_guard(0i64, || {
        let Ok(rule_bytes) = env.convert_byte_array(&rules_binary) else {
            return 0;
        };
        let Some(rules) = decode_rules_binary(&rule_bytes) else {
            return 0;
        };
        match CompiledReplacePipeline::compile(&rules) {
            Some(pipeline) => Box::into_raw(Box::new(pipeline)) as jlong,
            None => 0,
        }
    })
}

/// Applies a pre-compiled ReplaceRule pipeline and returns
/// `[u32 matched_count][u32 matched_idx...][utf8_output_bytes]` (LE).
#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeApplyCompiledReplacePipeline(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    input_utf8: JByteArray,
) -> jbyteArray {
    ffi_guard(std::ptr::null_mut(), || {
        if handle == 0 {
            return std::ptr::null_mut();
        }
        let Ok(in_bytes) = env.convert_byte_array(&input_utf8) else {
            return std::ptr::null_mut();
        };
        let Ok(input_str) = std::str::from_utf8(&in_bytes) else {
            return std::ptr::null_mut();
        };
        let pipeline = unsafe { &*(handle as *const CompiledReplacePipeline) };
        let res = pipeline.apply_with_matches(input_str);
        let encoded = encode_apply_result_binary(&res);
        env.byte_array_from_slice(&encoded)
            .map(|a| a.into_raw())
            .unwrap_or(std::ptr::null_mut())
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeFreeReplacePipeline(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    ffi_guard((), || {
        if handle != 0 {
            unsafe {
                drop(Box::from_raw(handle as *mut CompiledReplacePipeline));
            }
        }
    });
}
