package com.adrianmoreno.desconecta.block

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adrianmoreno.desconecta.ui.DesconectaTheme

/** Pantalla a pantalla completa que aparece cuando se intenta abrir una app
 *  cuyo límite diario ya se ha superado. */
class BlockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = intent.getStringExtra(EXTRA_APP) ?: "esta app"
        setContent { DesconectaTheme { BlockScreen(app, ::goHome) } }
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        })
        finish()
    }

    companion object { const val EXTRA_APP = "app" }
}

@Composable
private fun BlockScreen(app: String, onAccept: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = Color(0xFF0A192F)) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("⏸", fontSize = 56.sp)
            Text(
                "Has alcanzado tu límite de $app por hoy",
                color = Color(0xFFE6F1FF), fontSize = 22.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                "Tu yo de mañana te lo agradecerá. Respira, estira las piernas o bebe un poco de agua.",
                color = Color(0xFF8892B0), fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
            Button(
                onClick = onAccept,
                modifier = Modifier.padding(top = 28.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF64FFDA), contentColor = Color(0xFF0A192F),
                ),
            ) { Text("Cerrar y desconectar") }
        }
    }
}
