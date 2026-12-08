#include <jni.h>
#include <android/log.h>
#include <dlfcn.h>

#include <algorithm>
#include <atomic>
#include <cstdlib>
#include <filesystem>
#include <limits>
#include <memory>
#include <mutex>
#include <stdexcept>
#include <string>
#include <vector>

#include "audiocpp.h"

namespace {

constexpr const char * LOG_TAG = "LegadoVieNeuTTS";

struct Engine {
    std::mutex mutex;
    std::atomic<bool> closed{false};
    audiocpp_registry * registry = nullptr;
    audiocpp_model * model = nullptr;
    audiocpp_session * session = nullptr;

    ~Engine() {
        close();
    }

    void close() {
        std::lock_guard<std::mutex> lock(mutex);
        if (closed) return;
        closed = true;
        if (session != nullptr) {
            audiocpp_session_free(session);
            session = nullptr;
        }
        if (model != nullptr) {
            audiocpp_model_free(model);
            model = nullptr;
        }
        if (registry != nullptr) {
            audiocpp_registry_free(registry);
            registry = nullptr;
        }
    }
};

void throw_java(JNIEnv * env, const char * message) {
    if (env->ExceptionCheck()) env->ExceptionClear();
    if (jclass clazz = env->FindClass("java/lang/IllegalStateException")) {
        env->ThrowNew(clazz, message);
        env->DeleteLocalRef(clazz);
    }
}

std::string to_utf8(JNIEnv * env, jstring value) {
    if (value == nullptr) return {};
    const char * chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

std::string status_message(audiocpp_status status) {
    const char * detail = audiocpp_last_error();
    if (detail != nullptr && detail[0] != '\0') return detail;
    const char * description = audiocpp_status_string(status);
    return description == nullptr ? "audio.cpp operation failed" : description;
}

bool set_option(audiocpp_options * options, const char * key, const std::string & value) {
    return audiocpp_options_set(options, key, value.c_str()) == AUDIOCPP_OK;
}

} // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_io_legado_app_model_tts_VieNeuAudioCppNative_create(
    JNIEnv * env,
    jobject,
    jstring model_path,
    jstring g2p_dictionary_path,
    jstring g2p_library_path,
    jint threads
) {
    try {
        auto engine = std::make_unique<Engine>();
        auto model_file = to_utf8(env, model_path);
        auto dictionary_file = to_utf8(env, g2p_dictionary_path);
        auto library_file = to_utf8(env, g2p_library_path);
        if (model_file.empty() || dictionary_file.empty() || library_file.empty()) {
            throw std::invalid_argument("VieNeu model paths must not be empty");
        }

        const char * current_tmp = std::getenv("TMPDIR");
        if (current_tmp == nullptr || *current_tmp == '\0') {
            std::filesystem::path p(model_file);
            auto fallback_cache = p.parent_path() / ".cache";
            std::error_code ec;
            std::filesystem::create_directories(fallback_cache, ec);
            setenv("TMPDIR", fallback_cache.string().c_str(), 1);
        }

        auto status = audiocpp_registry_create(nullptr, &engine->registry);
        if (status != AUDIOCPP_OK) throw std::runtime_error(status_message(status));

        audiocpp_model_config model_config{
            "vieneu_v3_turbo",
            nullptr,
            nullptr,
            nullptr,
        };
        status = audiocpp_model_load(engine->registry, model_file.c_str(), &model_config, nullptr, &engine->model);
        if (status != AUDIOCPP_OK) throw std::runtime_error(status_message(status));

        audiocpp_options * session_options = audiocpp_options_create();
        if (session_options == nullptr) throw std::bad_alloc();
        const bool options_ready =
            set_option(session_options, "vieneu_v3_turbo.g2p_dict_file", dictionary_file) &&
            set_option(session_options, "vieneu_v3_turbo.g2p_library", library_file) &&
            set_option(session_options, "vieneu_v3_turbo.mem_saver", "true") &&
            set_option(session_options, "vieneu_v3_turbo.talker_constant_context_mb", "128") &&
            set_option(session_options, "vieneu_v3_turbo.code_predictor_constant_context_mb", "128") &&
            set_option(session_options, "vieneu_v3_turbo.speech_decoder_constant_context_mb", "64") &&
            set_option(session_options, "vieneu_v3_turbo.talker_graph_arena_mb", "64") &&
            set_option(session_options, "vieneu_v3_turbo.speech_decoder_graph_arena_mb", "32") &&
            set_option(session_options, "vieneu_v3_turbo.speaker_encoder_graph_arena_mb", "32");
        if (!options_ready) {
            audiocpp_options_free(session_options);
            throw std::runtime_error("Could not configure VieNeu G2P runtime");
        }

        audiocpp_backend_config backend{
            "cpu",
            0,
            std::max(1, static_cast<int>(threads)),
        };
        status = audiocpp_session_create(engine->model, "tts", "offline", &backend, session_options, &engine->session);
        audiocpp_options_free(session_options);
        if (status != AUDIOCPP_OK) throw std::runtime_error(status_message(status));

        return reinterpret_cast<jlong>(engine.release());
    } catch (const std::exception & error) {
        __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "VieNeu runtime initialization failed: %s", error.what());
        throw_java(env, error.what());
        return 0;
    } catch (...) {
        throw_java(env, "VieNeu runtime initialization failed");
        return 0;
    }
}

extern "C" JNIEXPORT jfloatArray JNICALL
Java_io_legado_app_model_tts_VieNeuAudioCppNative_synthesize(
    JNIEnv * env,
    jobject,
    jlong native_handle,
    jstring text,
    jstring language,
    jstring reference_codes_path,
    jstring speaker_embedding_path,
    jfloat speaking_rate
) {
    try {
        auto * engine = reinterpret_cast<Engine *>(native_handle);
        if (engine == nullptr) {
            throw std::invalid_argument("VieNeu runtime is not initialized");
        }
        std::lock_guard<std::mutex> lock(engine->mutex);
        if (engine->closed || engine->session == nullptr) {
            throw std::invalid_argument("VieNeu runtime has been closed");
        }

        audiocpp_request * request = audiocpp_request_create();
        if (request == nullptr) throw std::bad_alloc();
        const auto input_text = to_utf8(env, text);
        const auto input_language = to_utf8(env, language);
        const auto reference_codes = to_utf8(env, reference_codes_path);
        const auto speaker_embedding = to_utf8(env, speaker_embedding_path);
        auto status = audiocpp_request_set_text(request, input_text.c_str(), input_language.c_str());
        if (status == AUDIOCPP_OK) {
            status = audiocpp_request_set_speaking_rate(request, speaking_rate);
        }
        if (status == AUDIOCPP_OK) {
            status = audiocpp_request_set_option(request, "reference_codes_file", reference_codes.c_str());
        }
        if (status == AUDIOCPP_OK) {
            status = audiocpp_request_set_option(request, "speaker_embedding_file", speaker_embedding.c_str());
        }
        if (status != AUDIOCPP_OK) {
            const auto error = status_message(status);
            audiocpp_request_free(request);
            throw std::runtime_error(error);
        }

        audiocpp_result * result = nullptr;
        status = audiocpp_session_run(engine->session, request, &result);
        audiocpp_request_free(request);
        if (status != AUDIOCPP_OK) throw std::runtime_error(status_message(status));

        const float * interleaved = nullptr;
        size_t frames = 0;
        int sample_rate = 0;
        int channels = 0;
        status = audiocpp_result_audio(result, &interleaved, &frames, &sample_rate, &channels);
        if (status != AUDIOCPP_OK || interleaved == nullptr || frames == 0 || channels < 1 || channels > 2 || sample_rate != 48'000) {
            audiocpp_result_free(result);
            throw std::runtime_error(status == AUDIOCPP_OK ? "VieNeu returned an invalid audio format" : status_message(status));
        }
        if (frames > static_cast<size_t>(std::numeric_limits<jsize>::max())) {
            audiocpp_result_free(result);
            throw std::runtime_error("VieNeu audio result is too large");
        }

        std::vector<jfloat> mono(frames);
        for (size_t frame = 0; frame < frames; ++frame) {
            float sample = 0.0f;
            for (int channel = 0; channel < channels; ++channel) {
                sample += interleaved[frame * static_cast<size_t>(channels) + static_cast<size_t>(channel)];
            }
            mono[frame] = sample / static_cast<float>(channels);
        }
        audiocpp_result_free(result);

        jfloatArray output = env->NewFloatArray(static_cast<jsize>(mono.size()));
        if (output == nullptr) throw std::bad_alloc();
        env->SetFloatArrayRegion(output, 0, static_cast<jsize>(mono.size()), mono.data());
        return output;
    } catch (const std::exception & error) {
        __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "VieNeu synthesis failed: %s", error.what());
        throw_java(env, error.what());
        return nullptr;
    } catch (...) {
        throw_java(env, "VieNeu synthesis failed");
        return nullptr;
    }
}

extern "C" JNIEXPORT void JNICALL
Java_io_legado_app_model_tts_VieNeuAudioCppNative_close(JNIEnv *, jobject, jlong native_handle) {
    auto * engine = reinterpret_cast<Engine *>(native_handle);
    if (engine != nullptr) {
        engine->close();
        delete engine;
    }
}

// -----------------------------------------------------------------------------
// SeaG2PNative: Direct C-ABI bridge to original Sea-G2P Rust engine (libsea_g2p_rs.so)
// -----------------------------------------------------------------------------
extern "C" {

typedef void * (*sea_g2p_open_fn)(const char *);
typedef void (*sea_g2p_close_fn)(void *);
typedef void (*sea_g2p_string_free_fn)(char *);
typedef char * (*sea_g2p_phonemize_fn)(const void *, const char *, int);
typedef char * (*sea_g2p_normalize_fn)(const void *, const char *, int);
typedef const char * (*sea_g2p_last_error_fn)();
typedef int (*sea_g2p_abi_version_fn)();

struct SeaG2PHandle {
    void * lib_handle = nullptr;
    void * engine_handle = nullptr;
    sea_g2p_close_fn close_fn = nullptr;
    sea_g2p_string_free_fn string_free_fn = nullptr;
    sea_g2p_phonemize_fn phonemize_fn = nullptr;
    sea_g2p_normalize_fn normalize_fn = nullptr;
    sea_g2p_last_error_fn last_error_fn = nullptr;
};

JNIEXPORT jboolean JNICALL
Java_io_legado_app_model_tts_SeaG2PNative_isAvailable(JNIEnv *, jobject) {
    void * sym = dlsym(RTLD_DEFAULT, "sea_g2p_open");
    if (sym != nullptr) return JNI_TRUE;
    void * lib = dlopen("libsea_g2p_rs.so", RTLD_NOW | RTLD_LOCAL);
    if (!lib) return JNI_FALSE;
    sym = dlsym(lib, "sea_g2p_open");
    dlclose(lib);
    return sym != nullptr ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_io_legado_app_model_tts_SeaG2PNative_init(JNIEnv * env, jobject, jstring dict_path) {
    if (dict_path == nullptr) return 0;
    const char * path = env->GetStringUTFChars(dict_path, nullptr);
    if (!path) return 0;

    void * lib = dlopen("libsea_g2p_rs.so", RTLD_NOW | RTLD_LOCAL);
    if (!lib) {
        // Fallback to process symbols if already loaded via System.loadLibrary
        lib = RTLD_DEFAULT;
    }

    auto open_fn = (sea_g2p_open_fn)dlsym(lib, "sea_g2p_open");
    auto close_fn = (sea_g2p_close_fn)dlsym(lib, "sea_g2p_close");
    auto string_free_fn = (sea_g2p_string_free_fn)dlsym(lib, "sea_g2p_string_free");
    auto phonemize_fn = (sea_g2p_phonemize_fn)dlsym(lib, "sea_g2p_phonemize");
    auto normalize_fn = (sea_g2p_normalize_fn)dlsym(lib, "sea_g2p_normalize");
    auto last_error_fn = (sea_g2p_last_error_fn)dlsym(lib, "sea_g2p_last_error");

    if (!open_fn || !close_fn || !string_free_fn || !phonemize_fn) {
        __android_log_print(ANDROID_LOG_ERROR, "SeaG2PNative", "dlsym failed for sea_g2p symbols: %s", dlerror());
        if (lib != RTLD_DEFAULT) dlclose(lib);
        env->ReleaseStringUTFChars(dict_path, path);
        return 0;
    }

    void * engine = open_fn(path);
    env->ReleaseStringUTFChars(dict_path, path);

    if (!engine) {
        const char * err = last_error_fn ? last_error_fn() : "unknown";
        __android_log_print(ANDROID_LOG_ERROR, "SeaG2PNative", "sea_g2p_open failed: %s", err);
        if (lib != RTLD_DEFAULT) dlclose(lib);
        return 0;
    }

    auto * handle = new SeaG2PHandle();
    handle->lib_handle = lib;
    handle->engine_handle = engine;
    handle->close_fn = close_fn;
    handle->string_free_fn = string_free_fn;
    handle->phonemize_fn = phonemize_fn;
    handle->normalize_fn = normalize_fn;
    handle->last_error_fn = last_error_fn;

    __android_log_print(ANDROID_LOG_INFO, "SeaG2PNative", "Successfully opened sea_g2p engine handle %p", engine);
    return reinterpret_cast<jlong>(handle);
}

JNIEXPORT jstring JNICALL
Java_io_legado_app_model_tts_SeaG2PNative_phonemize(JNIEnv * env, jobject, jlong handle_ptr, jstring text, jboolean punc_norm) {
    auto * handle = reinterpret_cast<SeaG2PHandle *>(handle_ptr);
    if (!handle || !handle->engine_handle || !handle->phonemize_fn) return nullptr;
    if (!text) return nullptr;

    const char * utf_text = env->GetStringUTFChars(text, nullptr);
    if (!utf_text) return nullptr;

    char * res = handle->phonemize_fn(handle->engine_handle, utf_text, punc_norm ? 1 : 0);
    env->ReleaseStringUTFChars(text, utf_text);

    if (!res) {
        const char * err = handle->last_error_fn ? handle->last_error_fn() : "unknown";
        __android_log_print(ANDROID_LOG_ERROR, "SeaG2PNative", "sea_g2p_phonemize failed: %s", err);
        return nullptr;
    }

    jstring jres = env->NewStringUTF(res);
    if (handle->string_free_fn) {
        handle->string_free_fn(res);
    }
    return jres;
}

JNIEXPORT jstring JNICALL
Java_io_legado_app_model_tts_SeaG2PNative_normalize(JNIEnv * env, jobject, jlong handle_ptr, jstring text, jboolean punc_norm) {
    auto * handle = reinterpret_cast<SeaG2PHandle *>(handle_ptr);
    if (!handle || !handle->engine_handle || !handle->normalize_fn) return nullptr;
    if (!text) return nullptr;

    const char * utf_text = env->GetStringUTFChars(text, nullptr);
    if (!utf_text) return nullptr;

    char * res = handle->normalize_fn(handle->engine_handle, utf_text, punc_norm ? 1 : 0);
    env->ReleaseStringUTFChars(text, utf_text);

    if (!res) return nullptr;

    jstring jres = env->NewStringUTF(res);
    if (handle->string_free_fn) {
        handle->string_free_fn(res);
    }
    return jres;
}

JNIEXPORT void JNICALL
Java_io_legado_app_model_tts_SeaG2PNative_close(JNIEnv *, jobject, jlong handle_ptr) {
    auto * handle = reinterpret_cast<SeaG2PHandle *>(handle_ptr);
    if (!handle) return;
    if (handle->engine_handle && handle->close_fn) {
        handle->close_fn(handle->engine_handle);
    }
    if (handle->lib_handle && handle->lib_handle != RTLD_DEFAULT) {
        dlclose(handle->lib_handle);
    }
    delete handle;
}

} // extern "C"
