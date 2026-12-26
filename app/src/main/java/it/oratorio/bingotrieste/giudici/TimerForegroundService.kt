package it.oratorio.bingotrieste.giudici

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import java.util.Locale

class TimerForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var endElapsedMs = 0L
    private var running = false
    private var alerted15m = false
    private var alerted5m = false
    private var alertedStop = false

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            val remainingMs = endElapsedMs - SystemClock.elapsedRealtime()
            val remainingSec = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L).toInt()

            updateOngoingNotification(remainingSec)

            if (!alerted15m && remainingSec in 1..900) {
                alerted15m = true
                sendAlertNotification(
                    ALERT_ID_15,
                    "⏰ Mancano 15 minuti!",
                    "Invia il promemoria -15 min nelle 4 chat WhatsApp."
                )
            }
            if (!alerted5m && remainingSec in 1..300) {
                alerted5m = true
                sendAlertNotification(
                    ALERT_ID_5,
                    "⏰ Mancano 5 minuti!",
                    "Ultimo richiamo: fai rientrare tutte le squadre in Piazza Unità."
                )
            }
            if (remainingSec <= 0) {
                if (!alertedStop) {
                    alertedStop = true
                    sendAlertNotification(
                        ALERT_ID_STOP,
                        "🏁 STOP! Tempo scaduto!",
                        "Fischio finale in Piazza Unità d'Italia. Controlla eventuali ritardi."
                    )
                }
                stopTimerAndService()
                return
            }

            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTimerAndService()
            }
            ACTION_START -> {
                val secondsLeft = intent.getIntExtra(EXTRA_SECONDS, 75 * 60).coerceAtLeast(1)
                endElapsedMs = SystemClock.elapsedRealtime() + secondsLeft * 1000L
                alerted15m = secondsLeft <= 900
                alerted5m = secondsLeft <= 300
                alertedStop = false
                running = true

                val notif = buildOngoingNotification(secondsLeft)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(
                        ONGOING_ID,
                        notif,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(ONGOING_ID, notif)
                }

                handler.removeCallbacks(ticker)
                handler.post(ticker)
            }
        }
        return START_NOT_STICKY
    }

    private fun stopTimerAndService() {
        running = false
        handler.removeCallbacks(ticker)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(ticker)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val ongoing = NotificationChannel(
                CHANNEL_ONGOING,
                "Timer in corso",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mostra il conto alla rovescia attivo in barra notifiche"
                setShowBadge(false)
            }

            val alerts = NotificationChannel(
                CHANNEL_ALERTS,
                "Avvisi Timer (-15m, -5m, STOP)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifiche sonore e vibrazione agli avvisi chiave della partita"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 180, 400)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    null
                )
            }

            mgr.createNotificationChannel(ongoing)
            mgr.createNotificationChannel(alerts)
        }
    }

    private fun openAppPendingIntent(): PendingIntent {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatSeconds(totalSec: Int): String {
        val m = totalSec / 60
        val s = totalSec % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    private fun buildOngoingNotification(remainingSec: Int): Notification {
        val label = if (remainingSec <= 300) "Ultimo richiamo!"
        else if (remainingSec <= 900) "Mancano meno di 15 min"
        else "Partita in corso"

        return NotificationCompat.Builder(this, CHANNEL_ONGOING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Bingo Giudici — ${formatSeconds(remainingSec)}")
            .setContentText(label)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openAppPendingIntent())
            .build()
    }

    private fun updateOngoingNotification(remainingSec: Int) {
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.notify(ONGOING_ID, buildOngoingNotification(remainingSec))
    }

    private fun sendAlertNotification(id: Int, title: String, text: String) {
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notif = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 400, 180, 400))
            .setContentIntent(openAppPendingIntent())
            .build()
        mgr.notify(id, notif)
    }

    companion object {
        const val ACTION_START = "it.oratorio.bingotrieste.giudici.ACTION_START_TIMER"
        const val ACTION_STOP = "it.oratorio.bingotrieste.giudici.ACTION_STOP_TIMER"
        const val EXTRA_SECONDS = "extra_seconds"

        private const val CHANNEL_ONGOING = "bingo_timer_ongoing"
        private const val CHANNEL_ALERTS = "bingo_timer_alerts"
        private const val ONGOING_ID = 4100
        private const val ALERT_ID_15 = 4115
        private const val ALERT_ID_5 = 4105
        private const val ALERT_ID_STOP = 4199
    }
}
