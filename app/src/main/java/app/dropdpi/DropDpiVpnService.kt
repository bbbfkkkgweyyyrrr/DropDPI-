package app.dropdpi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray

/**
 * Android VpnService that owns the TUN interface and runs the Xray core
 * (libv2ray / AndroidLibXrayLite) on top of it.
 *
 * The app's own package is excluded from the VPN (addDisallowedApplication), so the
 * core's sockets to the proxy server are not routed back into the tunnel.
 */
class DropDpiVpnService : VpnService() {

    private var tun: ParcelFileDescriptor? = null
    private var core: CoreController? = null

    private val callback = object : CoreCallbackHandler {
        override fun startup(): Long = 0
        override fun shutdown(): Long = 0
        override fun onEmitStatus(p0: Long, p1: String?): Long {
            return 0
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (intent?.action == ACTION_STOP) {
                stopTunnel()
                return START_NOT_STICKY
            }
            val notification = buildNotification("Подключение…")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, notification)
            }

            val server = ServerStore.selected(this)
            if (server == null) {
                fail("Нет выбранного сервера. Импортируй список во вкладке «Конфиг».")
                return START_NOT_STICKY
            }

            TunnelManager.publish(TunnelManager.State.CONNECTING, "Запуск туннеля: ${server.name}")
            Thread {
                try {
                    startTunnel(server)
                } catch (t: Throwable) {
                    fail("Сбой запуска: ${describe(t)}")
                }
            }.start()
        } catch (t: Throwable) {
            fail("Сбой службы: ${describe(t)}")
        }
        return START_NOT_STICKY
    }

    private fun startTunnel(server: ProxyServer) {
        try {
            val pfd = Builder()
                .setSession(server.name)
                .setMtu(1500)
                .addAddress("172.19.0.1", 30)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1")
                .addDnsServer("8.8.8.8")
                .addDisallowedApplication(packageName)
                .establish()
                ?: throw IllegalStateException("система не выдала TUN-интерфейс (нет разрешения VPN?)")
            tun = pfd

            val controller = Libv2ray.newCoreController(callback)
            core = controller
            controller.startLoop(ServerParser.buildXrayConfig(server).toString(), pfd.fd)

            TunnelManager.publish(TunnelManager.State.CONNECTED, "Туннель запущен: ${server.name}")
            updateNotification("Подключено: ${server.name}")
        } catch (t: Throwable) {
            fail(describe(t))
        }
    }

    /** Publishes an error to the UI and tears the tunnel down; never throws. */
    private fun fail(message: String) {
        TunnelManager.publish(TunnelManager.State.ERROR, message)
        try { stopTunnel() } catch (_: Throwable) { }
    }

    private fun describe(t: Throwable): String =
        "${t.javaClass.simpleName}: ${t.message ?: "без текста"}"

    private fun stopTunnel() {
        try { core?.stopLoop() } catch (_: Exception) { }
        core = null
        try { tun?.close() } catch (_: Exception) { }
        tun = null
        if (TunnelManager.status.state != TunnelManager.State.ERROR) {
            TunnelManager.publish(TunnelManager.State.DISCONNECTED, "Туннель отключён")
        }
        try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (_: Throwable) { }
        stopSelf()
    }

    override fun onRevoke() {
        // The user removed VPN permission or started another VPN app.
        TunnelManager.publish(TunnelManager.State.DISCONNECTED, "VPN отключён системой")
        stopTunnel()
    }

    override fun onDestroy() {
        try { core?.stopLoop() } catch (_: Exception) { }
        try { tun?.close() } catch (_: Exception) { }
        core = null
        tun = null
        super.onDestroy()
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(text))
    }

    private fun buildNotification(text: String): Notification {
        val mgr = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.getNotificationChannel(CHANNEL_ID) == null) {
            mgr.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "DropDPI VPN", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, CHANNEL_ID) else Notification.Builder(this)
        return builder
            .setContentTitle("DropDPI")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_dropdpi)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_STOP = "app.dropdpi.action.STOP"
        private const val CHANNEL_ID = "dropdpi_vpn"
        private const val NOTIF_ID = 1
    }
}
