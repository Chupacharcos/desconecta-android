package com.adrianmoreno.desconecta.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.adrianmoreno.desconecta.MainActivity
import com.adrianmoreno.desconecta.block.BlockState
import com.adrianmoreno.desconecta.usage.LimitStore
import com.adrianmoreno.desconecta.usage.UsageCollector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano: cada minuto compara el uso de hoy con los límites,
 * avisa al acercarse (≥80%) y marca las apps superadas para que el bloqueador
 * actúe. La intervención llega ANTES del bloqueo (predictivo > reactivo).
 */
class UsageMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val warned = HashSet<String>()  // apps ya avisadas hoy
    private var warnedDay = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID_FG, buildForegroundNotification())
        scope.launch { loop() }
        return START_STICKY
    }

    private suspend fun loop() {
        while (scope.isActive) {
            try {
                tick()
            } catch (_: Exception) {
            }
            delay(60_000)
        }
    }

    private fun tick() {
        if (!UsageCollector.hasUsageAccess(this)) return
        val usage = UsageCollector.todayUsage(this)
        val limits = LimitStore.get(this)
        val today = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
        if (today != warnedDay) { warned.clear(); warnedDay = today }

        val over = HashSet<String>()
        for ((app, limit) in limits) {
            val used = usage[app] ?: 0.0
            when {
                used >= limit -> over.add(app)
                used >= limit * LimitStore.WARN_FRACTION && app !in warned -> {
                    warned.add(app)
                    notifyApproaching(app, used, limit)
                }
            }
        }
        BlockState.setOverLimit(over)
    }

    private fun notifyApproaching(app: String, used: Double, limit: Double) {
        val nm = getSystemService(NotificationManager::class.java)
        val n = NotificationCompat.Builder(this, CH_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Te acercas a tu límite de $app")
            .setContentText("Llevas ${used.toInt()} min de ${limit.toInt()}. Buen momento para una pausa.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        nm.notify(app.hashCode(), n)
    }

    private fun buildForegroundNotification(): Notification {
        ensureChannels(this)
        val pi = android.app.PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CH_FG)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Desconecta está cuidando tu tiempo")
            .setContentText("Monitorizando tu uso frente a tus límites.")
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CH_FG = "desconecta_fg"
        private const val CH_ALERTS = "desconecta_alerts"
        private const val NOTIF_ID_FG = 1001

        fun ensureChannels(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CH_FG, "Monitorización", NotificationManager.IMPORTANCE_LOW)
            )
            nm.createNotificationChannel(
                NotificationChannel(CH_ALERTS, "Avisos de límite", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }

        fun start(context: Context) {
            val i = Intent(context, UsageMonitorService::class.java)
            context.startForegroundService(i)
        }
    }
}
