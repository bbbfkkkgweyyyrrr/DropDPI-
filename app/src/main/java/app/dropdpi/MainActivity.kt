package app.dropdpi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Accent = Color(0xFFFF3545)
private val Bg = Color(0xFF101014)
private val Panel = Color(0xFF1B1B22)
data class DnsProfile(val name: String, val endpoint: String, val note: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs = getSharedPreferences("dropdpi", MODE_PRIVATE)
            val initial = remember {
                val raw = prefs.getString("profiles", null)
                if (raw == null) defaults() else runCatching {
                    val a = JSONArray(raw)
                    (0 until a.length()).map { i -> a.getJSONObject(i).let {
                        DnsProfile(it.getString("name"), it.getString("endpoint"), it.optString("note"))
                    } }
                }.getOrElse { defaults() }
            }
            var profiles by remember { mutableStateOf(initial) }
            var tab by remember { mutableIntStateOf(0) }
            var addDialog by remember { mutableStateOf(false) }
            var newName by remember { mutableStateOf("") }
            var newUrl by remember { mutableStateOf("") }
            fun save(list: List<DnsProfile>) {
                val a = JSONArray()
                list.forEach { a.put(JSONObject().put("name", it.name).put("endpoint", it.endpoint).put("note", it.note)) }
                prefs.edit().putString("profiles", a.toString()).apply()
                profiles = list
            }
            MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel)) {
                Scaffold(containerColor = Bg, bottomBar = {
                    NavigationBar(containerColor = Panel) {
                        listOf("Главная", "DNS", "Настройки").forEachIndexed { i, label ->
                            NavigationBarItem(selected = tab == i, onClick = { tab = i },
                                icon = { Text(listOf("●", "◈", "⚙")[i]) }, label = { Text(label) })
                        }
                    }
                }, floatingActionButton = {
                    if (tab == 1) FloatingActionButton(onClick = { addDialog = true }, containerColor = Accent) {
                        Icon(Icons.Default.Add, contentDescription = "Добавить")
                    }
                }) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
                        Text("DROPDPI", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Spacer(Modifier.height(18.dp))
                        when (tab) {
                            0 -> {
                                Text("Сеть под контролем", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(18.dp))
                                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                                    Column(Modifier.padding(20.dp)) {
                                        Text("СОСТОЯНИЕ", color = Color.LightGray, fontSize = 11.sp)
                                        Text("Не подключено", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        Text("VPN-туннель и сетевой движок пока не реализованы. Сейчас доступны локальные DNS-профили.", color = Color.LightGray)
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Text("Быстрый доступ", color = Color.White, fontWeight = FontWeight.Bold)
                                profiles.take(3).forEach { ProfileCard(it, null) }
                            }
                            1 -> {
                                Text("DNS-профили", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Text("DNS-резолверы, не VPN-серверы", color = Color.LightGray)
                                Spacer(Modifier.height(12.dp))
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(profiles) { p -> ProfileCard(p) { save(profiles.filterNot { it == p }) } }
                                }
                            }
                            else -> {
                                Text("Настройки", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                listOf("Тема: тёмная", "Автозапуск: выключен", "Диагностика: появится с сетевым модулем", "Версия: 0.1.0").forEach {
                                    Card(Modifier.fillMaxWidth().padding(top = 10.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                                        Text(it, Modifier.padding(16.dp), color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (addDialog) AlertDialog(onDismissRequest = { addDialog = false }, title = { Text("Новый DNS-профиль") }, text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newName, { newName = it }, label = { Text("Название") }, singleLine = true)
                    OutlinedTextField(newUrl, { newUrl = it }, label = { Text("HTTPS endpoint") }, singleLine = true)
                }
            }, confirmButton = { TextButton(onClick = {
                if (newName.isNotBlank() && newUrl.startsWith("https://")) {
                    save(profiles + DnsProfile(newName.trim(), newUrl.trim(), "Пользовательский профиль"))
                    newName = ""; newUrl = ""; addDialog = false
                }
            }) { Text("Сохранить") } }, dismissButton = { TextButton(onClick = { addDialog = false }) { Text("Отмена") } })
        }
    }
}

@Composable
private fun ProfileCard(profile: DnsProfile, onDelete: (() -> Unit)?) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(profile.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(profile.endpoint, color = Color.LightGray, fontSize = 12.sp)
                Text(profile.note, color = Color.Gray, fontSize = 11.sp)
            }
            if (onDelete != null) IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = Accent)
            }
        }
    }
}

private fun defaults() = listOf(
    DnsProfile("Cloudflare", "https://cloudflare-dns.com/dns-query", "DNS over HTTPS"),
    DnsProfile("Google Public DNS", "https://dns.google/dns-query", "DNS over HTTPS"),
    DnsProfile("Quad9", "https://dns.quad9.net/dns-query", "DNS over HTTPS")
)
