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
        Box(Modifier.fillMaxSize().background(Bg)) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showMenu = !showMenu }) { Icon(Icons.Default.Menu, "Меню", tint = MainText) }
                        Box {
                            Row(Modifier.clickable { showModels = true }.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("BOTCORE", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MainText)
                                Spacer(Modifier.width(5.dp))
                                Icon(Icons.Default.KeyboardArrowDown, null, tint = Muted)
                            }
                            DropdownMenu(expanded = showModels, onDismissRequest = { showModels = false }) {
                                listOf("BOTCORE Local · GGUF", "BOTCORE 1B · In training", "BOTCORE Vision · Planned").forEach {
                                    DropdownMenuItem(text = { Column {
                                        Text(it, color = MainText, fontWeight = FontWeight.Medium)
                                        Text(if (it == selectedModel) "Выбрана" else "Локальная модель", color = Muted, fontSize = 11.sp)
                                    } }, onClick = { selectedModel = it; showModels = false })
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showSubscription = true }) { Icon(Icons.Default.WorkspacePremium, "BOTCORE+", tint = MainText) }
                        IconButton(onClick = { messages.clear(); prompt = ""; status = if (modelReady) "Локальная модель готова" else "Загрузите локальную модель" }) {
                            Icon(Icons.Default.Add, "Новый чат", tint = MainText)
                        }
                    }
                }

                if (messages.isEmpty()) {
                    Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Box(Modifier.size(54.dp).background(Panel2, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AutoAwesome, null, tint = MainText, modifier = Modifier.size(27.dp))
                        }
                        Spacer(Modifier.height(22.dp))
                        Text("Чем я могу помочь?", fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = MainText)
                        Spacer(Modifier.height(26.dp))
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SuggestionCard("Объясни сложную тему", "Коротко и понятным языком", Modifier.weight(1f)) { prompt = "Объясни сложную тему простыми словами: " }
                                SuggestionCard("Напиши текст", "Письмо, пост или идея", Modifier.weight(1f)) { prompt = "Помоги написать текст: " }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SuggestionCard("Помоги разобраться", "Разложи задачу по шагам", Modifier.weight(1f)) { prompt = "Помоги разобраться с задачей: " }
                                SuggestionCard("Придумай идею", "Найди необычный подход", Modifier.weight(1f)) { prompt = "Придумай несколько необычных идей для: " }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(status, color = Muted, fontSize = 11.sp)
                        if (!modelReady) TextButton(onClick = { showCatalog = true }) { Text("Выбрать локальную модель", color = Accent) }
                    }
                } else {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        items(messages) { msg ->
                            if (msg.fromUser) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Box(Modifier.widthIn(max = 310.dp).background(Panel2, RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 12.dp)) {
                                        Text(msg.text, color = MainText, fontSize = 15.sp, lineHeight = 22.sp)
                                    }
                                }
                            } else {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                    Box(Modifier.size(30.dp).background(Color(0xFF10A37F), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                                        Text("B", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("BOTCORE", color = MainText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(5.dp))
                                        Text(msg.text, color = MainText, fontSize = 15.sp, lineHeight = 23.sp)
                                    }
                                }
                            }
                        }
                        if (busy) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(16.dp), color = Muted, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Думаю…", color = Muted, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(28.dp)).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 7.dp)) {
                        BasicTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), textStyle = androidx.compose.ui.text.TextStyle(color = MainText, fontSize = 15.sp, lineHeight = 22.sp), minLines = 1, maxLines = 6, decorationBox = { inner ->
                            if (prompt.isEmpty()) Text("Спросите что угодно", color = Muted, fontSize = 15.sp)
                            inner()
                        })
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.Add, "Инструменты", tint = Muted) }
                            IconButton(onClick = { showImageInfo = true }) { Icon(Icons.Default.Image, "Создать изображение", tint = Muted) }
                            Spacer(Modifier.weight(1f))
                            Box(Modifier.size(38.dp).background(if (prompt.isNotBlank() && modelReady && !busy) Accent else Panel2, CircleShape).clickable(enabled = prompt.isNotBlank() && modelReady && !busy) {
                                val q = prompt.trim()
                                messages.add(ChatMessage(q, true)); prompt = ""; busy = true
                                scope.launch {
                                    val answer = withContext(Dispatchers.IO) {
                                        runCatching { engine.generate("User: $q\nAssistant:", 256) }.getOrElse { "Ошибка локального запуска: ${it.message}" }
                                    }
                                    messages.add(ChatMessage(answer, false)); busy = false
                                }
                            }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.ArrowUpward, "Отправить", tint = if (prompt.isNotBlank() && modelReady && !busy) Bg else Muted)
                            }
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(if (modelReady) "BOTCORE может ошибаться. Проверяйте важную информацию." else "Для ответов установите локальную языковую модель.", color = Muted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }

            if (showMenu) {
                Row(Modifier.fillMaxSize().background(Color(0x99000000))) {
                    Column(Modifier.fillMaxHeight().width(300.dp).background(Color(0xFF171717)).padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("BOTCORE", color = MainText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { showMenu = false }) { Text("Закрыть", color = Muted) }
                        }
                        Spacer(Modifier.height(14.dp))
                        DrawerAction("＋   Новый чат") { messages.clear(); prompt = ""; showMenu = false }
                        DrawerAction("⌕   Библиотека моделей") { showCatalog = true; showMenu = false }
                        DrawerAction("▧   Создать изображение") { showImageInfo = true; showMenu = false }
                        DrawerAction("⇧   Импортировать GGUF") { modelPicker.launch(arrayOf("application/octet-stream", "*/*")); showMenu = false }
                        DrawerAction("✦   BOTCORE+") { showSubscription = true; showMenu = false }
                        Spacer(Modifier.height(22.dp))
                        Text("Текущая модель", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(7.dp))
                        Text(selectedModel, color = MainText, fontSize = 13.sp)
                        Spacer(Modifier.weight(1f))
                        Text("Локальные данные остаются на устройстве", color = Muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.fillMaxSize().clickable { showMenu = false })
                }
            }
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

@Composable
private fun SuggestionCard(title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.background(Color(0xFF2F2F2F), RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(14.dp)) {
        Text(title, color = Color(0xFFECECEC), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(5.dp))
        Text(subtitle, color = Color(0xFF9B9B9B), fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun DrawerAction(title: String, onClick: () -> Unit) {
    Text(title, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 13.dp), color = Color(0xFFECECEC), fontSize = 14.sp)
}
