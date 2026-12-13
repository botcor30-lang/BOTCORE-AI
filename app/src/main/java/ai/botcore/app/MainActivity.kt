package ai.botcore.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val Bg = Color(0xFF090B0E)
private val Panel = Color(0xFF14181E)
private val Panel2 = Color(0xFF1B222B)
private val Accent = Color(0xFF9BC9E8)
private val MainText = Color(0xFFE9EEF3)
private val Muted = Color(0xFF8D9AA7)

data class ChatMessage(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BotcoreApp() }
    }
}

@Composable
fun BotcoreApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { LocalModelEngine() }
    var prompt by remember { mutableStateOf("") }
    var selectedModel by remember { mutableStateOf("BOTCORE Local · GGUF") }
    var showModels by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showSubscription by remember { mutableStateOf(false) }
    var showImageInfo by remember { mutableStateOf(false) }
    var showCatalog by remember { mutableStateOf(false) }
    var modelReady by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Выберите локальный файл модели .gguf") }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val modelFile = remember { File(context.filesDir, "models/botcore.gguf") }

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            status = "Копирование и загрузка модели…"
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        modelFile.parentFile?.mkdirs()
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            modelFile.outputStream().use { output -> input.copyTo(output) }
                        } ?: error("Не удалось открыть выбранный файл")
                        engine.load(modelFile.absolutePath)
                    } catch (_: Throwable) { false }
                }
                modelReady = ok
                busy = false
                status = if (ok) "BOTCORE работает локально на устройстве" else "Не удалось загрузить GGUF. Проверьте совместимость модели и свободную память."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (modelFile.exists()) {
            busy = true
            val ok = withContext(Dispatchers.IO) { runCatching { engine.load(modelFile.absolutePath) }.getOrDefault(false) }
            modelReady = ok
            busy = false
            status = if (ok) "Локальная модель BOTCORE загружена" else "Не удалось загрузить сохранённую модель"
        }
    }
    DisposableEffect(Unit) { onDispose { engine.release() } }

    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Panel, primary = Accent, onBackground = MainText, onSurface = MainText)) {
        Column(Modifier.fillMaxSize().background(Bg)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showMenu = !showMenu }) { Icon(Icons.Default.Menu, "Меню", tint = MainText) }
                    Box {
                        Row(Modifier.clickable { showModels = true }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("BOTCORE AI", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Icon(Icons.Default.KeyboardArrowDown, null, tint = Muted)
                        }
                        DropdownMenu(expanded = showModels, onDismissRequest = { showModels = false }) {
                            listOf("BOTCORE Local · GGUF", "BOTCORE 1B · In training", "BOTCORE Vision · Planned").forEach {
                                DropdownMenuItem(text = { Text(it) }, onClick = { selectedModel = it; showModels = false })
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showSubscription = true }) { Icon(Icons.Default.WorkspacePremium, "Подписка", tint = Accent) }
                    IconButton(onClick = { messages.clear() }) { Icon(Icons.Default.Add, "Новый чат", tint = MainText) }
                }
            }
            if (showMenu) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).background(Panel, RoundedCornerShape(16.dp)).padding(14.dp)) {
                    Text("Библиотека локальных моделей", Modifier.clickable { showCatalog = true; showMenu = false }.padding(vertical = 10.dp), color = Accent, fontWeight = FontWeight.SemiBold)
                    Text("История чатов", fontWeight = FontWeight.SemiBold)
                    Text("Загрузить свою локальную модель (.gguf)", Modifier.clickable { modelPicker.launch(arrayOf("application/octet-stream", "*/*")); showMenu = false }.padding(vertical = 12.dp), color = Accent)
                    Text("Подписка BOTCORE+", Modifier.clickable { showSubscription = true; showMenu = false }.padding(vertical = 10.dp), color = Muted)
                }
            }
            if (messages.isEmpty()) {
                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(58.dp).background(Panel2, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.AutoAwesome, null, tint = Accent, modifier = Modifier.size(28.dp)) }
                    Spacer(Modifier.height(18.dp))
                    Text("Чем займёмся?", fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text("Собственный локальный ИИ. Без облачного API.", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(18.dp))
                    Text(status, color = if (modelReady) Accent else Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { modelPicker.launch(arrayOf("application/octet-stream", "*/*")) }, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Panel2)) { Text(if (busy) "Загрузка…" else "Загрузить GGUF-модель") }
                }
                Spacer(Modifier.weight(1f))
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(messages) { msg ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start) {
                            Column(Modifier.widthIn(max = 310.dp).background(if (msg.fromUser) Panel2 else Panel, RoundedCornerShape(18.dp)).padding(14.dp)) {
                                Text(if (msg.fromUser) "Вы" else "BOTCORE AI · LOCAL", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Text(msg.text, color = MainText, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(24.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showImageInfo = true }) { Icon(Icons.Default.Image, "Изображения", tint = Muted) }
                    BasicTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), textStyle = androidx.compose.ui.text.TextStyle(color = MainText, fontSize = 15.sp), decorationBox = { inner -> if (prompt.isEmpty()) Text("Спросите BOTCORE AI", color = Muted, fontSize = 14.sp); inner() })
                    IconButton(onClick = {
                        val q = prompt.trim()
                        if (q.isNotEmpty() && modelReady && !busy) {
                            messages.add(ChatMessage(q, true)); prompt = ""; busy = true
                            scope.launch {
                                val answer = withContext(Dispatchers.IO) {
                                    runCatching { engine.generate("User: $q\nAssistant:", 256) }.getOrElse { "Ошибка локального запуска: ${it.message}" }
                                }
                                messages.add(ChatMessage(answer, false)); busy = false
                            }
                        } else if (!modelReady) status = "Сначала загрузите GGUF-модель. Сейчас ответить нечем."
                    }, enabled = !busy, modifier = Modifier.background(if (modelReady) Accent else Panel2, CircleShape).size(40.dp)) {
                        Icon(Icons.Default.ArrowUpward, "Отправить", tint = if (modelReady) Bg else Muted)
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(if (modelReady) "Полностью локальный запуск · $selectedModel" else "Нет загруженных весов · локальный режим ожидает модель", color = Muted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
        if (showSubscription) AlertDialog(onDismissRequest = { showSubscription = false }, containerColor = Panel, title = { Text("BOTCORE+") }, text = { Text("Экран подписки подготовлен. Реальная оплата пока не подключена. Для неё нужны Google Play Billing и проверка покупок.") }, confirmButton = { TextButton(onClick = { showSubscription = false }) { Text("Понятно") } })
        if (showCatalog) ModelCatalogDialog(
            onDismiss = { showCatalog = false },
            onModelDownloaded = { file ->
                busy = true
                status = "Модель скачана. Загружаю в локальный движок…"
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { runCatching { engine.load(file.absolutePath) }.getOrDefault(false) }
                    modelReady = ok
                    busy = false
                    selectedModel = file.name
                    status = if (ok) "Модель готова. Запросы обрабатываются на устройстве." else "Файл скачан, но движок не смог его открыть. Проверьте формат и свободную RAM."
                    if (ok) showCatalog = false
                }
            }
        )
        if (showImageInfo) AlertDialog(onDismissRequest = { showImageInfo = false }, containerColor = Panel, title = { Text("BOTCORE Vision") }, text = { Text("Локальная генерация изображений будет отдельной моделью. Сейчас текстовый движок поддерживает только языковые GGUF-модели.") }, confirmButton = { TextButton(onClick = { showImageInfo = false }) { Text("Закрыть") } })
    }
}
