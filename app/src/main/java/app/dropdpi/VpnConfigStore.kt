package app.dropdpi

import android.content.Context
import java.io.File

/**
 * Persists the selected WireGuard configuration as a private file so the VPN
 * service can read it at runtime without depending on document-provider URI
 * permissions (which can be revoked while the service is alive).
 */
object VpnConfigStore {
    private const val DIR = "dropdpi"
    private const val FILE = "config.conf"

    private fun file(context: Context): File {
        val dir = File(context.filesDir, DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, FILE)
    }

    fun saveRaw(context: Context, text: String) {
        file(context).writeText(text)
    }

    fun loadRaw(context: Context): String? {
        val f = file(context)
        return if (f.exists() && f.length() > 0) f.readText() else null
    }

    fun hasConfig(context: Context): Boolean {
        val f = file(context)
        return f.exists() && f.length() > 0
    }

    fun clear(context: Context) {
        file(context).delete()
    }
}
