package com.adrianmoreno.desconecta.usage

import android.content.Context

/** Persistencia simple de los límites diarios (minutos) por app de ocio. */
object LimitStore {
    private const val PREFS = "desconecta_limits"

    private val DEFAULTS = mapOf(
        "Instagram" to 45.0,
        "TikTok" to 45.0,
        "YouTube" to 60.0,
        "Juegos" to 60.0,
    )

    fun get(context: Context): Map<String, Double> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return AppCatalog.OCIO_APPS.associateWith { app ->
            val v = p.getFloat(app, Float.NaN)
            if (v.isNaN()) DEFAULTS[app] ?: 60.0 else v.toDouble()
        }
    }

    fun set(context: Context, app: String, minutes: Double) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putFloat(app, minutes.toFloat()).apply()
    }

    /** Umbral (fracción del límite) a partir del cual se avisa de que se acerca. */
    const val WARN_FRACTION = 0.8
}
