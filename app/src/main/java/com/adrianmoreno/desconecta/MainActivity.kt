package com.adrianmoreno.desconecta

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adrianmoreno.desconecta.monitor.UsageMonitorService
import com.adrianmoreno.desconecta.net.AnalyzeRequest
import com.adrianmoreno.desconecta.net.AnalyzeResponse
import com.adrianmoreno.desconecta.net.ApiClient
import com.adrianmoreno.desconecta.usage.LimitStore
import com.adrianmoreno.desconecta.usage.UsageCollector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UsageMonitorService.ensureChannels(this)
        setContent { com.adrianmoreno.desconecta.ui.DesconectaTheme { Dashboard() } }
    }
}

@Composable
private fun Dashboard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasUsage by remember { mutableStateOf(UsageCollector.hasUsageAccess(context)) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<AnalyzeResponse?>(null) }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun analyze() {
        hasUsage = UsageCollector.hasUsageAccess(context)
        if (!hasUsage) { error = "Concede primero el acceso al uso."; return }
        loading = true; error = null
        scope.launch {
            try {
                val resp = withContext(Dispatchers.IO) {
                    val usage = UsageCollector.collectHistory(context, days = 21)
                    if (usage.isEmpty()) throw IllegalStateException(
                        "Sin datos de uso todavía. Usa el móvil un rato y reintenta."
                    )
                    ApiClient.api.analyze(
                        AnalyzeRequest(
                            usage = usage,
                            targetDow = UsageCollector.tomorrowDow(),
                            goalReduction = 0.30,
                            limits = LimitStore.get(context),
                        )
                    )
                }
                result = resp
            } catch (e: Exception) {
                error = e.message ?: "Error al analizar"
            } finally {
                loading = false
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF0A192F)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
        ) {
            Text("Desconecta", color = Color(0xFF64FFDA), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "Predice tu uso, anticipa tus límites y bloquea con criterio.",
                color = Color(0xFF8892B0), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            if (!hasUsage) {
                PermissionCard(
                    title = "Paso 1 · Acceso al uso",
                    body = "Desconecta necesita el permiso de \"Acceso al uso\" para leer cuánto tiempo pasas en cada app.",
                    button = "Conceder acceso al uso",
                ) { context.startActivity(UsageCollector.usageAccessSettingsIntent()) }
            }

            Button(
                onClick = ::analyze,
                enabled = !loading,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64FFDA), contentColor = Color(0xFF0A192F)),
            ) { Text(if (loading) "Analizando…" else "Analizar mi uso real") }

            error?.let { Text("⚠ $it", color = Color(0xFFFF5470), fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp)) }

            result?.let { ResultCards(it) }

            Spacer(Modifier.height(20.dp))
            Divider(color = Color(0xFF1E3A5F))
            Text("Protección activa", color = Color(0xFF64FFDA), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            PermissionCard(
                title = "Avisos y bloqueo",
                body = "Activa el monitor (te avisa al acercarte al límite) y, opcionalmente, el servicio de accesibilidad que bloquea la app al superarlo.",
                button = "Activar monitor",
            ) {
                if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                UsageMonitorService.start(context)
            }
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }) { Text("Configurar bloqueo (accesibilidad)", color = Color(0xFF64FFDA)) }
        }
    }
}

@Composable
private fun ResultCards(r: AnalyzeResponse) {
    val riskColor = when (r.binge.level) {
        "alto" -> Color(0xFFFF5470); "medio" -> Color(0xFFFFC857); else -> Color(0xFF8FBF9F)
    }
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF112240))) {
        Column(Modifier.padding(16.dp)) {
            Text("Previsión para ${r.targetDowName}", color = Color(0xFF64FFDA), fontSize = 12.sp)
            Text("${r.forecast.totalMin.toInt()} min de uso total · ${r.forecast.ocioTotalMin.toInt()} de ocio",
                color = Color(0xFFE6F1FF), fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 8.dp)) {
                Text("Riesgo de atracón: ", color = Color(0xFF8892B0), fontSize = 14.sp)
                Text("${r.binge.level} (${(r.binge.probability * 100).toInt()}%)", color = riskColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            if (r.binge.triggers.isNotEmpty()) {
                Text("Por qué: " + r.binge.triggers.take(3).joinToString(", ") { it.factor },
                    color = Color(0xFF8892B0), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF112240))) {
        Column(Modifier.padding(16.dp)) {
            Text("Límite adaptativo de hoy", color = Color(0xFF64FFDA), fontSize = 12.sp)
            Text("${r.adaptive.recommendedToday.toInt()} min de ocio",
                color = Color(0xFFE6F1FF), fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            Text(r.adaptive.explanation, color = Color(0xFF8892B0), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
    }
    r.apps.filter { it.isOcio && it.limitMin != null }.forEach { a ->
        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B34))) {
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(a.app, color = Color(0xFFFFFFFF), fontWeight = FontWeight.Bold)
                    Text("previsto ${a.forecastMin.toInt()} min · límite ${a.limitMin?.toInt()} min", color = Color(0xFF8892B0), fontSize = 12.sp)
                }
                Text(
                    if (a.crosses) "⚠ ${a.crossTime}" else "✓ ok",
                    color = if (a.crosses) Color(0xFFFF5470) else Color(0xFF8FBF9F),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PermissionCard(title: String, body: String, button: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF112240))) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Color(0xFF64FFDA), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(body, color = Color(0xFF8892B0), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A5F), contentColor = Color(0xFF64FFDA))) {
                Text(button)
            }
        }
    }
}
