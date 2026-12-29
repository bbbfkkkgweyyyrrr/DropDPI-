package app.dropdpi

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wireguard.config.Config
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

private val DropRed = Color(0xFFFF4057)
private val DarkBackground = Color(0xFF090A0E)
private val LightBackground = Color(0xFFF3F4F7)
private val DarkPanel = Color(0xFF171A22)
private val Green = Color(0xFF25B88A)

private enum class AppTab(val title: String) {
    HOME("Главная"),
    CONFIG("Конфиг"),
    LOG("Журнал"),
    SETTINGS("Настройки")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DropDpiApp() }
    }
}

@androidx.compose.runtime.Composable
private fun DropDpiApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("dropdpi", Context.MODE_PRIVATE) }
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var darkTheme by remember { mutableStateOf(prefs.getBoolean("dark_mode", true)) }
    var dynamicColor by remember { mutableStateOf(prefs.getBoolean("dynamic_color", true)) }
    var accentIndex by remember { mutableIntStateOf(prefs.getInt("accent", 0).coerceIn(0, 3)) }
    var configName by remember {
        mutableStateOf(prefs.getString("config_name", null))
    }
    var vpnStatus by remember { mutableStateOf(TunnelManager.status) }
    val logs = remember { mutableStateListOf("DropDPI запущен", "VPN-движок готов к работе") }

    val accents = listOf(DropRed, Color(0xFF5A8DFF), Green, Color(0xFFA77BFF))
    val accent = accents[accentIndex]
    val background = if (darkTheme) DarkBackground else LightBackground
    val panel = if (darkTheme) DarkPanel else Color.White
    val foreground = if (darkTheme) Color.White else Color(0xFF171923)
    val muted = if (darkTheme) Color(0xFF9A9EAA) else Color(0xFF686D79)

    // Live status straight from TunnelManager (backed by the WireGuard engine).
    DisposableEffect(Unit) {
        val listener: (TunnelManager.Status) -> Unit = { s ->
            if (s.message != vpnStatus.message) logs.add(0, s.message)
            vpnStatus = s
        }
        TunnelManager.addListener(listener)
        Thread { TunnelManager.refresh(context) }.start()
        onDispose { TunnelManager.removeListener(listener) }
    }

    val chooser = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                val name = queryName(context, uri) ?: "VPN-конфигурация"
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("Не удалось прочитать файл")
                // Validate as a WireGuard configuration before storing it.
                Config.parse(ByteArrayInputStream(text.toByteArray(StandardCharsets.UTF_8)))
                VpnConfigStore.saveRaw(context, text)
                configName = name
                prefs.edit().putString("config_name", name).apply()
                logs.add(0, "Импортирован и проверен: $name")
            }.onFailure {
                logs.add(0, "Ошибка конфигурации: ${it.message}")
            }
        }
    }

    val vpnPrepare = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startTunnel(context)
        } else {
            logs.add(0, "Разрешение на VPN не предоставлено")
        }
    }

    fun connect() {
        if (!VpnConfigStore.hasConfig(context)) {
            logs.add(0, "Сначала импортируй .conf во вкладке «Конфиг»")
            return
        }
        val consent = TunnelManager.needsConsent(context)
        if (consent != null) {
            vpnPrepare.launch(consent)
        } else {
            startTunnel(context)
        }
    }

    fun disconnect() {
        Thread { TunnelManager.disconnect(context) }.start()
    }

    val baseScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dynamicColor ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme(primary = accent, background = background, surface = panel)
        else -> lightColorScheme(primary = accent, background = background, surface = panel)
    }
    val scheme = baseScheme.copy(primary = accent, secondary = accent.copy(alpha = 0.78f))

    MaterialTheme(colorScheme = scheme) {
        Scaffold(
            containerColor = background,
            bottomBar = {
                NavigationBar(containerColor = panel) {
                    AppTab.values().forEach { tab ->
                        val icon = when (tab) {
                            AppTab.HOME -> Icons.Default.Home
                            AppTab.CONFIG -> Icons.Default.Description
                            AppTab.LOG -> Icons.Default.Info
                            AppTab.SETTINGS -> Icons.Default.Settings
                        }
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(icon, contentDescription = tab.title) },
                            label = { Text(tab.title, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 17.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("DROP DPI", color = foreground, fontSize = 27.sp,
                            fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
                        Text("NETWORK CLIENT", color = muted, fontSize = 10.sp, letterSpacing = 2.2.sp)
                    }
                    Text("BETA 0.6", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(CircleShape).background(accent.copy(alpha = 0.13f))
                            .padding(horizontal = 12.dp, vertical = 7.dp))
                }

                when (selectedTab) {
                    AppTab.HOME -> HomePage(
                        panel, foreground, muted, accent, configName, vpnStatus,
                        onConnect = { connect() },
                        onDisconnect = { disconnect() }
                    )
                    AppTab.CONFIG -> ConfigPage(panel, foreground, muted, accent, configName,
                        hasConfig = VpnConfigStore.hasConfig(context),
                        onChoose = { chooser.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) },
                        onRemove = {
                            configName = null
                            VpnConfigStore.clear(context)
                            prefs.edit().remove("config_name").apply()
                            logs.add(0, "Конфигурация удалена")
                        })
                    AppTab.LOG -> LogPage(panel, foreground, muted, logs)
                    AppTab.SETTINGS -> SettingsPage(
                        panel, foreground, muted, darkTheme, dynamicColor, accentIndex, accents,
                        onDarkTheme = {
                            darkTheme = it
                            prefs.edit().putBoolean("dark_mode", it).apply()
                        },
                        onDynamicColor = {
                            dynamicColor = it
                            prefs.edit().putBoolean("dynamic_color", it).apply()
                        },
                        onAccent = {
                            accentIndex = it
                            prefs.edit().putInt("accent", it).apply()
                        }
                    )
                }
            }
        }
    }
}

private fun startTunnel(context: Context) {
    val raw = VpnConfigStore.loadRaw(context) ?: return
    Thread { TunnelManager.connect(context, raw) }.start()
}

private fun queryName(context: Context, uri: Uri): String? {
    return context.contentResolver.query(
        uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
    )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
}

@androidx.compose.runtime.Composable
private fun HomePage(
    panel: Color, foreground: Color, muted: Color, accent: Color,
    configName: String?, vpnStatus: TunnelManager.Status,
    onConnect: () -> Unit, onDisconnect: () -> Unit
) {
    val connected = vpnStatus.state == TunnelManager.State.CONNECTED
    val connecting = vpnStatus.state == TunnelManager.State.CONNECTING
    val error = vpnStatus.state == TunnelManager.State.ERROR
    val ringColor = when {
        connected -> Green
        connecting -> accent
        error -> DropRed
        else -> accent
    }
    val (statusText, statusSub) = when {
        connected -> "ПОДКЛЮЧЕНО" to "Трафик защищён и идёт в обход блокировок"
        connecting -> "ПОДКЛЮЧЕНИЕ…" to "Устанавливаем защищённый туннель"
        error -> "ОШИБКА" to "Проверь конфиг и доступ к серверу (вкладка «Журнал»)"
        else -> "НЕ ПОДКЛЮЧЕНО" to "Нажми «Подключить», чтобы запустить VPN-движок"
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(8.dp))
                Text("СОСТОЯНИЕ СЕРВИСА", color = muted, fontSize = 11.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                Spacer(Modifier.height(15.dp))
                Surface(Modifier.size(190.dp), shape = CircleShape, color = Color.Transparent) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.background(Brush.radialGradient(listOf(
                            ringColor.copy(alpha = 0.28f), ringColor.copy(alpha = 0.04f), Color.Transparent
                        ))), contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.layout.Box(
                            Modifier.size(145.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ringColor, ringColor.copy(alpha = 0.72f)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = null,
                                tint = Color.White, modifier = Modifier.size(68.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(statusText, color = foreground, fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                Text(statusSub, color = muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { if (connected) onDisconnect() else onConnect() },
                    enabled = !connecting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(when {
                        connected -> "Отключить"
                        connecting -> "Подключение…"
                        else -> "Подключить"
                    })
                }
            }
        }
        item { InfoCard(panel, foreground, muted, "АКТИВНЫЙ ПРОФИЛЬ",
            configName ?: "Файл не выбран", "Импортируй конфигурацию во вкладке «Конфиг».") }
        item { InfoCard(panel, foreground, muted, "СЕТЕВОЙ МОДУЛЬ",
            if (connected) "Подключён (WireGuard)" else "Готов",
            "Зашифрованный туннель. Без TLS-отпечатка, поэтому устойчив к DPI-блокировкам.") }
        item {
            Text("DropDPI использует реальный VPN-движок WireGuard. Нужен свой сервер вне зоны блокировок.",
                color = muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 6.dp))
        }
    }
}

@androidx.compose.runtime.Composable
private fun ConfigPage(
    panel: Color, foreground: Color, muted: Color, accent: Color,
    configName: String?, hasConfig: Boolean,
    onChoose: () -> Unit, onRemove: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("VPN-конфигурация", color = foreground, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Импорт локального файла WireGuard .conf", color = muted, fontSize = 12.sp)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = panel)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
                Text(configName ?: "Файл не выбран", color = foreground, fontWeight = FontWeight.Bold)
                Text("Файл выбирается через системный проводник Android. При импорте конфигурация проверяется и сохраняется локально.",
                    color = muted, fontSize = 12.sp)
                Button(onClick = onChoose, modifier = Modifier.fillMaxWidth()) {
                    Text(if (configName == null) "Выбрать конфигурацию" else "Заменить файл")
                }
                if (configName != null) {
                    TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.size(7.dp))
                        Text("Удалить импорт")
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = panel)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Формат .conf", color = foreground, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("PrivateKey, Address и Peer с PublicKey/Endpoint/AllowedIPs = 0.0.0.0/0. " +
                    "Используй нестандартный UDP-порт (например, 443 или случайный высокий) — " +
                    "это помогает обойти блокировки YouTube и Telegram.",
                    color = muted, fontSize = 12.sp)
                if (hasConfig) {
                    Text("Конфигурация загружена и готова к подключению.",
                        color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun LogPage(panel: Color, foreground: Color, muted: Color, logs: List<String>) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Text("Журнал", color = foreground, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("События приложения и VPN-движка", color = muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(logs) { entry ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(containerColor = panel)) {
                    Text(entry, color = foreground, fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp))
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun SettingsPage(
    panel: Color, foreground: Color, muted: Color, darkTheme: Boolean,
    dynamicColor: Boolean, accentIndex: Int, accents: List<Color>,
    onDarkTheme: (Boolean) -> Unit, onDynamicColor: (Boolean) -> Unit, onAccent: (Int) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Настройки", color = foreground, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Внешний вид и информация", color = muted, fontSize = 12.sp)
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = panel)) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ТЕМА", color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = darkTheme, onClick = { onDarkTheme(true) }, label = { Text("Тёмная") })
                        FilterChip(selected = !darkTheme, onClick = { onDarkTheme(false) }, label = { Text("Светлая") })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Динамические цвета", color = foreground, fontWeight = FontWeight.SemiBold)
                            Text("Палитра системы Android", color = muted, fontSize = 11.sp)
                        }
                        Switch(checked = dynamicColor, onCheckedChange = onDynamicColor)
                    }
                    Text("АКЦЕНТНЫЙ ЦВЕТ", color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        accents.forEachIndexed { index, color ->
                            Surface(onClick = { onAccent(index) }, modifier = Modifier.size(36.dp),
                                shape = CircleShape, color = color,
                                border = if (accentIndex == index)
                                    androidx.compose.foundation.BorderStroke(3.dp, foreground) else null) {}
                        }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = panel)) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("О ПРИЛОЖЕНИИ", color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp)
                    Text("DropDPI 0.6.0", color = foreground, fontWeight = FontWeight.Bold)
                    Text("Android • Jetpack Compose • WireGuard", color = muted, fontSize = 12.sp)
                    Text("VPN-туннель реализован через движок WireGuard (GoBackend).", color = muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun InfoCard(
    panel: Color, foreground: Color, muted: Color, title: String, value: String, description: String
) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = panel)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp)
            Text(value, color = foreground, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(description, color = muted, fontSize = 11.sp)
        }
    }
}
