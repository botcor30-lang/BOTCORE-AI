#include <jni.h>
#include <memory>
#include <mutex>
#include <string>
#include <exception>
#include "diffusion/diffusion.hpp"
#include <MNN/MNNForwardType.h>

using MNN::DIFFUSION::Diffusion;
using MNN::DIFFUSION::DiffusionModelType;

static std::mutex image_mutex;

static std::string fromJava(JNIEnv* env, jstring value) {
    if (!value) return {};
    const char* chars = env->GetStringUTFChars(value, nullptr);
    if (!chars) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

extern "C" JNIEXPORT jstring JNICALL
Java_ai_botcore_app_LocalImageEngine_nativeGenerate(
        JNIEnv* env, jobject, jstring modelDir, jstring prompt,
        jstring outputPath, jint steps, jint seed) {
    std::lock_guard<std::mutex> lock(image_mutex);
    try {
        const std::string dir = fromJava(env, modelDir);
        const std::string text = fromJava(env, prompt);
        const std::string output = fromJava(env, outputPath);
        if (dir.empty() || text.empty() || output.empty()) {
            return env->NewStringUTF("Путь к модели, запрос или путь сохранения пуст.");
        }

        std::unique_ptr<Diffusion> diffusion(Diffusion::createDiffusion(
                dir, DiffusionModelType::STABLE_DIFFUSION_1_5,
                MNN_FORWARD_CPU, 0));
        if (!diffusion) return env->NewStringUTF("Не удалось создать MNN Diffusion.");
        if (!diffusion->load()) return env->NewStringUTF("Не удалось загрузить модель. Проверьте комплект файлов и свободную память.");

        const bool ok = diffusion->run(text, output, steps, seed,
                                       [](int) {});
        if (!ok) return env->NewStringUTF("Генерация завершилась ошибкой MNN.");
        return env->NewStringUTF("");
    } catch (const std::exception& e) {
        return env->NewStringUTF(e.what());
    } catch (...) {
        return env->NewStringUTF("Неизвестная ошибка локального генератора.");
    }
}
