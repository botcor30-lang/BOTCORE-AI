package ai.botcore.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private data class DownloadableModel(
    val name: String,
    val fileName: String,
    val size: String,
    val ram: String,
    val description: String,
    val url: String
)

private val downloadableModels = listOf(
    DownloadableModel(
        "Qwen2.5 0.5B Instruct · Q4_K_M",
        "qwen2.5-0.5b-instruct-q4_k_m.gguf",
        "≈ 491 MB", "от 2 GB свободной RAM",
        "Самая лёгкая модель для коротких ответов и простых задач.",
        "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf"
    ),
    DownloadableModel(
        "Llama 3.2 1B Instruct · Q4_K_M",
        "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
        "≈ 808 MB", "от 3 GB свободной RAM",
        "Компактный универсальный чат.",
        "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf"
    ),
    DownloadableModel(
        "Qwen2.5 1.5B Instruct · Q4_K_M",
        "Qwen2.5-1.5B-Instruct-Q4_K_M.gguf",
        "≈ 986 MB", "от 3.5 GB свободной RAM",
        "Лучший стартовый баланс качества и размера для телефона.",
        "https://huggingface.co/bartowski/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/Qwen2.5-1.5B-Instruct-Q4_K_M.gguf"
    )
)

private suspend fun downloadModel(model: DownloadableModel, target: File, onProgress: (Int) -> Unit) {
    withContext(Dispatchers.IO) {
        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, target.name + ".part")
        val connection = (URL(model.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 60000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "BOTCORE-AI-Android")
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) error("Сервер вернул HTTP ${connection.responseCode}")
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                temp.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        copied += n
                        if (total > 0) {
                            val percent = ((copied * 100) / total).toInt().coerceIn(0, 100)
                            withContext(Dispatchers.Main) { onProgress(percent) }
                        }
                    }
                }
            }
            if (temp.length() < 1024 * 1024) error("Скачанный файл слишком маленький и не похож на GGUF-модель")
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) error("Не удалось сохранить модель")
        } catch (t: Throwable) {
            temp.delete()
            throw t
        } finally {
            connection.disconnect()
        }
    }
}

@Composable
fun ModelCatalogDialog(onDismiss: () -> Unit, onModelDownloaded: (File) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (downloading == null) onDismiss() },
        title = { Text("Библиотека локальных ИИ") },
        text = {
            Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState())) {
                Text(
                    "Скачивай модели прямо сюда. После загрузки BOTCORE попробует открыть выбранный GGUF на устройстве. Нужен Wi-Fi или мобильный интернет; размер указан приблизительно.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(12.dp))
                downloadableModels.forEach { model ->
                    val isDownloading = downloading == model.fileName
                    val installed = File(context.filesDir, "models/${model.fileName}").exists()
                    Card(Modifier.fillMaxWidth().padding(bottom = 9.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(model.name, style = MaterialTheme.typography.titleSmall)
                            Text("${model.size} · ${model.ram}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(5.dp))
                            Text(model.description, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            if (isDownloading) {
                                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                                Text("Скачивание: $progress%", style = MaterialTheme.typography.labelSmall)
                            } else {
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Button(
                                        enabled = downloading == null,
                                        onClick = {
                                            downloading = model.fileName
                                            progress = 0
                                            error = null
                                            scope.launch {
                                                val file = File(context.filesDir, "models/${model.fileName}")
                                                try {
                                                    downloadModel(model, file) { progress = it }
                                                    downloading = null
                                                    onModelDownloaded(file)
                                                } catch (t: Throwable) {
                                                    error = t.message ?: "Не удалось скачать модель"
                                                    downloading = null
                                                }
                                            }
                                        }
                                    ) { Text(if (installed) "Скачать заново" else "Скачать модель") }
                                    if (installed) {
                                        Spacer(Modifier.width(8.dp))
                                        Text("Есть на устройстве", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Генерация изображений пока не включена: для неё нужен отдельный diffusion-движок и отдельные веса. Эти три загрузки являются текстовыми моделями.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, enabled = downloading == null) { Text("Закрыть") } }
    )
}
