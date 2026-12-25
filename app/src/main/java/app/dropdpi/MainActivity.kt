package app.dropdpi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.dropdpi.data.ResolverCatalog

private val Bg = Color(0xFF0D0E12)
private val Panel = Color(0xFF181A21)
private val Accent = Color(0xFFFF4055)
private val Muted = Color(0xFF969AA8)

data class ServerProfile(val name: String, val host: String, val port: String, val type: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DropDpiApp() }
    }
}

@Composable
private fun DropDpiApp() {
    var tab by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    val servers = remember {
        mutableStateListOf<ServerProfile>().apply {
            ResolverCatalog.presets.forEach { preset ->
                add(ServerProfile(preset.title, preset.endpoint, "443", preset.protocol))
            }
        }
    }
    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Panel, primary = Accent, onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Panel) {
                val labels = listOf("Главная", "Профили", "Серверы", "Настройки")
                val icons = listOf(Icons.Default.Home, Icons.Default.Tune, Icons.Default.Dns, Icons.Default.Settings)
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(selected = tab == index, onClick = { tab = index },
                        icon = { Icon(icons[index], contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, indicatorColor = Accent.copy(alpha = .14f), unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).background(Accent, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.WaterDrop, null, tint = Color.White)
                    }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text("DropDPI", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Text("NETWORK TOOLKIT", fontSize = 9.sp, color = Muted, letterSpacing = 2.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.MoreVert, null, tint = Muted)
                }
                when (tab) {
                    0 -> HomeScreen(running, servers.size) { running = !running }
                    1 -> ProfilesScreen()
                    2 -> ServersScreen(servers, { showAdd = true }, { servers.remove(it) })
                    else -> SettingsScreen()
                }
            }
        }
        if (showAdd) AddServerDialog({ showAdd = false }, { servers.add(it); showAdd = false })
    }
}

@Composable
private fun HomeScreen(running: Boolean, serverCount: Int, onToggle: () -> Unit) {
    Text("ПАНЕЛЬ УПРАВЛЕНИЯ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(14.dp))
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(26.dp)) {
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(112.dp).background(Accent.copy(alpha = .12f), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(82.dp).background(Accent.copy(alpha = .18f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(if (running) Icons.Default.Shield else Icons.Default.Security, null, tint = Accent, modifier = Modifier.size(42.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(if (running) "Включено" else "Отключено", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(if (running) "Демонстрационный режим" else "Готово к настройке", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(20.dp))
            Button(onClick = onToggle, modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(17.dp)) {
                Icon(if (running) Icons.Default.Stop else Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(8.dp))
                Text(if (running) "ОСТАНОВИТЬ" else "ЗАПУСТИТЬ", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Text("Пока это интерфейсный прототип: сетевой движок ещё не подключён.", color = Muted, fontSize = 11.sp)
        }
    }
    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard("ПРОФИЛИ", "03", Modifier.weight(1f))
        StatCard("СЕРВЕРЫ", serverCount.toString().padStart(2, '0'), Modifier.weight(1f))
    }
    Spacer(Modifier.height(18.dp))
    Text("БЫСТРЫЙ ДОСТУП", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(10.dp))
    InfoRow(Icons.Default.Tune, "Параметры подключения", "Режимы и сетевые параметры")
    InfoRow(Icons.Default.Dns, "Серверы и DNS", "Управление адресами")
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(17.dp)) {
            Text(label, color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(Panel, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Accent) }
        Spacer(Modifier.width(12.dp))
        Column { Text(title, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 11.sp) }
        Spacer(Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, null, tint = Muted)
    }
}

@Composable
private fun ProfilesScreen() {
    Text("ПРОФИЛИ ПОДКЛЮЧЕНИЯ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    Spacer(Modifier.height(14.dp))
    listOf("Автоматический", "Базовый", "Ручная настройка").forEachIndexed { i, name ->
        Card(Modifier.fillMaxWidth().padding(bottom = 10.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (i == 0) Icons.Default.Bolt else Icons.Default.Tune, null, tint = Accent)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, fontWeight = FontWeight.SemiBold)
                    Text(if (i == 0) "Рекомендуемый шаблон" else "Пользовательский шаблон", color = Muted, fontSize = 11.sp)
                }
                if (i == 0) Icon(Icons.Default.CheckCircle, null, tint = Accent)
            }
        }
    }
    Text("Профили пока хранятся только в интерфейсе. Сохранение и применение добавим вместе с сетевым модулем.", color = Muted, fontSize = 12.sp)
}

@Composable
private fun ServersScreen(servers: List<ServerProfile>, onAdd: () -> Unit, onDelete: (ServerProfile) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("СЕРВЕРЫ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text("Список сетевых точек", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        FilledTonalButton(onClick = onAdd, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Accent.copy(alpha = .16f), contentColor = Accent)) {
            Icon(Icons.Default.Add, null); Spacer(Modifier.width(5.dp)); Text("Добавить")
        }
    }
    Spacer(Modifier.height(12.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(servers) { server ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).background(Accent.copy(alpha = .13f), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.Dns, null, tint = Accent) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(server.name, fontWeight = FontWeight.SemiBold)
                        Text((if (server.host.startsWith("https://")) server.host else "${server.host}:${server.port}") + " · ${server.type}", color = Muted, fontSize = 11.sp)
                    }
                    IconButton(onClick = { onDelete(server) }) { Icon(Icons.Default.DeleteOutline, null, tint = Muted) }
                }
            }
        }
    }
}

@Composable
private fun AddServerDialog(onDismiss: () -> Unit, onAdd: (ServerProfile) -> Unit) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("53") }
    var type by remember { mutableStateOf("DNS") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Новый сервер") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
            OutlinedTextField(host, { host = it }, label = { Text("Адрес / Host") }, singleLine = true)
            OutlinedTextField(port, { port = it }, label = { Text("Порт") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DNS", "DoH", "SOCKS5").forEach { option ->
                    FilterChip(selected = type == option, onClick = { type = option }, label = { Text(option) })
                }
            }
        }
    }, confirmButton = {
        TextButton(onClick = {
            val validPort = port.toIntOrNull()?.let { it in 1..65535 } == true
            if (name.isNotBlank() && host.isNotBlank() && validPort) onAdd(ServerProfile(name.trim(), host.trim(), port, type))
        }) { Text("Добавить", color = Accent) }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }, containerColor = Panel)
}

@Composable
private fun SettingsScreen() {
    Text("НАСТРОЙКИ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(12.dp))
    var notifications by remember { mutableStateOf(true) }
    var autoStart by remember { mutableStateOf(false) }
    var darkTheme by remember { mutableStateOf(true) }
    SettingToggle("Уведомления", "Статус работы приложения", notifications) { notifications = it }
    SettingToggle("Автозапуск", "Запускать профиль вручную после старта", autoStart) { autoStart = it }
    SettingToggle("Тёмная тема", "Интерфейс AMOLED", darkTheme) { darkTheme = it }
    Spacer(Modifier.height(14.dp))
    Text("DropDPI 0.1.0 · Android 8.0+", color = Muted, fontSize = 12.sp)
    Text("Сетевой модуль не подключён. Кнопка запуска пока демонстрационная.", color = Muted, fontSize = 11.sp)
}

@Composable
private fun SettingToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 11.sp) }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Accent))
    }
}
