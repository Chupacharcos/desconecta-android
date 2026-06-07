package com.adrianmoreno.desconecta.usage

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import com.adrianmoreno.desconecta.net.UsageRow
import java.util.Calendar

/**
 * Lee el uso real del dispositivo vía UsageStatsManager y lo convierte al formato
 * que consume el cerebro de IA (minutos por app del modelo y por día).
 */
object UsageCollector {

    /** ¿El usuario ha concedido el acceso especial "Uso de datos / Acceso al uso"? */
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun usageAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * Historial de los últimos [days] días. Índice de día: 0 = el más antiguo,
     * days-1 = hoy (orden creciente en el tiempo, como espera el modelo).
     */
    fun collectHistory(context: Context, days: Int = 21): List<UsageRow> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val pm = context.packageManager
        val rows = ArrayList<UsageRow>()

        for (i in 0 until days) {
            val dayIndex = days - 1 - i        // i=0 → hoy (dayIndex=days-1)
            val (start, end) = dayWindow(daysAgo = i)
            val agg = usm.queryAndAggregateUsageStats(start, end)  // pkg → UsageStats
            val perApp = HashMap<String, Double>()
            for ((pkg, stats) in agg) {
                val app = AppCatalog.classify(pm, pkg) ?: continue
                val minutes = stats.totalTimeInForeground / 60000.0
                if (minutes <= 0) continue
                perApp[app] = (perApp[app] ?: 0.0) + minutes
            }
            for ((app, minutes) in perApp) {
                rows.add(UsageRow(day = dayIndex, app = app, minutes = round1(minutes)))
            }
        }
        return rows
    }

    /** Uso de HOY por app del modelo (para el monitor de límites). */
    fun todayUsage(context: Context): Map<String, Double> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val pm = context.packageManager
        val (start, end) = dayWindow(daysAgo = 0)
        val agg = usm.queryAndAggregateUsageStats(start, end)
        val perApp = HashMap<String, Double>()
        for ((pkg, stats) in agg) {
            val app = AppCatalog.classify(pm, pkg) ?: continue
            val minutes = stats.totalTimeInForeground / 60000.0
            if (minutes > 0) perApp[app] = (perApp[app] ?: 0.0) + minutes
        }
        return perApp
    }

    /** Día de la semana de "mañana" en formato del modelo (0=lunes … 6=domingo). */
    fun tomorrowDow(): Int {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, 1)
        // Calendar: SUNDAY=1..SATURDAY=7 → modelo lunes=0..domingo=6
        return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    private fun dayWindow(daysAgo: Int): Pair<Long, Long> {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -daysAgo)
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        val start = c.timeInMillis
        val end = start + 24L * 60 * 60 * 1000
        return start to end
    }

    private fun round1(v: Double): Double = Math.round(v * 10.0) / 10.0
}
