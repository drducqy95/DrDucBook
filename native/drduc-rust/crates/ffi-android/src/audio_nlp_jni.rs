use jni::JNIEnv;
use jni::objects::{JByteArray, JClass, JFloatArray};
use jni::sys::{jbyteArray, jfloatArray, jint, jlong, jlongArray, jshortArray, jsize};

use crate::ffi_guard;

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeComputeMelSpectrogram(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
    sample_rate: jint,
) -> jfloatArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Ok(len) = env.get_array_length(&samples) else {
            return std::ptr::null_mut();
        };
        if len < 0 {
            return std::ptr::null_mut();
        }
        let mut buf = vec![0.0f32; len as usize];
        if !buf.is_empty() && env.get_float_array_region(&samples, 0, &mut buf).is_err() {
            return std::ptr::null_mut();
        }
        let mel = audio_nlp::mel_dsp::compute_mel_spectrogram(&buf, sample_rate);
        let Ok(out) = env.new_float_array(mel.len() as jsize) else {
            return std::ptr::null_mut();
        };
        if env.set_float_array_region(&out, 0, &mel).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeNormalizePcmToShorts(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
) -> jshortArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Ok(len) = env.get_array_length(&samples) else {
            return std::ptr::null_mut();
        };
        if len < 0 {
            return std::ptr::null_mut();
        }
        let mut buf = vec![0.0f32; len as usize];
        if !buf.is_empty() && env.get_float_array_region(&samples, 0, &mut buf).is_err() {
            return std::ptr::null_mut();
        }
        let pcm = audio_nlp::pcm_norm::normalize_pcm_to_i16(&buf);
        let Ok(out) = env.new_short_array(pcm.len() as jsize) else {
            return std::ptr::null_mut();
        };
        if !pcm.is_empty() && env.set_short_array_region(&out, 0, &pcm).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeNormalizePcmToLeBytes(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
) -> jbyteArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Ok(len) = env.get_array_length(&samples) else {
            return std::ptr::null_mut();
        };
        if len < 0 {
            return std::ptr::null_mut();
        }
        let mut buf = vec![0.0f32; len as usize];
        if !buf.is_empty() && env.get_float_array_region(&samples, 0, &mut buf).is_err() {
            return std::ptr::null_mut();
        }
        let pcm_bytes = audio_nlp::pcm_norm::normalize_pcm_to_le_bytes(&buf);
        match env.byte_array_from_slice(&pcm_bytes) {
            Ok(arr) => arr.into_raw(),
            Err(_) => std::ptr::null_mut(),
        }
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeZeroTtsCreateTokenizer(
    env: JNIEnv,
    _class: JClass,
    packed_blob: JByteArray,
    unk_id: jint,
) -> jlong {
    ffi_guard(0i64, || {
        let Ok(blob) = env.convert_byte_array(&packed_blob) else {
            return 0;
        };
        audio_nlp::bpe::create_tokenizer(&blob, i64::from(unk_id))
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeZeroTtsEncode(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    nfc_text_utf8: JByteArray,
    max_length: jint,
) -> jlongArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Ok(bytes) = env.convert_byte_array(&nfc_text_utf8) else {
            return std::ptr::null_mut();
        };
        let Ok(text) = std::str::from_utf8(&bytes) else {
            return std::ptr::null_mut();
        };
        let Some(ids) = audio_nlp::bpe::encode(handle, text, max_length.max(0) as usize) else {
            return std::ptr::null_mut();
        };
        let Ok(out) = env.new_long_array(ids.len() as jsize) else {
            return std::ptr::null_mut();
        };
        if env.set_long_array_region(&out, 0, &ids).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeZeroTtsFreeTokenizer(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    ffi_guard((), || {
        audio_nlp::bpe::free_tokenizer(handle);
    });
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeBertCreateTokenizer(
    env: JNIEnv,
    _class: JClass,
    vocab_txt_utf8: JByteArray,
) -> jlong {
    ffi_guard(0i64, || {
        let Ok(bytes) = env.convert_byte_array(&vocab_txt_utf8) else {
            return 0;
        };
        let Ok(vocab_str) = std::str::from_utf8(&bytes) else {
            return 0;
        };
        audio_nlp::wordpiece::create_tokenizer(vocab_str)
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeBertEncode(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    prompt_utf8: JByteArray,
    text_utf8: JByteArray,
    max_seq_len: jint,
) -> jlongArray {
    ffi_guard(std::ptr::null_mut(), || {
        let prompt_string = if prompt_utf8.is_null() {
            None
        } else {
            let Ok(pbytes) = env.convert_byte_array(&prompt_utf8) else {
                return std::ptr::null_mut();
            };
            let Ok(pstr) = String::from_utf8(pbytes) else {
                return std::ptr::null_mut();
            };
            Some(pstr)
        };
        let Ok(tbytes) = env.convert_byte_array(&text_utf8) else {
            return std::ptr::null_mut();
        };
        let Ok(text_str) = std::str::from_utf8(&tbytes) else {
            return std::ptr::null_mut();
        };
        let Some(packed) = audio_nlp::wordpiece::encode_packed(
            handle,
            prompt_string.as_deref(),
            text_str,
            max_seq_len.max(0) as usize,
        ) else {
            return std::ptr::null_mut();
        };
        let Ok(out) = env.new_long_array(packed.len() as jsize) else {
            return std::ptr::null_mut();
        };
        if env.set_long_array_region(&out, 0, &packed).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    })
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeBertFreeTokenizer(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    ffi_guard((), || {
        audio_nlp::wordpiece::free_tokenizer(handle);
    });
}

#[no_mangle]
pub extern "system" fn Java_io_legado_app_nativecore_DrDucNativeBridge_nativeVieNeuPhonemizeRuleBased(
    env: JNIEnv,
    _class: JClass,
    text_utf8: JByteArray,
) -> jbyteArray {
    ffi_guard(std::ptr::null_mut(), || {
        let Ok(bytes) = env.convert_byte_array(&text_utf8) else {
            return std::ptr::null_mut();
        };
        let Ok(text) = std::str::from_utf8(&bytes) else {
            return std::ptr::null_mut();
        };
        let out = audio_nlp::vieneu_rules::phonemize_rule_based(text);
        match env.byte_array_from_slice(out.as_bytes()) {
            Ok(arr) => arr.into_raw(),
            Err(_) => std::ptr::null_mut(),
        }
    })
}
