package app.dropdpi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
private data class CatalogFile(val title: String, val asset: String, val description: String)

private val catalogFiles = listOf(
    CatalogFile("Основной список", "lists/list-general.txt", "Домены сервисов из upstream-каталога"),
    CatalogFile("YouTube / Google", "lists/list-google.txt", "Домены видеосервисов и Google"),
    CatalogFile("Исключения доменов", "lists/list-exclude.txt", "Домены, отмеченные источником как исключения"),
    CatalogFile("Telegram IP", "lists/ipset-telegram.txt", "IP-подсети Telegram"),
    CatalogFile("Все IP-наборы", "lists/ipset-all.txt", "Большой общий список IP/CIDR из источника"),
    CatalogFile("Исключения IP", "lists/ipset-exclude.txt", "Локальные и специальные диапазоны")
)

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
            var catalogIndex by remember { mutableIntStateOf(0) }
            var catalogQuery by remember { mutableStateOf("") }

            fun save(list: List<DnsProfile>) {
                val a = JSONArray()
                list.forEach { a.put(JSONObject().put("name", it.name).put("endpoint", it.endpoint).put("note", it.note)) }
                prefs.edit().putString("profiles", a.toString()).apply()
                profiles = list
            }

            val catalogLines = remember(catalogIndex) {
                runCatching {
                    assets.open(catalogFiles[catalogIndex].asset).bufferedReader().useLines { lines ->
                        lines.filter { it.isNotBlank() }.toList()
                    }
                }.getOrDefault(emptyList())
            }
            val visibleLines = remember(catalogLines, catalogQuery) {
                if (catalogQuery.isBlank()) catalogLines
                else catalogLines.filter { it.contains(catalogQuery.trim(), ignoreCase = true) }
            }

            MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel)) {
                Scaffold(containerColor = Bg, bottomBar = {
                    NavigationBar(containerColor = Panel) {
                        listOf("Главная", "DNS", "Списки", "Настройки").forEachIndexed { i, label ->
                            NavigationBarItem(selected = tab == i, onClick = { tab = i },
                                icon = { Text(listOf("●", "◈", "≡", "⚙")[i]) }, label = { Text(label) })
                        }
                    }
                }, floatingActionButton = {
                    if (tab == 1) FloatingActionButton(onClick = { addDialog = true }, containerColor = Accent) {
                        Icon(Icons.Default.Add, contentDescription = "Добавить")
                    }
                }) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Text("DROPDPI", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Spacer(Modifier.height(16.dp))
                        when (tab) {
                            0 -> {
                                Text("Сеть под контролем", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(16.dp))
                                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                                    Column(Modifier.padding(20.dp)) {
                                        Text("СОСТОЯНИЕ", color = Color.LightGray, fontSize = 11.sp)
                                        Text("Не подключено", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        Text("Каталоги импортированы. VPN-туннель и обработчик трафика ещё не подключены.", color = Color.LightGray)
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Text("DNS-профили", color = Color.White, fontWeight = FontWeight.Bold)
                                profiles.take(3).forEach { ProfileCard(it, null) }
                                Spacer(Modifier.height(14.dp))
                                Text("Импортировано списков: ${catalogFiles.size}", color = Color.LightGray)
                            }
                            1 -> {
                                Text("DNS-профили", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Text("DNS-резолверы, не VPN-серверы", color = Color.LightGray)
                                Spacer(Modifier.height(12.dp))
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(profiles) { p -> ProfileCard(p) { save(profiles.filterNot { it == p }) } }
                                }
                            }
                            2 -> {
                                Text("Сетевые списки", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Text("Импортированные каталоги из Zapret-Android", color = Color.LightGray, fontSize = 12.sp)
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    catalogFiles.forEachIndexed { index, item ->
                                        FilterChip(selected = catalogIndex == index, onClick = {
                                            catalogIndex = index
                                            catalogQuery = ""
                                        }, label = { Text(item.title) })
                                    }
                                }
                                Text(catalogFiles[catalogIndex].description, color = Color.LightGray, fontSize = 12.sp)
                                OutlinedTextField(
                                    value = catalogQuery,
                                    onValueChange = { catalogQuery = it },
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    singleLine = true,
                                    label = { Text("Поиск по списку") }
                                )
                                Text("${visibleLines.size} / ${catalogLines.size} записей", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(visibleLines) { line ->
                                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            Text(line, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                            else -> {
                                Text("Настройки", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                listOf(
                                    "Тема: тёмная",
                                    "Автозапуск: выключен",
                                    "Каталоги: встроенные, обновление вручную",
                                    "Версия: 0.2.0",
                                    "VPN-движок: ещё не подключён"
                                ).forEach {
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
    DnsProfile("Quad9 Secure", "https://dns.quad9.net/dns-query", "DNS over HTTPS · фильтрация угроз"),
    DnsProfile("Quad9 Unfiltered", "https://dns10.quad9.net/dns-query", "DNS over HTTPS · без фильтра угроз"),
    DnsProfile("Cloudflare Families", "https://family.cloudflare-dns.com/dns-query", "DNS over HTTPS · семейный фильтр")
)
