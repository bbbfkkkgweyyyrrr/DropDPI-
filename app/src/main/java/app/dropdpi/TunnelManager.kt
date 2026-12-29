package app.dropdpi

import android.content.Context
import android.net.VpnService
import android.os.Handler
import android.os.Looper
import com.wireguard.android.backend.Backend
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.ByteArrayInputStream

/**
 * Real VPN engine wrapper around the official WireGuard userspace tunnel
 * (com.wireguard.android:tunnel, GoBackend).
 *
 * The state reported to the UI is taken from the backend itself: CONNECTED is
 * only set after GoBackend.setState(UP) has returned successfully, i.e. the
 * native tunnel and the Android TUN interface were actually created.
 * Nothing is faked.
 */
object TunnelManager {

    enum class State { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

    data class Status(val state: State, val message: String)

    private const val TUNNEL_NAME = "dropdpi"

    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableListOf<(Status) -> Unit>()

    @Volatile
    var status: Status = Status(State.DISCONNECTED, "Не подключено")
        private set

    private var backend: GoBackend? = null

    private val tunnel = object : Tunnel {
        override fun getName(): String = TUNNEL_NAME
        override fun onStateChange(newState: Tunnel.State) {
            // Backend-initiated changes (e.g. the VPN was revoked) land here.
            if (newState == Tunnel.State.DOWN && status.state == State.CONNECTED) {
                publish(Status(State.DISCONNECTED, "Туннель остановлен системой"))
            }
        }
    }

    private fun backend(context: Context): GoBackend =
        backend ?: GoBackend(context.applicationContext).also { backend = it }

    fun addListener(listener: (Status) -> Unit) {
        main.post { listeners.add(listener); listener(status) }
    }

    fun removeListener(listener: (Status) -> Unit) {
        main.post { listeners.remove(listener) }
    }

    private fun publish(s: Status) {
        status = s
        main.post { listeners.toList().forEach { it(s) } }
    }

    /** Whether the system VPN consent has been granted for this app. */
    fun needsConsent(context: Context): android.content.Intent? =
        VpnService.prepare(context)

    /** Parses the stored WireGuard config and brings the tunnel up. Blocking; call off the main thread. */
    fun connect(context: Context, rawConfig: String) {
        publish(Status(State.CONNECTING, "Установка защищённого туннеля…"))
        try {
            val config = Config.parse(ByteArrayInputStream(rawConfig.toByteArray(Charsets.UTF_8)))
            backend(context).setState(tunnel, Tunnel.State.UP, config)
            publish(Status(State.CONNECTED, "Туннель поднят. Трафик направлен через VPN."))
        } catch (e: Exception) {
            publish(Status(State.ERROR, "Не удалось подключиться: ${e.message ?: e.javaClass.simpleName}"))
        }
    }

    /** Brings the tunnel down. Blocking; call off the main thread. */
    fun disconnect(context: Context) {
        try {
            backend(context).setState(tunnel, Tunnel.State.DOWN, null)
            publish(Status(State.DISCONNECTED, "Туннель отключён"))
        } catch (e: Exception) {
            publish(Status(State.ERROR, "Ошибка отключения: ${e.message ?: e.javaClass.simpleName}"))
        }
    }

    /** Syncs state with the backend on app start (the tunnel may still be running). */
    fun refresh(context: Context) {
        try {
            val running = backend(context).runningTunnelNames.contains(TUNNEL_NAME)
            publish(
                if (running) Status(State.CONNECTED, "Туннель уже поднят")
                else Status(State.DISCONNECTED, "Не подключено")
            )
        } catch (_: Exception) {
            // Keep last known status if the backend cannot be queried.
        }
    }
}
