package ai.botcore.app

import java.io.File

/**
 * Local Stable Diffusion 1.5 through the MNN native runtime.
 * All inference happens on the device CPU; no API key or cloud service is used.
 */
class LocalImageEngine {
    fun generate(modelDir: File, prompt: String, output: File, steps: Int = 10, seed: Int = -1): String {
        require(modelDir.isDirectory) { "Сначала скачайте модель изображений." }
        output.parentFile?.mkdirs()
        return nativeGenerate(modelDir.absolutePath, prompt, output.absolutePath, steps, seed)
    }

    private external fun nativeGenerate(
        modelDir: String,
        prompt: String,
        outputPath: String,
        steps: Int,
        seed: Int
    ): String

    companion object {
        init { System.loadLibrary("botcore_native") }
    }
}
