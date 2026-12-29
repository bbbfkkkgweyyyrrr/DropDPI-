package app.dropdpi

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * UI-side facade over [DropDpiVpnService]. The service runs in the same process and
 * publishes the real engine state here: CONNECTED is published only after Xray's
 * StartLoop has returned successfully with a live TUN file descriptor.
 */
object TunnelManager {

    enum class State { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

    data class Status(val state: State, val message: String)

    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableListOf<(Status) -> Unit>()

    @Volatile
    var status: Status = Status(State.DISCONNECTED, "Не подключено")
        private set

    fun publish(state: State, message: String) {
        status = Status(state, message)
        val snapshot = status
        main.post { listeners.toList().forEach { it(snapshot) } }
    }

    fun addListener(listener: (Status) -> Unit) {
        main.post { listeners.add(listener); listener(status) }
    }

    fun removeListener(listener: (Status) -> Unit) {
        main.post { listeners.remove(listener) }
    }

    /** Returns the system consent intent if the user has not authorized VPN yet, else null. */
    fun needsConsent(context: Context): Intent? = VpnService.prepare(context)

    fun connect(context: Context) {
        try {
            ContextCompat.startForegroundService(context, Intent(context, DropDpiVpnService::class.java))
        } catch (t: Throwable) {
            publish(State.ERROR, "Не удалось запустить службу VPN: ${t.javaClass.simpleName}: ${t.message ?: ""}")
        }
    }

    fun disconnect(context: Context) {
        try {
            context.startService(
                Intent(context, DropDpiVpnService::class.java).setAction(DropDpiVpnService.ACTION_STOP)
            )
        } catch (t: Throwable) {
            publish(State.ERROR, "Не удалось остановить службу VPN: ${t.javaClass.simpleName}: ${t.message ?: ""}")
        }
    }
}
