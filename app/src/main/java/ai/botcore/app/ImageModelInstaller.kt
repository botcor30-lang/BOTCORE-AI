package ai.botcore.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private data class ImageModelPart(val name: String, val minimumBytes: Long)

private val sd15Parts = listOf(
    ImageModelPart("text_encoder.mnn", 100_000),
    ImageModelPart("tokenizer.mtok", 500_000),
    ImageModelPart("unet.mnn", 100_000),
    ImageModelPart("vae_decoder.mnn", 50_000),
    ImageModelPart("text_encoder.mnn.weight", 100_000_000),
    ImageModelPart("unet.mnn.weight", 500_000_000),
    ImageModelPart("vae_decoder.mnn.weight", 20_000_000)
)

suspend fun downloadSd15ImageModel(
    destination: File,
    onProgress: (Int, String) -> Unit
): File = withContext(Dispatchers.IO) {
    destination.mkdirs()
    val base = "https://huggingface.co/LlamaPal/Stable-Diffusion-1.5-MNN/resolve/main/"
    val totalParts = sd15Parts.size
    sd15Parts.forEachIndexed { index, part ->
        val target = File(destination, part.name)
        if (target.exists() && target.length() >= part.minimumBytes) {
            withContext(Dispatchers.Main) { onProgress(((index + 1) * 100) / totalParts, part.name) }
            return@forEachIndexed
        }
        val temp = File(destination, part.name + ".part")
        val connection = (URL(base + part.name).openConnection() as HttpURLConnection).apply {
            connectTimeout = 30000
            readTimeout = 120000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "BOTCORE-AI-Android")
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) error("Не удалось скачать ${part.name}: HTTP ${connection.responseCode}")
            connection.inputStream.use { input ->
                temp.outputStream().buffered().use { output ->
                    val buffer = ByteArray(256 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        val partPercent = if (connection.contentLengthLong > 0) {
                            (downloaded * 100 / connection.contentLengthLong).toInt().coerceIn(0, 100)
                        } else 0
                        val overall = ((index * 100) + partPercent) / totalParts
                        withContext(Dispatchers.Main) { onProgress(overall, part.name) }
                    }
                }
            }
            if (temp.length() < part.minimumBytes) error("Файл ${part.name} скачался не полностью")
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) error("Не удалось сохранить ${part.name}")
        } catch (t: Throwable) {
            temp.delete()
            throw t
        } finally {
            connection.disconnect()
        }
    }
    val required = listOf("text_encoder.mnn", "tokenizer.mtok", "unet.mnn", "vae_decoder.mnn")
    val missing = required.filter { !File(destination, it).exists() }
    if (missing.isNotEmpty()) error("В комплекте не хватает: ${missing.joinToString()}")
    destination
}
