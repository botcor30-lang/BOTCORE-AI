package ai.botcore.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material.icons.filled.ChevronDown
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    var prompt by remember { mutableStateOf("") }
    var selectedModel by remember { mutableStateOf("BOTCORE 1B · Preview") }
    var showModels by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showSubscription by remember { mutableStateOf(false) }
    var showImageInfo by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<ChatMessage>() }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Accent,
        onBackground = MainText, onSurface = MainText
    )) {
        Column(Modifier.fillMaxSize().background(Bg)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showMenu = !showMenu }) {
                        Icon(Icons.Default.Menu, "Меню", tint = MainText)
                    }
                    Box {
                        Row(Modifier.clickable { showModels = true }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("BOTCORE AI", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Icon(Icons.Default.ChevronDown, null, tint = Muted)
                        }
                        DropdownMenu(expanded = showModels, onDismissRequest = { showModels = false }) {
                            listOf("BOTCORE 1B · Preview", "BOTCORE Fast · Planned", "BOTCORE Reasoning · Planned").forEach {
                                DropdownMenuItem(text = { Text(it) }, onClick = {
                                    selectedModel = it
                                    showModels = false
                                })
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showSubscription = true }) {
                        Icon(Icons.Default.WorkspacePremium, "Подписка", tint = Accent)
                    }
                    IconButton(onClick = { messages.clear() }) {
                        Icon(Icons.Default.Add, "Новый чат", tint = MainText)
                    }
                }
            }
            if (showMenu) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .background(Panel, RoundedCornerShape(16.dp)).padding(14.dp)) {
                    Text("История чатов", fontWeight = FontWeight.SemiBold)
                    Text("Новый чат", Modifier.clickable { messages.clear(); showMenu = false }
                        .padding(vertical = 10.dp), color = Muted)
                    Text("Подписка BOTCORE+", Modifier.clickable { showSubscription = true; showMenu = false }
                        .padding(vertical = 10.dp), color = Muted)
                    Text("Настройки", Modifier.padding(vertical = 10.dp), color = Muted)
                }
            }
            if (messages.isEmpty()) {
                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(58.dp).background(Panel2, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AutoAwesome, null, tint = Accent, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("Чем займёмся?", fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text("BOTCORE AI · независимый ИИ-проект", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(24.dp))
                    Suggestion("Напиши код") { prompt = "Помоги написать код" }
                    Spacer(Modifier.height(8.dp))
                    Suggestion("Объясни сложную тему") { prompt = "Объясни сложную тему простыми словами" }
                }
                Spacer(Modifier.weight(1f))
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(messages) { msg ->
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start) {
                            Column(Modifier.widthIn(max = 310.dp)
                                .background(if (msg.fromUser) Panel2 else Panel, RoundedCornerShape(18.dp))
                                .padding(14.dp)) {
                                Text(if (msg.fromUser) "Вы" else "BOTCORE AI", color = Accent,
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Text(msg.text, color = MainText, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(24.dp)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showImageInfo = true }) {
                        Icon(Icons.Default.Image, "Создать изображение", tint = Muted)
                    }
                    BasicTextField(value = prompt, onValueChange = { prompt = it },
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(color = MainText, fontSize = 15.sp),
                        decorationBox = { inner ->
                            if (prompt.isEmpty()) Text("Спросите BOTCORE AI", color = Muted, fontSize = 14.sp)
                            inner()
                        })
                    IconButton(onClick = {
                        val q = prompt.trim()
                        if (q.isNotEmpty()) {
                            messages.add(ChatMessage(q, true))
                            messages.add(ChatMessage("Интерфейс готов. Локальная языковая модель ещё не подключена. Это сборка интерфейса, а не обученная нейросеть.", false))
                            prompt = ""
                        }
                    }, modifier = Modifier.background(Accent, CircleShape).size(40.dp)) {
                        Icon(Icons.Default.ArrowUpward, "Отправить", tint = Bg)
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text("Модель: $selectedModel · режим разработки", color = Muted, fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
        if (showSubscription) AlertDialog(onDismissRequest = { showSubscription = false },
            containerColor = Panel, title = { Text("BOTCORE+") },
            text = { Text("Экран подписки подготовлен. Реальная оплата пока не подключена. Для неё нужны Google Play Billing, товары и серверная проверка покупок.") },
            confirmButton = { TextButton(onClick = { showSubscription = false }) { Text("Понятно") } })
        if (showImageInfo) AlertDialog(onDismissRequest = { showImageInfo = false },
            containerColor = Panel, title = { Text("Локальная генерация изображений") },
            text = { Text("Кнопка интерфейса добавлена. Генератор и модель изображений ещё не встроены. Для локальной генерации потребуется отдельная оптимизированная модель.") },
            confirmButton = { TextButton(onClick = { showImageInfo = false }) { Text("Закрыть") } })
    }
}

@Composable
private fun Suggestion(label: String, onClick: () -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(14.dp),
        modifier = Modifier.clickable(onClick = onClick)) {
        Text(label, Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            color = MainText, fontSize = 12.sp)
    }
}
