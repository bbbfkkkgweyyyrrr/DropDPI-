package app.dropdpi

import android.os.Bundle
import android.os.Build
import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Red = Color(0xFFFF3B50)
private val BgDark = Color(0xFF090A0E)
private val BgLight = Color(0xFFF2F3F7)
private val PanelDark = Color(0xFF171920)
private val PanelLight = Color.White

data class DnsProfile(val name: String, val endpoint: String, val note: String)
private data class CatalogFile(val title: String, val asset: String, val description: String)

private val catalogFiles = listOf(
    CatalogFile("Основной список", "lists/list-general.txt", "Домены сервисов"),
    CatalogFile("YouTube / Google", "lists/list-google.txt", "Домены видеосервисов и Google"),
    CatalogFile("Исключения доменов", "lists/list-exclude.txt", "Домены-исключения"),
    CatalogFile("Telegram IP", "lists/ipset-telegram.txt", "IP-подсети Telegram"),
    CatalogFile("Все IP-наборы", "lists/ipset-all.txt", "Общий список IP/CIDR"),
    CatalogFile("Исключения IP", "lists/ipset-exclude.txt", "Специальные диапазоны")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs = getSharedPreferences("dropdpi", MODE_PRIVATE)
            val context = LocalContext.current
            var importedConfigName by remember { mutableStateOf(prefs.getString("config_name", null)) }
            val configPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) {
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                            ?: "VPN-конфигурация"
                        importedConfigName = displayName
                        prefs.edit().putString("config_uri", uri.toString()).putString("config_name", displayName).apply()
                    }
                }
            }
            val initial = remember {
                val raw = prefs.getString("profiles", null)
                if (raw == null) defaults() else runCatching {
                    val a = JSONArray(raw)
                    (0 until a.length()).map { i ->
                        a.getJSONObject(i).let { DnsProfile(it.getString("name"), it.getString("endpoint"), it.optString("note")) }
                    }
                }.getOrElse { defaults() }
            }
            var profiles by remember { mutableStateOf(initial) }
            var selectedDns by remember { mutableIntStateOf(prefs.getInt("selected_dns", 0).coerceIn(0, (initial.size - 1).coerceAtLeast(0))) }
            var tab by remember { mutableIntStateOf(0) }
            var dark by remember { mutableStateOf(prefs.getBoolean("dark_mode", true)) }
            var dynamicColor by remember { mutableStateOf(prefs.getBoolean("dynamic_color", true)) }
            var accentIndex by remember { mutableIntStateOf(prefs.getInt("accent", 0).coerceIn(0, 3)) }
            var addDialog by remember { mutableStateOf(false) }
            var connectDialog by remember { mutableStateOf(false) }
            var newName by remember { mutableStateOf("") }
            var newUrl by remember { mutableStateOf("") }
            var catalogIndex by remember { mutableIntStateOf(0) }
            var query by remember { mutableStateOf("") }

            val accents = listOf(Red, Color(0xFF548BFF), Color(0xFF31BE87), Color(0xFFA879FF))
            val accent = accents[accentIndex]
            val bg = if (dark) BgDark else BgLight
            val panel = if (dark) PanelDark else PanelLight
            val fg = if (dark) Color.White else Color(0xFF171923)
            val muted = if (dark) Color(0xFF9A9EAA) else Color(0xFF686D79)

            fun saveProfiles(list: List<DnsProfile>) {
                val json = JSONArray()
                list.forEach { json.put(JSONObject().put("name", it.name).put("endpoint", it.endpoint).put("note", it.note)) }
                profiles = list
                selectedDns = if (list.isEmpty()) 0 else selectedDns.coerceIn(0, list.lastIndex)
                prefs.edit().putString("profiles", json.toString()).putInt("selected_dns", selectedDns).apply()
            }

            val lines = remember(catalogIndex) {
                runCatching {
                    assets.open(catalogFiles[catalogIndex].asset).bufferedReader().useLines { it.filter(String::isNotBlank).toList() }
                }.getOrDefault(emptyList())
            }
            val shown = remember(lines, query) {
                if (query.isBlank()) lines else lines.filter { it.contains(query.trim(), true) }
            }

            val systemScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dynamicColor) {
                if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
            } else if (dark) darkColorScheme(primary = accent, background = bg, surface = panel)
            else lightColorScheme(primary = accent, background = bg, surface = panel)
            val expressiveScheme = systemScheme.copy(
                primary = accent,
                secondary = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) systemScheme.secondary else accent.copy(alpha = 0.78f),
                tertiary = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) systemScheme.tertiary else Color(0xFF8B80F9)
            )
            MaterialTheme(
                colorScheme = expressiveScheme,
                typography = Typography(
                    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp),
                    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp),
                    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
                    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold)
                ),
                shapes = Shapes(
                    small = RoundedCornerShape(12.dp),
                    medium = RoundedCornerShape(18.dp),
                    large = RoundedCornerShape(26.dp),
                    extraLarge = RoundedCornerShape(32.dp)
                )
            ) {
                Scaffold(
                    containerColor = bg,
                    bottomBar = {
                        NavigationBar(containerColor = panel) {
                            val navIcons = listOf(Icons.Default.Home, Icons.Default.Dns, Icons.Default.ListAlt, Icons.Default.Settings)
                            listOf("Главная", "DNS", "Списки", "Настройки").forEachIndexed { index, name ->
                                NavigationBarItem(
                                    selected = tab == index,
                                    onClick = { tab = index },
                                    icon = { Icon(navIcons[index], contentDescription = name) },
                                    label = { Text(name, fontSize = 11.sp) },
                                    colors = NavigationBarItemDefaults.colors(selectedIconColor = accent, selectedTextColor = accent,
                                        indicatorColor = accent.copy(alpha = 0.14f), unselectedIconColor = muted, unselectedTextColor = muted)
                                )
                            }
                        }
                    },
                    floatingActionButton = {
                        if (tab == 1) FloatingActionButton(onClick = { addDialog = true }, containerColor = accent) {
                            Icon(Icons.Default.Add, contentDescription = "Добавить DNS")
                        }
                    }
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("DROP DPI", color = fg, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp)
                                Text("NETWORK CONTROL", color = muted, fontSize = 10.sp, letterSpacing = 2.4.sp)
                            }
                            Text("BETA 0.4", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(CircleShape).background(accent.copy(alpha = 0.13f)).padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                        when (tab) {
                            0 -> Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Spacer(Modifier.height(8.dp))
                                Text("ТВОЁ ПОДКЛЮЧЕНИЕ", color = muted, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(18.dp))
                                Box(Modifier.size(244.dp).clip(CircleShape).background(
                                    Brush.radialGradient(listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.07f), Color.Transparent))),
                                    contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(188.dp).clip(CircleShape).background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.72f)))),
                                        contentAlignment = Alignment.Center) {
                                        IconButton(onClick = { connectDialog = true }, modifier = Modifier.size(158.dp)
                                            .clip(CircleShape).background(Color.White.copy(alpha = 0.13f))) {
                                            Icon(Icons.Default.PowerSettingsNew, contentDescription = "Подключиться",
                                                tint = Color.White, modifier = Modifier.size(78.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Text("НЕ ПОДКЛЮЧЕНО", color = fg, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                                Text("Нажми кнопку, чтобы узнать статус движка", color = muted, fontSize = 12.sp)
                                Spacer(Modifier.height(22.dp))
                                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = panel)) {
                                    Column(Modifier.padding(17.dp)) {
                                        Text("ТЕКУЩИЙ DNS-ПРОФИЛЬ", color = muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
                                        Spacer(Modifier.height(8.dp))
                                        Text(profiles.getOrNull(selectedDns)?.name ?: "DNS не выбран", color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        Text(profiles.getOrNull(selectedDns)?.endpoint ?: "Добавь профиль во вкладке DNS", color = muted, fontSize = 11.sp)
                                        Spacer(Modifier.height(12.dp))
                                        HorizontalDivider(color = muted.copy(alpha = 0.2f))
                                        Spacer(Modifier.height(10.dp))
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("VPN-движок", color = muted, fontSize = 12.sp)
                                            Text("Не подключён", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Spacer(Modifier.height(12.dp))
                                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = panel)) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text("КОНФИГУРАЦИЯ VPN", color = muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
                                        Spacer(Modifier.height(7.dp))
                                        Text(importedConfigName ?: "Файл не выбран", color = fg, fontWeight = FontWeight.SemiBold)
                                        Text("Импорт сохраняет доступ к файлу на устройстве. Само подключение пока не реализовано.",
                                            color = muted, fontSize = 11.sp)
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = { configPicker.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text(if (importedConfigName == null) "Выбрать .conf" else "Заменить конфигурацию") }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("DNS и списки не являются VPN-серверами.", color = muted, fontSize = 11.sp)
                            }
                            1 -> Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                                Text("DNS-профили", color = fg, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Text("Выбери активный DNS-резолвер", color = muted, fontSize = 12.sp)
                                Spacer(Modifier.height(14.dp))
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    itemsIndexed(profiles) { index, profile ->
                                        Card(onClick = {
                                            selectedDns = index
                                            prefs.edit().putInt("selected_dns", index).apply()
                                        }, modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = panel),
                                            shape = RoundedCornerShape(22.dp),
                                            border = if (selectedDns == index) androidx.compose.foundation.BorderStroke(1.dp, accent) else null) {
                                            Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(profile.name, color = fg, fontWeight = FontWeight.Bold)
                                                    Text(profile.endpoint, color = muted, fontSize = 11.sp)
                                                    Text(profile.note, color = muted, fontSize = 10.sp)
                                                }
                                                if (selectedDns == index) Text("ВЫБРАН", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                IconButton(onClick = {
                                                    val updated = profiles.toMutableList().apply { removeAt(index) }
                                                    if (index < selectedDns) selectedDns--
                                                    saveProfiles(updated)
                                                }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = accent)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            2 -> Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                                Text("Сетевые списки", color = fg, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Text("Импортированные каталоги", color = muted, fontSize = 12.sp)
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    catalogFiles.forEachIndexed { index, item ->
                                        FilterChip(selected = catalogIndex == index, onClick = { catalogIndex = index; query = "" }, label = { Text(item.title) })
                                    }
                                }
                                Text(catalogFiles[catalogIndex].description, color = muted, fontSize = 12.sp)
                                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(top = 8.dp),
                                    singleLine = true, label = { Text("Поиск по списку") })
                                Text(shown.size.toString() + " / " + lines.size + " записей", color = muted, fontSize = 12.sp,
                                    modifier = Modifier.padding(vertical = 8.dp))
                                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(shown) { entry ->
                                        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(10.dp)) {
                                            Text(entry, color = fg, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                            else -> Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                                Text("Настройки", color = fg, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Text("Персонализация приложения", color = muted, fontSize = 12.sp)
                                Spacer(Modifier.height(18.dp))
                                Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(26.dp)) {
                                    Column(Modifier.padding(17.dp)) {
                                        Text("ТЕМА", color = muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(selected = dark, onClick = { dark = true; prefs.edit().putBoolean("dark_mode", true).apply() }, label = { Text("Тёмная") })
                                            FilterChip(selected = !dark, onClick = { dark = false; prefs.edit().putBoolean("dark_mode", false).apply() }, label = { Text("Светлая") })
                                        }
                                        Spacer(Modifier.height(14.dp))
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(Modifier.weight(1f)) {
                                                Text("Динамические цвета", color = fg, fontWeight = FontWeight.SemiBold)
                                                Text("Палитра из обоев Android 12+", color = muted, fontSize = 11.sp)
                                            }
                                            Switch(
                                                checked = dynamicColor,
                                                onCheckedChange = {
                                                    dynamicColor = it
                                                    prefs.edit().putBoolean("dynamic_color", it).apply()
                                                }
                                            )
                                        }
                                        Spacer(Modifier.height(18.dp))
                                        Text("АКЦЕНТНЫЙ ЦВЕТ", color = muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                                        Spacer(Modifier.height(12.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            accents.forEachIndexed { index, color ->
                                                Surface(onClick = { accentIndex = index; prefs.edit().putInt("accent", index).apply() },
                                                    modifier = Modifier.size(38.dp), shape = CircleShape, color = color,
                                                    border = if (accentIndex == index) androidx.compose.foundation.BorderStroke(3.dp, fg) else null) {}
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(20.dp)) {
                                    Column(Modifier.padding(17.dp)) {
                                        Text("СОСТОЯНИЕ ПРОЕКТА", color = muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                                        Spacer(Modifier.height(12.dp))
                                        InfoLine("Версия", "0.4.0", fg, muted)
                                        InfoLine("Сетевые каталоги", catalogFiles.size.toString(), fg, muted)
                                        InfoLine("VPN-движок", "Не подключён", fg, accent)
                                        InfoLine("Реальное подключение", "Недоступно", fg, accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (connectDialog) AlertDialog(
                onDismissRequest = { connectDialog = false },
                title = { Text("Движок ещё не подключён") },
                text = { Text("В DropDPI пока нет VPN-сервиса и сетевого движка. DNS-профиль и списки не заменяют VPN-сервер. Поэтому приложение не может установить соединение. Следующий этап — добавить совместимый движок и проверенный серверный профиль.") },
                confirmButton = { TextButton(onClick = { connectDialog = false }) { Text("Понятно") } }
            )
            if (addDialog) AlertDialog(
                onDismissRequest = { addDialog = false },
                title = { Text("Новый DNS-профиль") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(newName, { newName = it }, label = { Text("Название") }, singleLine = true)
                        OutlinedTextField(newUrl, { newUrl = it }, label = { Text("HTTPS endpoint") }, singleLine = true)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (newName.isNotBlank() && newUrl.startsWith("https://")) {
                            saveProfiles(profiles + DnsProfile(newName.trim(), newUrl.trim(), "Пользовательский DNS"))
                            newName = ""; newUrl = ""; addDialog = false
                        }
                    }) { Text("Сохранить") }
                },
                dismissButton = { TextButton(onClick = { addDialog = false }) { Text("Отмена") } }
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, foreground: Color, valueColor: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = foreground, fontSize = 13.sp)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun defaults() = listOf(
    DnsProfile("Cloudflare", "https://cloudflare-dns.com/dns-query", "DNS over HTTPS"),
    DnsProfile("Google Public DNS", "https://dns.google/dns-query", "DNS over HTTPS"),
    DnsProfile("Quad9 Secure", "https://dns.quad9.net/dns-query", "DNS over HTTPS · фильтрация угроз"),
    DnsProfile("Quad9 Unfiltered", "https://dns10.quad9.net/dns-query", "DNS over HTTPS · без фильтра угроз"),
    DnsProfile("Cloudflare Families", "https://family.cloudflare-dns.com/dns-query", "DNS over HTTPS · семейный фильтр")
)
