package com.cherret.zaprett.byedpi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import hev.htproxy.TProxyService
import java.io.File
import java.util.concurrent.Executors

class DropDpiVpnService : VpnService() {
    @Volatile private var vpnInterface: ParcelFileDescriptor? = null
    private val worker = Executors.newCachedThreadPool()

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "DropDPI VPN", NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel()
                sendStatus(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                startForeground(NOTIFICATION_ID, buildNotification())
                startTunnel()
                return START_STICKY
            }
            else -> return START_NOT_STICKY
        }
    }

    private fun startTunnel() {
        if (vpnInterface != null) return
        try {
            val tun = Builder()
                .setSession("DropDPI • ByeDPI")
                .setMtu(1500)
                .addAddress("10.10.10.10", 32)
                .addDnsServer("1.1.1.1")
                .addRoute("0.0.0.0", 0)
                .addDisallowedApplication(packageName)
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) setMetered(false)
                }
                .establish() ?: error("Android не создал VPN-интерфейс")

            vpnInterface = tun
            val config = File(cacheDir, "dropdpi-tun2socks.yml")
            config.writeText(
                """
                misc:
                  task-stack-size: 81920
                socks5:
                  mtu: 8500
                  address: 127.0.0.1
                  port: 1080
                  udp: udp
                """.trimIndent()
            )

            worker.execute {
                try {
                    Log.i(TAG, "Starting ByeDPI SOCKS5 proxy on 127.0.0.1:1080")
                    NativeBridge().jniStartProxy(
                        arrayOf("ciadpi", "--ip", "127.0.0.1", "--port", "1080", "--disorder", "1", "--auto=torst", "--tlsrec", "1+s")
                    )
                    Log.i(TAG, "ByeDPI proxy thread stopped")
                } catch (e: Exception) {
                    Log.e(TAG, "ByeDPI failed to start", e)
                    stopSelf()
                }
            }

            worker.execute {
                try {
                    Thread.sleep(700)
                    val current = vpnInterface ?: return@execute
                    val ok = TProxyService.TProxyStartService(config.absolutePath, current.fd)
                    if (!ok) {
                        Log.e(TAG, "hev-socks5-tunnel refused the TUN descriptor")
                        sendStatus(false)
                        stopSelf()
                    } else {
                        Log.i(TAG, "VPN tunnel and ByeDPI proxy started")
                        sendStatus(true)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "TUN bridge startup failed", e)
                    sendStatus(false)
                    stopSelf()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "VPN startup failed", e)
            sendStatus(false)
            stopTunnel()
            stopSelf()
        }
    }

    private fun sendStatus(active: Boolean) {
        sendBroadcast(Intent(ACTION_STATUS).setPackage(packageName).putExtra(EXTRA_ACTIVE, active))
    }

    private fun stopTunnel() {
        runCatching { TProxyService.TProxyStopService() }
        runCatching { NativeBridge().jniStopProxy() }
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        Log.i(TAG, "VPN tunnel stopped")
    }

    private fun buildNotification(): Notification {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val openApp = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, DropDpiVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("DropDPI работает")
            .setContentText("Локальный VPN-туннель • ByeDPI")
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentIntent(openApp)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Остановить", stop).build())
            .build()
    }

    override fun onRevoke() {
        stopTunnel()
        stopSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopTunnel()
        worker.shutdownNow()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "app.dropdpi.action.START_VPN"
        const val ACTION_STOP = "app.dropdpi.action.STOP_VPN"
        const val ACTION_STATUS = "app.dropdpi.action.VPN_STATUS"
        const val EXTRA_ACTIVE = "active"
        private const val CHANNEL_ID = "dropdpi_vpn"
        private const val NOTIFICATION_ID = 17
        private const val TAG = "DropDPI-VPN"
    }
}
