package ai.botcore.app

/**
 * Runs a user-supplied BOTCORE GGUF checkpoint on-device through llama.cpp.
 * No cloud API or remote inference is used by this engine.
 */
class LocalModelEngine {
    @Volatile private var loaded = false

    fun load(modelPath: String): Boolean {
        loaded = nativeLoad(modelPath)
        return loaded
    }

    fun generate(prompt: String, maxTokens: Int = 256): String {
        check(loaded) { "Локальная модель не загружена" }
        return nativeGenerate(prompt, maxTokens)
    }

    fun release() {
        if (loaded) nativeRelease()
        loaded = false
    }

    private external fun nativeLoad(modelPath: String): Boolean
    private external fun nativeGenerate(prompt: String, maxTokens: Int): String
    private external fun nativeRelease()

    companion object {
        init { System.loadLibrary("botcore_native") }
    }
}
