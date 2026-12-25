// PiPal's own push connection: a foreground service keeping one WebSocket
// open to the NAS ntfy server for this install's random topic. A "wake"
// message starts a Flutter engine of its own running wakeMain
// (lib/main.dart), which reads the relay with the read-only key and posts
// the notifications. No Google/FCM and no ntfy Android app is needed.
package dev.pirc.platform

import dev.pirc.app.BuildConfig

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import io.flutter.FlutterInjector
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.dart.DartExecutor
import io.flutter.plugin.common.MethodChannel
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val PREFS = "dev.pirc.push"
private fun ntfyWs(): String = BuildConfig.PIRC_NTFY_BASE_URL.replace(Regex("^http"), "ws")
private const val CHANNEL = "push-service"
private const val NOTIF_ID = 0x9125

class PircPushService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val reconnect = Runnable { connect() }
    private val wakeRunning = AtomicBoolean(false)
    private val wakePending = AtomicBoolean(false)
    @Volatile
    private var stopped = false
    private var ws: WebSocket? = null
    private var retryMs = 5_000L

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.PIRC_NTFY_BASE_URL.isBlank()) {
            stopSelf()
            return
        }
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Push service", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Keeps the connection for session notifications"
                    setShowBadge(false)
                },
            )
        }
        startForeground(NOTIF_ID, notification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (BuildConfig.PIRC_NTFY_BASE_URL.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        stopped = false
        connect()
        return START_STICKY
    }

    override fun onDestroy() {
        stopped = true
        handler.removeCallbacks(reconnect)
        ws?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun notification(): Notification {
        val open = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val tap = open?.let { PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(resources.getIdentifier("ic_notification", "drawable", packageName).takeIf { it != 0 } ?: applicationInfo.icon)
            .setColor(0xFF57D9A1.toInt())
            .setContentTitle("PiPal")
            .setContentText("后台通知服务运行中")
            .setContentIntent(tap)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun connect() {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val topic = prefs.getString("topic", null) ?: return
        ws?.cancel()
        val req = Request.Builder().url("${ntfyWs()}/$topic/ws").build()
        ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                retryMs = 5_000L
                // Catch up on anything missed while offline: one wake reads the
                // relay's current state, however many notifications were missed.
                // Debounced so a flapping connection cannot spin wakeMain.
                val now = System.currentTimeMillis()
                if (now - prefs.getLong("lastOpenWake", 0) > 30_000) {
                    prefs.edit().putLong("lastOpenWake", now).apply()
                    wake()
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.contains("\"message\":\"wake\"")) wake()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                schedule()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                schedule()
            }
        })
    }

    private fun schedule() {
        if (stopped) return
        handler.removeCallbacks(reconnect)
        handler.postDelayed(reconnect, retryMs)
        retryMs = (retryMs * 2).coerceAtMost(60_000L)
    }

    // Runs one wake at a time; wakes arriving meanwhile cause one more run.
    private fun wake() {
        if (!wakeRunning.compareAndSet(false, true)) {
            wakePending.set(true)
            return
        }
        wakePending.set(false)
        wake(applicationContext) {
            wakeRunning.set(false)
            if (wakePending.get() && !stopped) wake()
        }
    }
}

// Starts wakeMain in its own Flutter engine, up to 18 seconds.
private fun wake(context: Context, done: () -> Unit) {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pipal:wake")
    lock.acquire(20_000)
    Thread {
        try {
            val latch = CountDownLatch(1)
            val main = Handler(Looper.getMainLooper())
            var engine: FlutterEngine? = null
            main.post {
                try {
                    val loader = FlutterInjector.instance().flutterLoader()
                    loader.startInitialization(context)
                    loader.ensureInitializationComplete(context, null)
                    val e = FlutterEngine(context)
                    engine = e
                    MethodChannel(e.dartExecutor.binaryMessenger, "dev.pirc.app/wake").setMethodCallHandler { call, result ->
                        result.success(null)
                        if (call.method == "done") latch.countDown()
                    }
                    e.dartExecutor.executeDartEntrypoint(DartExecutor.DartEntrypoint(loader.findAppBundlePath(), "wakeMain"))
                } catch (_: Exception) {
                    post(context, null, "PiPal", "A session needs you")
                    latch.countDown()
                }
            }
            if (!latch.await(18, TimeUnit.SECONDS)) post(context, null, "PiPal", "A session needs you")
            main.post { engine?.destroy() }
        } catch (_: Exception) {
            post(context, null, "PiPal", "A session needs you")
        } finally {
            try {
                lock.release()
            } catch (_: Exception) {}
            try {
                done()
            } catch (_: Exception) {}
        }
    }.start()
}
