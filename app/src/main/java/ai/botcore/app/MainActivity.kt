package ai.botcore.app

import android.net.Uri
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val Bg = Color(0xFF212121)
private val Panel = Color(0xFF2F2F2F)
private val Panel2 = Color(0xFF3A3A3A)
private val Accent = Color(0xFFECECEC)
private val MainText = Color(0xFFECECEC)
private val Muted = Color(0xFF9B9B9B)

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
    var imagePrompt by remember { mutableStateOf("") }
    var imageBusy by remember { mutableStateOf(false) }
    var imageProgress by remember { mutableIntStateOf(0) }
    var imageStatus by remember { mutableStateOf("Скачай модель один раз, затем создавай изображения офлайн.") }
    var generatedImagePath by remember { mutableStateOf<String?>(null) }
    val imageModelDir = remember { File(context.filesDir, "models/sd15-mnn") }
    val imageEngine = remember { LocalImageEngine() }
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
                    Text("Библиотека локальных моделей", Modifier.clickable { showCatalog = true; showMenu = false }.padding(vertical = 10.dp), color = MainText, fontWeight = FontWeight.SemiBold)
                    Text("Генерация изображений", Modifier.clickable { showImageInfo = true; showMenu = false }.padding(vertical = 10.dp), color = MainText, fontWeight = FontWeight.SemiBold)
                    Text("Импортировать GGUF-модель", Modifier.clickable { modelPicker.launch(arrayOf("application/octet-stream", "*/*")); showMenu = false }.padding(vertical = 12.dp), color = MainText)
                    Text("BOTCORE+", Modifier.clickable { showSubscription = true; showMenu = false }.padding(vertical = 10.dp), color = Muted)
                }
            }
            if (messages.isEmpty()) {
                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(58.dp).background(Panel2, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.AutoAwesome, null, tint = Accent, modifier = Modifier.size(28.dp)) }
                    Spacer(Modifier.height(18.dp))
                    Text("Чем могу помочь?", fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text("Локальный ИИ. Ваши модели остаются на устройстве.", color = Muted, fontSize = 12.sp)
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
                            Column(Modifier.widthIn(max = 310.dp).background(if (msg.fromUser) Panel else Color.Transparent, RoundedCornerShape(18.dp)).padding(if (msg.fromUser) 14.dp else 2.dp)) {
                                Text(if (msg.fromUser) "Вы" else "BOTCORE", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                    BasicTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), textStyle = androidx.compose.ui.text.TextStyle(color = MainText, fontSize = 15.sp), decorationBox = { inner -> if (prompt.isEmpty()) Text("Спросите что угодно", color = Muted, fontSize = 14.sp); inner() })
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
        if (showImageInfo) AlertDialog(
            onDismissRequest = { if (!imageBusy) showImageInfo = false },
            containerColor = Panel,
            title = { Text("BOTCORE Image · локально") },
            text = {
                Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                    Text("Установщик локальной модели Stable Diffusion 1.5. Скачай компоненты один раз, затем создавай изображения без API и интернета.", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = imagePrompt,
                        onValueChange = { imagePrompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Опиши изображение") },
                        minLines = 3,
                        maxLines = 5
                    )
                    Spacer(Modifier.height(10.dp))
                    val imageModelReady = listOf("text_encoder.mnn", "tokenizer.mtok", "unet.mnn", "vae_decoder.mnn", "text_encoder.mnn.weight", "unet.mnn.weight", "vae_decoder.mnn.weight").all { File(imageModelDir, it).exists() && File(imageModelDir, it).length() > 0 }
                    if (!imageModelReady) {
                        Button(
                            enabled = !imageBusy,
                            onClick = {
                                imageBusy = true
                                imageProgress = 0
                                imageStatus = "Подготовка загрузки модели примерно 1.2 ГБ…"
                                scope.launch {
                                    try {
                                        downloadSd15ImageModel(imageModelDir) { percent, fileName ->
                                            imageProgress = percent
                                            imageStatus = "Скачивание $fileName · $percent%"
                                        }
                                        imageStatus = "Модель установлена. Теперь можно создавать изображения офлайн."
                                    } catch (t: Throwable) {
                                        imageStatus = "Ошибка загрузки: ${t.message}"
                                    } finally {
                                        imageBusy = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Panel2)
                        ) { Text(if (imageBusy) "Скачивание…" else "Скачать модель · ≈1.2 ГБ") }
                    } else {
                        Text("Модель Stable Diffusion 1.5 установлена", color = Accent, fontSize = 12.sp)
                        Button(
                            enabled = !imageBusy && imagePrompt.isNotBlank(),
                            onClick = {
                                imageBusy = true
                                imageStatus = "Генерация на телефоне. CPU может работать медленно…"
                                scope.launch {
                                    val output = File(context.filesDir, "generated/BOTCORE-${System.currentTimeMillis()}.png")
                                    val error = withContext(Dispatchers.IO) {
                                        runCatching {
                                            imageEngine.generate(imageModelDir, imagePrompt.trim(), output, 10, -1)
                                        }.getOrElse { it.message ?: "Ошибка запуска генератора" }
                                    }
                                    imageBusy = false
                                    if (error.isEmpty() && output.exists()) {
                                        generatedImagePath = output.absolutePath
                                        imageStatus = "Готово. Изображение создано полностью локально."
                                    } else {
                                        imageStatus = error.ifBlank { "Не удалось создать изображение." }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Accent),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (imageBusy) "Создаю…" else "Создать изображение", color = Bg) }
                        TextButton(onClick = { imageModelDir.deleteRecursively(); imageStatus = "Модель удалена. Освобождено место на устройстве." }, enabled = !imageBusy, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.DeleteOutline, null); Spacer(Modifier.width(6.dp)); Text("Удалить модель", color = Muted) }
                    }
                    if (imageBusy && imageProgress > 0) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { imageProgress / 100f }, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(imageStatus, color = Muted, fontSize = 11.sp)
                    if (generatedImagePath != null) {
                        val bitmap = remember(generatedImagePath) { BitmapFactory.decodeFile(generatedImagePath) }
                        if (bitmap != null) {
                            Spacer(Modifier.height(12.dp))
                            Image(bitmap.asImageBitmap(), contentDescription = "Созданное изображение", modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Важно: модель занимает около 1.2 ГБ. На телефоне с 6 ГБ RAM генерация может быть медленной или завершиться нехваткой памяти.", color = Muted, fontSize = 10.sp)
                }
            },
            confirmButton = { TextButton(onClick = { if (!imageBusy) showImageInfo = false }, enabled = !imageBusy) { Text("Закрыть") } }
        )
    }
}
