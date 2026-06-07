package com.adrianmoreno.desconecta.block

import java.util.concurrent.ConcurrentHashMap

/**
 * Estado compartido entre el monitor (que decide qué apps han superado su límite
 * hoy) y el servicio de accesibilidad (que bloquea cuando esa app pasa a primer
 * plano). En memoria: ambos servicios viven en el mismo proceso.
 */
object BlockState {
    private val overLimit = ConcurrentHashMap.newKeySet<String>()

    fun setOverLimit(apps: Set<String>) {
        overLimit.clear()
        overLimit.addAll(apps)
    }

    fun isOverLimit(modeledApp: String?): Boolean =
        modeledApp != null && overLimit.contains(modeledApp)

    fun snapshot(): Set<String> = HashSet(overLimit)
}
