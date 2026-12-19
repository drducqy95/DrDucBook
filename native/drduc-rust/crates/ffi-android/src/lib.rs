mod audio_nlp_jni;
mod qt_jni;
mod text_rules_jni;

use std::panic::{self, AssertUnwindSafe};
use std::path::Path;

use jni::JNIEnv;
use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jint, jlong, jstring, JNI_FALSE, JNI_TRUE};

const NATIVE_VERSION: &str = concat!("drduc_native/", env!("CARGO_PKG_VERSION"));

/// Runs a JNI entrypoint inside `catch_unwind` so a Rust panic never unwinds across the FFI boundary.
pub(crate) fn ffi_guard<T, F>(fallback: T, f: F) -> T
where
    F: FnOnce() -> T,
{
    panic::catch_unwind(AssertUnwindSafe(f)).unwrap_or(fallback)
}

fn read_jstring(env: &mut JNIEnv, value: &JString) -> Option<String> {
    env.get_string(value)
        .ok()
        .map(|s| s.to_string_lossy().into_owned())
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativePingVersion(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    let result = ffi_guard(None, || {
        let ready = media_crypto::crate_ready()
            && audio_nlp::crate_ready()
            && qt_engine::crate_ready()
            && text_rules::crate_ready();
        let label = if ready {
            NATIVE_VERSION
        } else {
            "drduc_native/unready"
        };
        env.new_string(label).ok()
    });

    match result {
        Some(s) => s.into_raw(),
        None => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeDecryptCencMp4File(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
    drm_keys_spec: JString,
) -> jboolean {
    ffi_guard(JNI_FALSE, || {
        let Some(in_str) = read_jstring(&mut env, &input_path) else {
            return JNI_FALSE;
        };
        let Some(out_str) = read_jstring(&mut env, &output_path) else {
            return JNI_FALSE;
        };
        let Some(keys_str) = read_jstring(&mut env, &drm_keys_spec) else {
            return JNI_FALSE;
        };

        if media_crypto::cenc_mp4::decrypt_cenc_mp4_file(
            Path::new(&in_str),
            Path::new(&out_str),
            &keys_str,
        ) {
            JNI_TRUE
        } else {
            JNI_FALSE
        }
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeSolveDeepSeekPow(
    mut env: JNIEnv,
    _class: JClass,
    challenge_hex: JString,
    salt: JString,
    expire_at: jlong,
    difficulty: jint,
) -> jlong {
    ffi_guard(-1i64, || {
        let Some(challenge) = read_jstring(&mut env, &challenge_hex) else {
            return -1;
        };
        let Some(salt_str) = read_jstring(&mut env, &salt) else {
            return -1;
        };
        media_crypto::deepseek_pow::solve_deepseek_pow(&challenge, &salt_str, expire_at, difficulty)
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn guard_catches_panic() {
        let out = ffi_guard(-1i32, || -> i32 {
            panic!("simulated panic");
        });
        assert_eq!(out, -1);
    }

    #[test]
    fn workspace_crates_linked() {
        assert!(media_crypto::crate_ready());
        assert!(audio_nlp::crate_ready());
        assert!(qt_engine::crate_ready());
        assert!(text_rules::crate_ready());
    }
}
