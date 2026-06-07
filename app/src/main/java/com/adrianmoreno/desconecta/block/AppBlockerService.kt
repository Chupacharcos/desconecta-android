package com.adrianmoreno.desconecta.block

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.adrianmoreno.desconecta.usage.AppCatalog

/**
 * Detecta qué app pasa a primer plano. Si esa app ha superado su límite diario
 * (según BlockState, que actualiza el monitor), lanza la pantalla de bloqueo.
 *
 * No lee contenido de pantalla (canRetrieveWindowContent=false): solo el nombre
 * de paquete del evento de cambio de ventana.
 */
class AppBlockerService : AccessibilityService() {

    private var lastBlockedAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return  // no bloquear nuestra propia app

        val app = AppCatalog.classify(packageManager, pkg) ?: return
        if (!BlockState.isOverLimit(app)) return

        // Anti-rebote: no relanzar más de una vez cada 2s
        val now = System.currentTimeMillis()
        if (now - lastBlockedAt < 2000) return
        lastBlockedAt = now

        val i = Intent(this, BlockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra(BlockActivity.EXTRA_APP, app)
        }
        startActivity(i)
    }

    override fun onInterrupt() {}
}
