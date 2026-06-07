# Desconecta — App Android

Cliente Android nativo del proyecto **Desconecta** (bienestar digital con IA). Es
uno de los dos clientes del mismo cerebro de IA: la [demo web](https://adrianmoreno-dev.com/demo/desconecta)
y esta app consumen la **misma API**.

> Mientras la web demuestra la inteligencia con datos sintéticos, esta app hace lo
> que la web no puede: **monitorizar y bloquear el uso real** del dispositivo.

## Qué hace

- **Lee el uso real** de apps con `UsageStatsManager` (permiso "Acceso al uso").
- **Llama al cerebro de IA** (`POST https://adrianmoreno-dev.com/api/desconecta/analyze`)
  enviando tu historial de uso y recibe: previsión del día, riesgo de atracón +
  triggers (SHAP), límite adaptativo y a qué hora cruzarás cada límite.
- **Monitor en primer plano** que te avisa al acercarte al límite (≥80%).
- **Bloqueo** (servicio de accesibilidad): cuando superas el límite diario de una
  app, al abrirla aparece una pantalla de bloqueo. No lee contenido de pantalla,
  solo el nombre de paquete de la app en primer plano.

## Arquitectura

```
UsageStatsManager ──► UsageCollector ──► API /api/desconecta/analyze (cerebro IA)
                                              │ forecast · riesgo+triggers · límite adaptativo
                                              ▼
   UsageMonitorService (FG) ──► avisos al 80% ──► BlockState ──► AppBlockerService ──► BlockActivity
```

| Paquete | Rol |
|---------|-----|
| `net/Api.kt` | Retrofit + DTOs + cliente |
| `usage/UsageCollector.kt` | lectura de uso (UsageStatsManager) + permiso |
| `usage/AppCatalog.kt` | mapeo paquete → app del modelo (Instagram, TikTok, Juegos…) |
| `usage/LimitStore.kt` | límites por app (SharedPreferences) |
| `monitor/UsageMonitorService.kt` | servicio FG: avisos y marcado de apps superadas |
| `block/AppBlockerService.kt` | accesibilidad: detecta app en primer plano |
| `block/BlockActivity.kt` | pantalla de bloqueo |
| `MainActivity.kt` | dashboard Compose: permisos + análisis del uso real |

## Stack

Kotlin · Jetpack Compose (Material 3) · Retrofit/OkHttp · Coroutines · minSdk 26 · targetSdk 34.

## ⚠️ Estado

**Código completo, pero NO compilado ni probado en dispositivo desde el servidor
de desarrollo** (un VPS headless sin Android SDK ni emulador). Para construir y
probar:

```bash
# Abrir la carpeta en Android Studio (Hedgehog+); sincronizar Gradle y ejecutar
# en un dispositivo físico (Android 8.0+). O por línea de comandos:
gradle wrapper        # genera el gradle-wrapper.jar (no incluido en el repo)
./gradlew assembleDebug
```

Permisos que el usuario concede manualmente tras instalar:
1. **Acceso al uso** (Ajustes → Acceso al uso) — obligatorio para leer el uso.
2. **Notificaciones** (Android 13+) — para los avisos.
3. **Accesibilidad** (Ajustes → Accesibilidad → Desconecta) — opcional, para el bloqueo.

Privacidad: la app envía minutos de uso agregados por categoría de app al backend;
no envía contenido, mensajes ni identificadores personales.

## Backend

El cerebro de IA (FastAPI + XGBoost + SHAP + coach LLM) vive en
<https://github.com/Chupacharcos/desconecta>.
