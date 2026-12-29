package app.dropdpi

import android.content.Context
import java.io.File

/**
 * Stores the imported list of share links privately and remembers which server is selected.
 */
object ServerStore {
    private const val PREFS = "dropdpi"
    private const val KEY_SELECTED = "selected_server"

    private fun file(context: Context): File {
        val dir = File(context.filesDir, "dropdpi")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "servers.txt")
    }

    fun saveText(context: Context, text: String) {
        file(context).writeText(text)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_SELECTED, 0).apply()
    }

    fun load(context: Context): List<ProxyServer> {
        val f = file(context)
        return if (f.exists()) ServerParser.parseList(f.readText()) else emptyList()
    }

    fun selectedIndex(context: Context): Int {
        val list = load(context)
        val i = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SELECTED, 0)
        return if (i in list.indices) i else 0
    }

    fun select(context: Context, index: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_SELECTED, index).apply()
    }

    fun selected(context: Context): ProxyServer? = load(context).getOrNull(selectedIndex(context))

    fun clear(context: Context) {
        file(context).delete()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_SELECTED).apply()
    }
}
