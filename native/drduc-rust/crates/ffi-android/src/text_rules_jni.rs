use std::path::Path;
use std::sync::Mutex;

use jni::objects::{JByteArray, JClass, JString};
use jni::sys::{jbyteArray, jint, jlong};
use jni::JNIEnv;

use text_rules::dictzip::DictZipReader;
use text_rules::replace_engine::{decode_rules_binary, CompiledReplacePipeline};

use crate::{ffi_guard, read_jstring};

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
