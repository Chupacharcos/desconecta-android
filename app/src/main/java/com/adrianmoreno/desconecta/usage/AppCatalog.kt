package com.adrianmoreno.desconecta.usage

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/**
 * Mapea el paquete de una app real a las categorías que entiende el cerebro de IA
 * (Instagram, TikTok, YouTube, WhatsApp, Juegos, Productividad). Los juegos se
 * detectan por ApplicationInfo.category; un puñado de apps conocidas se mapean
 * directamente. El resto se ignora (el modelo cubre estas 6 categorías).
 */
object AppCatalog {

    // Apps que el backend modela explícitamente
    private val DIRECT = mapOf(
        "com.instagram.android" to "Instagram",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok",
        "com.google.android.youtube" to "YouTube",
        "app.revanced.android.youtube" to "YouTube",
        "com.whatsapp" to "WhatsApp",
        "com.whatsapp.w4b" to "WhatsApp",
    )

    private val PRODUCTIVITY = setOf(
        "com.google.android.gm",            // Gmail
        "com.microsoft.office.outlook",
        "com.google.android.apps.docs",
        "com.microsoft.teams",
        "com.slack",
        "com.google.android.calendar",
        "com.todoist",
        "com.notion.id",
    )

    val MODELED_APPS = listOf("Instagram", "TikTok", "YouTube", "WhatsApp", "Juegos", "Productividad")
    val OCIO_APPS = setOf("Instagram", "TikTok", "YouTube", "Juegos")

    /** Devuelve el nombre de app del modelo para un paquete, o null si no aplica. */
    fun classify(pm: PackageManager, pkg: String): String? {
        DIRECT[pkg]?.let { return it }
        if (pkg in PRODUCTIVITY) return "Productividad"
        return try {
            val ai = pm.getApplicationInfo(pkg, 0)
            val isGame = (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0 ||
                ai.category == ApplicationInfo.CATEGORY_GAME
            if (isGame) "Juegos" else null
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }

    fun label(context: Context, modeledApp: String): String = modeledApp
}
