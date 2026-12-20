#include <jni.h>
#include <android/log.h>

#include <atomic>
#include <memory>
#include <sstream>
#include <streambuf>
#include <string>
#include <vector>

#include "llm/llm.hpp"

namespace {

constexpr const char * LOG_TAG = "DrDucMnnLlm";

struct MnnLlmHandle {
    MNN::Transformer::Llm * llm = nullptr;
    std::atomic<bool> cancelled{false};

    ~MnnLlmHandle() {
        if (llm != nullptr) {
            MNN::Transformer::Llm::destroy(llm);
            llm = nullptr;
        }
    }
};

std::string jstring_to_utf8(JNIEnv * env, jstring value) {
    if (value == nullptr) return {};
    const char * chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) return {};
    std::string out(chars);
    env->ReleaseStringUTFChars(value, chars);
    return out;
}

std::vector<std::string> string_array(JNIEnv * env, jobjectArray array) {
    std::vector<std::string> out;
    if (array == nullptr) return out;
    const jsize count = env->GetArrayLength(array);
    out.reserve(count);
    for (jsize i = 0; i < count; ++i) {
        auto item = static_cast<jstring>(env->GetObjectArrayElement(array, i));
        out.push_back(jstring_to_utf8(env, item));
        env->DeleteLocalRef(item);
    }
    return out;
}

// Buffers incomplete multi-byte UTF-8 sequences before calling NewStringUTF so
// Vietnamese diacritics never emit invalid surrogate / replacement sequences (see ERR_191).
class Utf8JniStreamBuf : public std::streambuf {
public:
    Utf8JniStreamBuf(
        JNIEnv * env,
        jobject callback,
        jmethodID on_token,
        jmethodID is_cancelled,
        MnnLlmHandle * handle
    ) : env_(env),
        callback_(callback),
        on_token_(on_token),
        is_cancelled_(is_cancelled),
        handle_(handle) {}

protected:
    int_type overflow(int_type ch) override {
        if (ch == traits_type::eof()) {
            flush_complete(true);
            return traits_type::not_eof(ch);
        }
        if (check_cancelled()) {
            return traits_type::eof();
        }
        pending_.push_back(static_cast<char>(ch));
        flush_complete(false);
        return ch;
    }

    std::streamsize xsputn(const char * s, std::streamsize count) override {
        if (count <= 0) return 0;
        if (check_cancelled()) return 0;
        pending_.append(s, static_cast<size_t>(count));
        flush_complete(false);
        return count;
    }

    int sync() override {
        flush_complete(false);
        return 0;
    }

public:
    void finish() {
        flush_complete(true);
    }

private:
    bool check_cancelled() {
        if (handle_->cancelled.load()) return true;
        jboolean java_cancel = env_->CallBooleanMethod(callback_, is_cancelled_);
        if (env_->ExceptionCheck()) {
            env_->ExceptionClear();
            handle_->cancelled.store(true);
            return true;
        }
        if (java_cancel) {
            handle_->cancelled.store(true);
            if (auto * ctx = const_cast<MNN::Transformer::LlmContext *>(handle_->llm->getContext())) {
                ctx->status = MNN::Transformer::LlmStatus::USER_CANCEL;
            }
            return true;
        }
        return false;
    }

    static size_t complete_utf8_prefix_len(const std::string & buf) {
        if (buf.empty()) return 0;
        const size_t n = buf.size();
        size_t i = n;
        while (i > 0 && (static_cast<unsigned char>(buf[i - 1]) & 0xC0) == 0x80) {
            --i;
        }
        if (i == 0) return 0;
        const unsigned char lead = static_cast<unsigned char>(buf[i - 1]);
        size_t expected = 1;
        if ((lead & 0xE0) == 0xC0) expected = 2;
        else if ((lead & 0xF0) == 0xE0) expected = 3;
        else if ((lead & 0xF8) == 0xF0) expected = 4;
        return (n - (i - 1) < expected) ? (i - 1) : n;
    }

    void flush_complete(bool force_all) {
        if (pending_.empty() || check_cancelled()) return;
        const size_t emit_len = force_all ? pending_.size() : complete_utf8_prefix_len(pending_);
        if (emit_len == 0) return;
        std::string chunk = pending_.substr(0, emit_len);
        pending_.erase(0, emit_len);
        jstring jchunk = env_->NewStringUTF(chunk.c_str());
        if (jchunk != nullptr) {
            env_->CallVoidMethod(callback_, on_token_, jchunk);
            env_->DeleteLocalRef(jchunk);
            if (env_->ExceptionCheck()) {
                env_->ExceptionClear();
                handle_->cancelled.store(true);
            }
        }
    }

    JNIEnv * env_;
    jobject callback_;
    jmethodID on_token_;
    jmethodID is_cancelled_;
    MnnLlmHandle * handle_;
    std::string pending_;
};

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_io_legado_app_data_repository_MnnLlmNativeBridge_nativeLoad(
    JNIEnv * env,
    jclass /* clazz */,
    jstring config_json_path
) {
    const std::string path = jstring_to_utf8(env, config_json_path);
    if (path.empty()) return 0;
    try {
        std::unique_ptr<MNN::Transformer::Llm> llm(MNN::Transformer::Llm::createLLM(path));
        if (!llm || !llm->load()) {
            __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "Failed to load MNN LLM from %s", path.c_str());
            return 0;
        }
        auto * handle = new MnnLlmHandle();
        handle->llm = llm.release();
        return reinterpret_cast<jlong>(handle);
    } catch (const std::exception & e) {
        __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "MNN LLM load exception: %s", e.what());
        return 0;
    } catch (...) {
        __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "Unknown MNN LLM load exception");
        return 0;
    }
}

JNIEXPORT void JNICALL
Java_io_legado_app_data_repository_MnnLlmNativeBridge_nativeGenerate(
    JNIEnv * env,
    jclass /* clazz */,
    jlong handle_ptr,
    jobjectArray roles_arr,
    jobjectArray contents_arr,
    jint max_output_tokens,
    jfloat temperature,
    jfloat top_p,
    jint top_k,
    jfloat repetition_penalty,
    jobject callback
) {
    if (handle_ptr == 0 || callback == nullptr) return;
    auto * handle = reinterpret_cast<MnnLlmHandle *>(handle_ptr);
    if (handle->llm == nullptr) return;
    handle->cancelled.store(false);

    jclass cb_class = env->GetObjectClass(callback);
    jmethodID on_token = env->GetMethodID(cb_class, "onToken", "(Ljava/lang/String;)V");
    jmethodID is_cancelled = env->GetMethodID(cb_class, "isCancelled", "()Z");
    env->DeleteLocalRef(cb_class);
    if (on_token == nullptr || is_cancelled == nullptr) return;

    const auto roles = string_array(env, roles_arr);
    const auto contents = string_array(env, contents_arr);
    if (roles.empty() || roles.size() != contents.size()) return;

    try {
        std::ostringstream cfg;
        cfg << "{"
            << "\"temperature\":" << temperature << ","
            << "\"topP\":" << top_p << ","
            << "\"topK\":" << top_k << ","
            << "\"penalty\":" << repetition_penalty << ","
            << "\"max_new_tokens\":" << (max_output_tokens > 0 ? max_output_tokens : 1024)
            << "}";
        handle->llm->set_config(cfg.str());
        handle->llm->reset();

        MNN::Transformer::ChatMessages prompts;
        prompts.reserve(roles.size());
        for (size_t i = 0; i < roles.size(); ++i) {
            prompts.emplace_back(roles[i], contents[i]);
        }

        Utf8JniStreamBuf streambuf(env, callback, on_token, is_cancelled, handle);
        std::ostream stream(&streambuf);
        handle->llm->response(prompts, &stream, nullptr, max_output_tokens > 0 ? max_output_tokens : -1);
        streambuf.finish();
    } catch (const std::exception & e) {
        __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "MNN LLM generate exception: %s", e.what());
    } catch (...) {
        __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "Unknown MNN LLM generate exception");
    }
}

JNIEXPORT void JNICALL
Java_io_legado_app_data_repository_MnnLlmNativeBridge_nativeCancel(
    JNIEnv * /* env */,
    jclass /* clazz */,
    jlong handle_ptr
) {
    if (handle_ptr == 0) return;
    auto * handle = reinterpret_cast<MnnLlmHandle *>(handle_ptr);
    handle->cancelled.store(true);
    if (handle->llm != nullptr) {
        if (auto * ctx = const_cast<MNN::Transformer::LlmContext *>(handle->llm->getContext())) {
            ctx->status = MNN::Transformer::LlmStatus::USER_CANCEL;
        }
    }
}

JNIEXPORT void JNICALL
Java_io_legado_app_data_repository_MnnLlmNativeBridge_nativeFree(
    JNIEnv * /* env */,
    jclass /* clazz */,
    jlong handle_ptr
) {
    if (handle_ptr == 0) return;
    delete reinterpret_cast<MnnLlmHandle *>(handle_ptr);
}

} // extern "C"
