package com.segury.systemscore

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import java.time.LocalDate
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

private val background = Color(0xFF050B16)
private val panel = Color(0xFF0C1728)
private val cyan = Color(0xFF36D9FF)
private val muted = Color(0xFF91A8BC)

private data class Module(val number: String, val name: String, val detail: String, val state: String)
private data class WorkTask(
    val id: String, val title: String, val priority: String,
    val status: String, val dueDate: String
)
private val modules = listOf(
    Module("01", "proyecto histórico: robot antiguo", "el origen del diseño, sus fallas y las lecciones que dieron forma a segury.", "archivo histórico"),
    Module("02", "sistema de alerta inalámbrico", "demostración visual del enlace entre transmisor y receptor.", "simulación local"),
    Module("03", "3d totem by segury", "espacio de integración para el tótem de minecraft bedrock.", "requiere modelo 3d"),
    Module("04", "proyectos esp32", "documentación técnica, ideas de automatización y pruebas.", "laboratorio documental"),
    Module("05", "segury-ia", "interfaz de comandos de demostración; no contiene un modelo de ia.", "prototipo"),
    Module("06", "bitácora completa", "historial local de ideas registradas en los módulos.", "almacenamiento local"),
    Module("07", "sistema de seguridad inteligente", "centro de buenas prácticas y futuras herramientas de análisis.", "informativo"),
    Module("08", "robot interactivo con visión", "diseño conceptual de avatar, cámara y visión en el dispositivo.", "requiere desarrollo")
)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale("es", "MX"))
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
                if (ttsReady && savedInstanceState == null) {
                    speak("iniciando protocolo de acceso... autenticando identidad... verificación completada... acceso al kernel segury concedido.")
                }
            }
        }
        setContent { SeguryApp(onSpeak = { speak(it) }) }
    }

    private fun speak(message: String) {
        if (ttsReady) tts?.speak(message.lowercase(Locale.ROOT), TextToSpeech.QUEUE_FLUSH, null, "segury-voice")
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }
}

@Composable
private fun SeguryApp(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("segury-local", 0) }
    var selected by remember { mutableStateOf<Module?>(null) }
    var showKernel by remember { mutableStateOf(false) }
    var question by remember { mutableStateOf("") }
    var signal by remember { mutableStateOf(false) }
    var showTasks by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(primary = cyan, background = background, surface = panel)) {
        Surface(Modifier.fillMaxSize(), color = background) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("segury", color = cyan, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text("systems_core", color = Color.White, fontSize = 18.sp)
                    }
                    Text("núcleo central · versión 0.3.0", color = muted, fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))

                    if (showTasks) {
                        WorkCenter(prefs = prefs, onBack = { showTasks = false }, onSpeak = onSpeak, modifier = Modifier.weight(1f))
                    } else if (selected == null) {
                        Text("sistema de control", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        Text("este fue el primer paso. el origen de todo.", color = muted, fontSize = 13.sp)
                        NucleusCore()
                        Button(
                            onClick = { showTasks = true; onSpeak("abriendo centro de trabajo.") },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("abrir centro de trabajo") }
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(modules) { module ->
                                ModuleCard(module) {
                                    selected = module
                                    onSpeak("cargando módulo... completado.")
                                }
                            }
                        }
                    } else {
                        val module = selected!!
                        Column(Modifier.weight(1f)) {
                            ModuleDetail(
                                module = module,
                                prefs = prefs,
                                signal = signal,
                                onSignalChange = { signal = it; onSpeak(if (it) "comunicación estable. señal recibida correctamente." else "señal desactivada.") },
                                onSpeak = onSpeak
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = {
                            selected = null
                            onSpeak("saliendo del módulo... regresando al núcleo principal.")
                        }) { Text("volver al núcleo") }
                    }
                }

                FloatingActionButton(
                    onClick = { question = ""; showKernel = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
                    containerColor = cyan,
                    contentColor = background
                ) { Text("s", fontWeight = FontWeight.Black, fontSize = 22.sp) }

                if (showKernel) {
                    AlertDialog(
                        onDismissRequest = { showKernel = false },
                        containerColor = panel,
                        title = { Text("segury kernel", color = cyan) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("soy el kernel local de segury. puedo ayudarte con los comandos disponibles.", color = Color.White)
                                OutlinedTextField(
                                    value = question,
                                    onValueChange = { question = it },
                                    label = { Text("escribe un comando") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val normalized = question.lowercase(Locale.ROOT)
                                val answer = when {
                                    "estado" in normalized || "módulos" in normalized ->
                                        "revisando estado... ocho módulos registrados. algunos son informativos o conceptuales y sus funciones físicas aún no están integradas."
                                    "lección" in normalized || "robot antiguo" in normalized ->
                                        "accediendo a la bitácora... la lección aprendida fue que cada error del pasado construye el diseño sólido del futuro."
                                    "alerta" in normalized || "señal" in normalized ->
                                        "el módulo de alerta contiene una simulación visual. todavía no existe conexión con transmisores o receptores físicos."
                                    "idea" in normalized ->
                                        "puedes registrar ideas desde cualquier módulo. quedarán guardadas en la bitácora local."
                                    else ->
                                        "comando recibido. el kernel de esta versión ejecuta respuestas locales básicas; todavía no integra un modelo de inteligencia artificial."
                                }
                                onSpeak(answer)
                                showKernel = false
                            }) { Text("enviar") }
                        },
                        dismissButton = { TextButton(onClick = { showKernel = false }) { Text("cerrar") } }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleDetail(
    module: Module,
    prefs: android.content.SharedPreferences,
    signal: Boolean,
    onSignalChange: (Boolean) -> Unit,
    onSpeak: (String) -> Unit
) {
    var idea by remember(module.number) { mutableStateOf("") }
    var ideas by remember(module.number) {
        mutableStateOf<List<String>>(
            prefs.getStringSet("ideas_${module.number}", emptySet<String>())?.toList()?.sorted() ?: emptyList()
        )
    }
    val allIdeas: List<Pair<String, String>> = modules.flatMap { item ->
        prefs.getStringSet("ideas_${item.number}", emptySet<String>())?.map { item.number to it } ?: emptyList()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("módulo ${module.number}", color = cyan, fontSize = 13.sp)
        Text(module.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(module.detail, color = muted, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))

        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("estado: ${module.state}", color = cyan, fontWeight = FontWeight.Bold)
                when (module.number) {
                    "01" -> {
                        Text("registro del primer robot", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("el primer diseño nació como un proyecto de infancia. su valor está en las ideas que abrió y en los problemas que ayudaron a definir una arquitectura mejor.", color = muted)
                        Text("fallas identificadas", color = cyan, fontWeight = FontWeight.SemiBold)
                        Bullet("inestabilidad al mantenerse en pie.")
                        Bullet("piezas que se desprendían durante el uso.")
                        Bullet("dificultad para interpretar y obedecer órdenes.")
                        Text("lección aprendida", color = cyan, fontWeight = FontWeight.SemiBold)
                        Text("cada error del prototipo debe convertirse en un requisito verificable: estructura firme, uniones seguras y órdenes claras.", color = muted)
                        Text("modelo 3d interactivo: pendiente de incorporar el archivo original.", color = muted, fontSize = 12.sp)
                    }
                    "02" -> {
                        Text("enlace inalámbrico de demostración", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("transmisor xl1461rk  →  receptor xl1345tg", color = muted, fontSize = 12.sp)
                        Button(onClick = { onSignalChange(!signal) }) { Text(if (signal) "desactivar señal" else "activar señal") }
                        Text(if (signal) "● señal recibida · led virtual encendido" else "○ esperando señal · led virtual apagado", color = if (signal) cyan else muted)
                        Text("simulación local: no transmite radiofrecuencia ni controla hardware físico.", color = muted, fontSize = 12.sp)
                    }
                    "03" -> {
                        Text("tótem de minecraft bedrock", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("el visor 3d se añadirá cuando se integre el modelo del tótem. se prepararán controles de rotación, zoom y selección de componentes.", color = muted)
                        Text("recurso necesario: modelo 3d en glb, gltf u otro formato compatible.", color = cyan, fontSize = 12.sp)
                    }
                    "04" -> {
                        Text("laboratorio esp32", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Bullet("automatización e IoT: definición de entradas, salidas y reglas.")
                        Bullet("cámaras: integración futura mediante módulo compatible y red local.")
                        Bullet("telemetría: registrar lecturas, fecha, estado y errores.")
                        Bullet("pruebas: documentar conexiones, alimentación y resultados.")
                        Text("sin placa conectada, este módulo solo documenta el diseño; no controla dispositivos.", color = muted, fontSize = 12.sp)
                    }
                    "05" -> {
                        Text("kernel conversacional local", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("esta versión reconoce algunos comandos escritos mediante reglas locales. no utiliza un modelo de lenguaje ni aprende por sí sola.", color = muted)
                        Text("comandos de demostración", color = cyan, fontWeight = FontWeight.SemiBold)
                        Bullet("revisar estado de módulos")
                        Bullet("recordar la lección del robot antiguo")
                        Bullet("consultar cómo registrar una idea")
                        Text("un modelo de ia offline se integrará después de evaluar memoria, velocidad, licencia y espacio disponible.", color = muted, fontSize = 12.sp)
                    }
                    "06" -> {
                        Text("bitácora completa", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("ideas guardadas en todos los módulos de este dispositivo.", color = muted)
                        if (allIdeas.isEmpty()) Text("todavía no hay ideas registradas.", color = muted)
                        allIdeas.forEach { (number, saved) -> Text("módulo $number · $saved", color = muted, fontSize = 13.sp) }
                    }
                    "07" -> {
                        Text("centro de seguridad", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Bullet("instala aplicaciones desde fuentes confiables.")
                        Bullet("revisa los permisos antes de concederlos.")
                        Bullet("mantén android y las aplicaciones actualizados.")
                        Bullet("no abras archivos o enlaces inesperados.")
                        Text("estado técnico: esta versión no escanea archivos, no pone elementos en cuarentena y no ofrece protección antivirus en tiempo real.", color = muted, fontSize = 12.sp)
                    }
                    "08" -> {
                        Text("robot interactivo con visión", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("diseño previsto: avatar superpuesto a la cámara, seguimiento de movimiento y reacciones a comandos de voz.", color = muted)
                        Text("pendiente: integración cameraX, modelo de visión en el dispositivo, animaciones y controles de privacidad. no se solicita acceso a la cámara en esta versión.", color = muted, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("bitácora de ideas del módulo", color = cyan, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = idea,
                    onValueChange = { idea = it },
                    label = { Text("escribe una idea o mejora") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    val clean = idea.trim()
                    if (clean.isNotEmpty()) {
                        ideas = (ideas + clean).distinct()
                        prefs.edit().putStringSet("ideas_${module.number}", ideas.toSet()).apply()
                        idea = ""
                        onSpeak("idea registrada correctamente en la bitácora.")
                    }
                }, enabled = idea.isNotBlank()) { Text("guardar idea") }
                if (ideas.isEmpty()) Text("sin ideas registradas en este módulo.", color = muted, fontSize = 12.sp)
                ideas.forEach { Text("• $it", color = muted, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
private fun WorkCenter(
    prefs: android.content.SharedPreferences,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("normal") }
    var taskFilter by remember { mutableStateOf("todas") }
    var searchText by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    val tasks = remember(refresh) {
        val result = mutableStateListOf<WorkTask>()
        val raw = prefs.getString("work_tasks", "[]") ?: "[]"
        try {
            val array = JSONArray(raw)
            val seenIds = mutableSetOf<String>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id").trim()
                val taskTitle = item.optString("title").trim()
                val taskPriority = item.optString("priority")
                val status = item.optString("status")
                val due = item.optString("due_date").trim()
                val dueDateOk = due.isBlank() || try {
                    LocalDate.parse(due).toString() == due
                } catch (_: Exception) { false }
                if (id.isNotBlank() && id !in seenIds && taskTitle.isNotBlank() && dueDateOk &&
                    taskPriority in listOf("normal", "alta", "urgente") &&
                    status in listOf("pendiente", "en curso", "completada")) {
                    seenIds.add(id)
                    result.add(WorkTask(id, taskTitle, taskPriority, status, due))
                }
            }
        } catch (_: Exception) { }
        result
    }
    fun persist() {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(JSONObject().put("id", task.id).put("title", task.title)
                .put("priority", task.priority).put("status", task.status)
                .put("due_date", task.dueDate))
        }
        prefs.edit().putString("work_tasks", array.toString()).apply()
        refresh++
    }
    val pending = tasks.count { it.status == "pendiente" }
    val active = tasks.count { it.status == "en curso" }
    val completed = tasks.count { it.status == "completada" }
    val filteredTasks = tasks.filter { task ->
        val matchesStatus = when (taskFilter) {
            "pendientes" -> task.status == "pendiente"
            "en curso" -> task.status == "en curso"
            "completadas" -> task.status == "completada"
            else -> true
        }
        matchesStatus && task.title.contains(searchText.trim(), ignoreCase = true)
    }.sortedWith(compareBy<WorkTask> {
        when (it.priority) { "urgente" -> 0; "alta" -> 1; else -> 2 }
    }.thenBy { if (it.dueDate.isBlank()) "9999-99-99" else it.dueDate })

    Column(modifier.fillMaxWidth()) {
        Text("centro de trabajo", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("tareas locales de este dispositivo", color = muted, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = panel)) {
            Text("pendientes: $pending   ·   en curso: $active   ·   completadas: $completed",
                color = cyan, modifier = Modifier.padding(12.dp), fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = title, onValueChange = { title = it },
            label = { Text("nombre de la tarea") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("prioridad", color = muted, fontSize = 12.sp)
            Spacer(Modifier.width(8.dp))
            listOf("normal", "alta", "urgente").forEach { option ->
                FilterChip(selected = priority == option, onClick = { priority = option },
                    label = { Text(option) }, modifier = Modifier.padding(end = 4.dp))
            }
        }
        OutlinedTextField(value = dueDate, onValueChange = { dueDate = it },
            label = { Text("fecha límite (aaaa-mm-dd, opcional)") },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(onClick = {
            val clean = title.trim()
            val cleanDueDate = dueDate.trim()
            val dateOk = cleanDueDate.isBlank() || try {
                LocalDate.parse(cleanDueDate).toString() == cleanDueDate
            } catch (_: Exception) { false }
            if (clean.isBlank()) {
                onSpeak("escribe el nombre de la tarea.")
            } else if (!dateOk) {
                onSpeak("la fecha debe tener formato año, mes y día.")
            } else {
                tasks.add(WorkTask(UUID.randomUUID().toString(), clean, priority, "pendiente", cleanDueDate))
                persist()
                title = ""
                dueDate = ""
                priority = "normal"
                onSpeak("tarea guardada correctamente.")
            }
        }, modifier = Modifier.fillMaxWidth(), enabled = title.isNotBlank()) { Text("crear tarea") }
        Spacer(Modifier.height(8.dp))
        Text("lista de tareas", color = cyan, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(value = searchText, onValueChange = { searchText = it },
            label = { Text("buscar tarea") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("todas", "pendientes", "en curso", "completadas").forEach { option ->
                FilterChip(selected = taskFilter == option, onClick = { taskFilter = option },
                    label = { Text(option) })
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (filteredTasks.isEmpty()) {
                item { Text("no hay tareas que coincidan con el filtro.", color = muted, fontSize = 12.sp) }
            }
            items(filteredTasks, key = { it.id }) { task ->
                Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(task.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("${task.status} · prioridad ${task.priority}" +
                            if (task.dueDate.isNotBlank()) " · vence ${task.dueDate}" else "",
                            color = muted, fontSize = 11.sp)
                        val overdue = task.status != "completada" && task.dueDate.isNotBlank() &&
                            try { LocalDate.parse(task.dueDate).isBefore(LocalDate.now()) } catch (_: Exception) { false }
                        if (overdue) Text("vencida · requiere atención", color = Color(0xFFFF8A80), fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (task.status != "en curso") TextButton(onClick = {
                                val index = tasks.indexOfFirst { it.id == task.id }
                                if (index >= 0) tasks[index] = task.copy(status = "en curso")
                                persist()
                            }) { Text("iniciar") }
                            if (task.status != "completada") TextButton(onClick = {
                                val index = tasks.indexOfFirst { it.id == task.id }
                                if (index >= 0) tasks[index] = task.copy(status = "completada")
                                persist()
                            }) { Text("completar") }
                            if (task.status != "pendiente") TextButton(onClick = {
                                val index = tasks.indexOfFirst { it.id == task.id }
                                if (index >= 0) tasks[index] = task.copy(status = "pendiente")
                                persist()
                            }) { Text("reabrir") }
                            TextButton(onClick = {
                                tasks.removeAll { it.id == task.id }
                                persist()
                            }) { Text("eliminar") }
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("volver al núcleo") }
    }
}

@Composable
private fun Bullet(text: String) {
    Text("• $text", color = muted, fontSize = 13.sp)
}

@Composable
private fun ModuleCard(module: Module, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = panel)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("módulo ${module.number}", color = cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(module.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(module.detail, color = muted, fontSize = 12.sp)
            Text(module.state, color = cyan, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}


@Composable
private fun NucleusCore() {
    val transition = rememberInfiniteTransition(label = "segury-core-pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(animation = tween(1700), repeatMode = RepeatMode.Reverse),
        label = "core-pulse"
    )
    Canvas(Modifier.fillMaxWidth().height(142.dp)) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val base = size.minDimension * 0.19f
        drawCircle(cyan.copy(alpha = 0.10f), radius = base * 2.35f * pulse, center = androidx.compose.ui.geometry.Offset(centerX, centerY))
        drawCircle(cyan.copy(alpha = 0.75f), radius = base * 1.65f, center = androidx.compose.ui.geometry.Offset(centerX, centerY), style = Stroke(width = 2.dp.toPx()))
        drawCircle(Color(0xFF8CEBFF).copy(alpha = 0.55f), radius = base * 1.28f * pulse, center = androidx.compose.ui.geometry.Offset(centerX, centerY), style = Stroke(width = 1.dp.toPx()))
        drawCircle(cyan.copy(alpha = 0.9f), radius = base * 0.62f * pulse, center = androidx.compose.ui.geometry.Offset(centerX, centerY))
        drawCircle(Color.White.copy(alpha = 0.8f), radius = base * 0.20f, center = androidx.compose.ui.geometry.Offset(centerX, centerY))
        drawLine(cyan.copy(alpha = 0.45f), androidx.compose.ui.geometry.Offset(centerX - base * 2.5f, centerY), androidx.compose.ui.geometry.Offset(centerX + base * 2.5f, centerY), strokeWidth = 1.dp.toPx())
        drawLine(cyan.copy(alpha = 0.30f), androidx.compose.ui.geometry.Offset(centerX, centerY - base * 2.1f), androidx.compose.ui.geometry.Offset(centerX, centerY + base * 2.1f), strokeWidth = 1.dp.toPx())
    }
}
