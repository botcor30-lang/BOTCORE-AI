#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <algorithm>
#include "llama.h"

static llama_model * g_model = nullptr;
static llama_context * g_ctx = nullptr;
static llama_sampler * g_sampler = nullptr;
static std::mutex g_mutex;

extern "C" JNIEXPORT jboolean JNICALL
Java_ai_botcore_app_LocalModelEngine_nativeLoad(JNIEnv * env, jobject, jstring jpath) {
    std::lock_guard<std::mutex> lock(g_mutex);
    const char * path = env->GetStringUTFChars(jpath, nullptr);
    if (!path) return JNI_FALSE;

    if (g_sampler) { llama_sampler_free(g_sampler); g_sampler = nullptr; }
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }

    llama_backend_init();
    auto mp = llama_model_default_params();
    mp.n_gpu_layers = 0; // CPU-first for broad Android compatibility
    g_model = llama_model_load_from_file(path, mp);
    env->ReleaseStringUTFChars(jpath, path);
    if (!g_model) return JNI_FALSE;

    auto cp = llama_context_default_params();
    cp.n_ctx = 1024;
    cp.n_batch = 512;
    cp.n_ubatch = 128;
    cp.n_threads = std::max(2, (int) std::thread::hardware_concurrency() - 1);
    cp.n_threads_batch = cp.n_threads;
    g_ctx = llama_init_from_model(g_model, cp);
    if (!g_ctx) {
        llama_model_free(g_model);
        g_model = nullptr;
        return JNI_FALSE;
    }
    auto sp = llama_sampler_chain_default_params();
    g_sampler = llama_sampler_chain_init(sp);
    llama_sampler_chain_add(g_sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(g_sampler, llama_sampler_init_top_p(0.90f, 1));
    llama_sampler_chain_add(g_sampler, llama_sampler_init_temp(0.75f));
    llama_sampler_chain_add(g_sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
    return JNI_TRUE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_ai_botcore_app_LocalModelEngine_nativeGenerate(JNIEnv * env, jobject, jstring jprompt, jint max_tokens) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_model || !g_ctx || !g_sampler) return env->NewStringUTF("Сначала загрузите локальную GGUF-модель BOTCORE.");
    const char * prompt = env->GetStringUTFChars(jprompt, nullptr);
    if (!prompt) return env->NewStringUTF("");
    const llama_vocab * vocab = llama_model_get_vocab(g_model);
    const int32_t needed = llama_tokenize(vocab, prompt, (int32_t) strlen(prompt), nullptr, 0, true, false);
    if (needed <= 0) {
        env->ReleaseStringUTFChars(jprompt, prompt);
        return env->NewStringUTF("Не удалось токенизировать запрос.");
    }
    std::vector<llama_token> tokens((size_t)needed);
    const int32_t count = llama_tokenize(vocab, prompt, (int32_t) strlen(prompt), tokens.data(), needed, true, false);
    env->ReleaseStringUTFChars(jprompt, prompt);
    if (count <= 0) return env->NewStringUTF("Ошибка токенизации запроса.");
    if (llama_decode(g_ctx, llama_batch_get_one(tokens.data(), count)) != 0)
        return env->NewStringUTF("Не удалось обработать запрос. Попробуйте сократить контекст.");

    std::string output;
    const int limit = std::clamp((int)max_tokens, 1, 512);
    for (int i = 0; i < limit; ++i) {
        const llama_token token = llama_sampler_sample(g_sampler, g_ctx, -1);
        if (token == llama_vocab_eos(vocab) || token == llama_vocab_is_eog(vocab, token)) break;
        char piece[256];
        const int n = llama_token_to_piece(vocab, token, piece, sizeof(piece), 0, true);
        if (n > 0) output.append(piece, (size_t)n);
        if (llama_decode(g_ctx, llama_batch_get_one(const_cast<llama_token*>(&token), 1)) != 0) break;
    }
    return env->NewStringUTF(output.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_ai_botcore_app_LocalModelEngine_nativeRelease(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (g_sampler) { llama_sampler_free(g_sampler); g_sampler = nullptr; }
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
}
