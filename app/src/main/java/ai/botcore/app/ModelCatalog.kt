package ai.botcore.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class ModelCard(
    val name: String,
    val size: String,
    val ram: String,
    val purpose: String,
    val note: String
)

@Composable
fun ModelCatalogDialog(onDismiss: () -> Unit, onImport: () -> Unit) {
    val models = listOf(
        ModelCard("Qwen2.5 0.5B Instruct · Q4", "≈ 0.4 GB", "от 2 GB свободной RAM", "Быстрые ответы, простые команды и короткие тексты", "Самый лёгкий вариант"),
        ModelCard("Gemma 3 1B IT · Q4", "≈ 0.7 GB", "от 2.5 GB свободной RAM", "Общение, краткие объяснения, базовое понимание изображений зависит от сборки", "Нужен GGUF-файл с поддерживаемой архитектурой"),
        ModelCard("Llama 3.2 1B Instruct · Q4", "≈ 0.8 GB", "от 3 GB свободной RAM", "Повседневный чат и инструкции", "Компактная модель"),
        ModelCard("SmolLM2 1.7B Instruct · Q4", "≈ 1.0 GB", "от 3.5 GB свободной RAM", "Тексты, суммаризация и простые задачи", "Средний вариант"),
        ModelCard("Qwen2.5 1.5B Instruct · Q4", "≈ 1.0 GB", "от 3.5 GB свободной RAM", "Универсальный чат, языковые задачи и простая логика", "Хороший стартовый баланс"),
        ModelCard("Qwen2.5 3B Instruct · Q4", "≈ 2.0 GB", "от 5 GB свободной RAM", "Более сложные ответы и рассуждения", "На телефоне с 6 GB может работать нестабильно"),
        ModelCard("Phi-2 · Q4", "≈ 1.6 GB", "от 4 GB свободной RAM", "Технические вопросы и код", "Старая модель, не лучший выбор для диалога")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Локальная библиотека моделей") },
        text = {
            Column(Modifier.heightIn(max = 470.dp).verticalScroll(rememberScrollState())) {
                Text("Это совместимые семейства для поиска GGUF-сборок. Размеры и RAM приблизительные: фактическая нагрузка зависит от контекста и телефона.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                models.forEach { model ->
                    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(model.name, style = MaterialTheme.typography.titleSmall)
                            Text("${model.size}  ·  ${model.ram}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(model.purpose, style = MaterialTheme.typography.bodySmall)
                            Text(model.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Генерация изображений: Q-Dream / DreamShaper 8 LCM INT8, около 1.1 GB, CPU-сборка для arm64, 384×384 и 6 шагов. Для телефона с 6 GB RAM это перспективный вариант, но в BOTCORE ещё не подключён сам MNN diffusion runtime, поэтому сейчас генерация не заявляется как рабочая.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onImport) { Text("Импортировать GGUF") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}
