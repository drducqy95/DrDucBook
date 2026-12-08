use std::panic::{self, AssertUnwindSafe};

use jni::JNIEnv;
use jni::objects::JClass;
use jni::sys::jstring;

const NATIVE_VERSION: &str = concat!("drduc_native/", env!("CARGO_PKG_VERSION"));

/// Runs a JNI entrypoint inside `catch_unwind` so a Rust panic never unwinds across the FFI boundary.
pub(crate) fn ffi_guard<T, F>(fallback: T, f: F) -> T
where
    F: FnOnce() -> T,
{
    panic::catch_unwind(AssertUnwindSafe(f)).unwrap_or(fallback)
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativePingVersion(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    let result = ffi_guard(None, || {
        // Touch each workspace crate so symbols and sanity checks stay wired from Phase 01 onward.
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
