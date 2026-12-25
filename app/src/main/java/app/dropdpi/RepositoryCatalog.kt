package app.dropdpi

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

data class CatalogEntry(
    val name: String,
    val description: String,
    val author: String,
    val type: String,
    val url: String,
    val hash: String
)

object RepositoryCatalog {
    private const val BASE = "https://raw.githubusercontent.com/CherretGit/zaprett-repo/refs/heads/main/"

    suspend fun load(kind: String): List<CatalogEntry> = withContext(Dispatchers.IO) {
        val file = when (kind) {
            "strategies" -> "strategies.json"
            "hosts" -> "hosts.json"
            "ipsets" -> "ipsets.json"
            else -> error("Unsupported catalog")
        }
        val connection = (URL(BASE + file).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "DropDPI-Android")
        }
        try {
            if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val array = JSONArray(body)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val itemUrl = item.optString("url")
                    val parsed = runCatching { URL(itemUrl) }.getOrNull()
                    if (parsed?.protocol != "https" || parsed.host != "raw.githubusercontent.com") continue
                    if (!parsed.path.startsWith("/CherretGit/zaprett-repo/")) continue
                    add(
                        CatalogEntry(
                            name = item.optString("name", "Без названия"),
                            description = item.optString("description"),
                            author = item.optString("author"),
                            type = item.optString("type"),
                            url = itemUrl,
                            hash = item.optString("hash")
                        )
                    )
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
