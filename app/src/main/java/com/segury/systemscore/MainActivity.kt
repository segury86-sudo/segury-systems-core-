package com.segury.systemscore

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val background = Color(0xFF050B16)
private val panel = Color(0xFF0C1728)
private val cyan = Color(0xFF36D9FF)
private val muted = Color(0xFF91A8BC)
private data class Module(val number: String, val name: String, val detail: String, val state: String)
private val modules = listOf(
    Module("01", "proyecto histórico: robot antiguo", "origen, diseño, fallas y lecciones aprendidas.", "archivo histórico"),
    Module("02", "sistema de alerta inalámbrico", "simulación visual de transmisor y receptor.", "simulación"),
    Module("03", "3d totem by segury", "espacio preparado para integrar el modelo 3d.", "pendiente de recurso"),
    Module("04", "proyectos esp32", "documentación, diagramas y registro de pruebas.", "conceptual"),
    Module("05", "segury-ia", "interfaz local inicial; todavía no integra un modelo de ia.", "prototipo"),
    Module("06", "bitácora completa", "ideas y notas guardadas localmente en este dispositivo.", "local"),
    Module("07", "sistema de seguridad inteligente", "centro de información; no realiza análisis antivirus todavía.", "conceptual"),
    Module("08", "robot interactivo con visión", "diseño futuro; cámara y visión aún no integradas.", "conceptual")
)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status -> if (status == TextToSpeech.SUCCESS) tts?.language = Locale("es", "MX") }
        setContent { SeguryApp(onSpeak = { message -> tts?.speak(message.lowercase(Locale.ROOT), TextToSpeech.QUEUE_FLUSH, null, "segury-voice") }) }
    }
    override fun onDestroy() { tts?.stop(); tts?.shutdown(); tts = null; super.onDestroy() }
}

@Composable
private fun SeguryApp(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("segury-local", 0) }
    var selected by remember { mutableStateOf<Module?>(null) }
    var showKernel by remember { mutableStateOf(false) }
    var idea by remember { mutableStateOf("") }
    var ideas by remember { mutableStateOf(prefs.getStringSet("ideas", emptySet())?.toList()?.sorted() ?: emptyList()) }
    var signal by remember { mutableStateOf(false) }
    MaterialTheme(colorScheme = darkColorScheme(primary = cyan, background = background, surface = panel)) {
        Surface(Modifier.fillMaxSize(), color = background) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("segury", color = cyan, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text("systems_core", color = Color.White, fontSize = 18.sp)
                    }
                    Text("núcleo central · versión 0.1.0", color = muted, fontSize = 12.sp)
                    Spacer(Modifier.height(18.dp))
                    if (selected == null) {
                        Text("sistema de control", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        Text("el kernel coordina los módulos disponibles.", color = muted, fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 76.dp)) {
                            items(modules) { module -> ModuleCard(module) { selected = module; onSpeak("cargando módulo... completado.") } }
                        }
                    } else {
                        val module = selected!!
                        Text("módulo ${module.number}", color = cyan, fontSize = 13.sp)
                        Text(module.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(module.detail, color = muted)
                        Spacer(Modifier.height(14.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("estado: ${module.state}", color = cyan, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                when (module.number) {
                                    "02" -> {
                                        Text("enlace inalámbrico de demostración", color = Color.White)
                                        Text("transmisor xl1461rk → receptor xl1345tg", color = muted, fontSize = 12.sp)
                                        Spacer(Modifier.height(12.dp))
                                        Button(onClick = { signal = !signal; onSpeak(if (signal) "comunicación estable. señal recibida correctamente." else "señal desactivada.") }) { Text(if (signal) "desactivar señal" else "activar señal") }
                                        Text(if (signal) "● señal recibida · led virtual encendido" else "○ esperando señal · led virtual apagado", color = if (signal) cyan else muted)
                                        Text("esta demostración es una simulación; no controla hardware físico.", color = muted, fontSize = 11.sp)
                                    }
                                    "06" -> {
                                        Text("bitácora local", color = Color.White)
                                        OutlinedTextField(value = idea, onValueChange = { idea = it }, label = { Text("nueva idea") }, modifier = Modifier.fillMaxWidth())
                                        Button(onClick = { if (idea.isNotBlank()) { ideas = (ideas + idea.trim()).distinct(); prefs.edit().putStringSet("ideas", ideas.toSet()).apply(); idea = ""; onSpeak("idea registrada correctamente en la bitácora.") } }) { Text("guardar idea") }
                                        ideas.forEach { saved -> Text("• $saved", color = muted, modifier = Modifier.padding(top = 6.dp)) }
                                    }
                                    else -> Text("este módulo está preparado como base de desarrollo. sus funciones avanzadas todavía no están implementadas.", color = muted)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        OutlinedButton(onClick = { selected = null; onSpeak("saliendo del módulo... regresando al núcleo principal.") }) { Text("volver al núcleo") }
                    }
                }
                FloatingActionButton(onClick = { showKernel = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp), containerColor = cyan, contentColor = background) { Text("s", fontWeight = FontWeight.Black, fontSize = 22.sp) }
                if (showKernel) {
                    var question by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { showKernel = false },
                        containerColor = panel,
                        title = { Text("segury kernel", color = cyan) },
                        text = { Column {
                            Text("soy segury-ia, creada por ti. estoy lista para ayudarte.", color = Color.White)
                            OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("escribe un comando") })
                        } },
                        confirmButton = { TextButton(onClick = {
                            val answer = when {
                                question.contains("estado", ignoreCase = true) -> "revisando estado... los módulos están disponibles según su fase actual."
                                question.contains("idea", ignoreCase = true) -> "puedes registrar ideas en la bitácora del módulo 06."
                                else -> "comando recibido. esta versión del kernel ofrece respuestas básicas; la ia local avanzada aún no está integrada."
                            }
                            onSpeak(answer)
                            showKernel = false
                        }) { Text("enviar") } },
                        dismissButton = { TextButton(onClick = { showKernel = false }) { Text("cerrar") } }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleCard(module: Module, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = panel)) {
        Column(Modifier.padding(16.dp)) {
            Text("módulo ${module.number}", color = cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(module.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(module.detail, color = muted, fontSize = 12.sp)
            Text(module.state, color = cyan, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
