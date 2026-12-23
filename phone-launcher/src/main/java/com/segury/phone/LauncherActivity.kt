package com.segury.phone

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Background = Color(0xFF07111F)
private val CardBackground = Color(0xFF12243A)
private val Accent = Color(0xFF63D5FF)
private val SecondaryText = Color(0xFFB7C7D8)

class LauncherActivity : ComponentActivity() {

    private val appsState = mutableStateOf<List<LaunchableApp>>(emptyList())
    private val defaultHomeState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContent {
            SeguryPhoneLauncher(
                apps = appsState.value,
                isDefaultHome = defaultHomeState.value,
                onLaunchApp = ::launchInstalledApp,
                onRefresh = ::refreshLauncherState
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshLauncherState()
    }

    private fun refreshLauncherState() {
        appsState.value = loadLaunchableApps()
        defaultHomeState.value = isDefaultHomeRoleHeld()
    }

    private fun isDefaultHomeRoleHeld(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val manager = getSystemService(RoleManager::class.java) ?: return false
        return manager.isRoleAvailable(RoleManager.ROLE_HOME) &&
            manager.isRoleHeld(RoleManager.ROLE_HOME)
    }

    private fun loadLaunchableApps(): List<LaunchableApp> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val resolved: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.queryIntentActivities(
                query,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(query, 0)
        }

        return resolved.mapNotNull { info ->
            val activityInfo = info.activityInfo ?: return@mapNotNull null
            if (!activityInfo.enabled || !activityInfo.exported ||
                !activityInfo.applicationInfo.enabled
            ) return@mapNotNull null

            val label = runCatching {
                info.loadLabel(packageManager).toString()
            }.getOrDefault(activityInfo.packageName)

            val icon = runCatching {
                info.loadIcon(packageManager).toBitmap(112, 112, Bitmap.Config.ARGB_8888)
            }.getOrNull()

            LaunchableApp(
                label = label,
                packageName = activityInfo.packageName,
                activityName = activityInfo.name,
                icon = icon
            )
        }.distinctBy { it.packageName + "/" + it.activityName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    private fun launchInstalledApp(app: LaunchableApp) {
        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            startActivity(launchIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Esta aplicación ya no está disponible.", Toast.LENGTH_SHORT).show()
            refreshLauncherState()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android bloqueó la apertura de esta actividad.", Toast.LENGTH_SHORT).show()
        }
    }
}

private enum class LauncherPage { HOME, DRAWER, SETTINGS }

@Composable
private fun SeguryPhoneLauncher(
    apps: List<LaunchableApp>,
    isDefaultHome: Boolean,
    onLaunchApp: (LaunchableApp) -> Unit,
    onRefresh: () -> Unit
) {
    var page by remember { mutableStateOf(LauncherPage.HOME) }
    var search by remember { mutableStateOf("") }
    val context = LocalContext.current

    val homeRoleRequest = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        onRefresh()
    }

    fun requestDefaultHome() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roles = context.getSystemService(RoleManager::class.java)
                if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    homeRoleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
                } else {
                    showToast(context, "Android no ofrece el selector de aplicación de inicio.")
                }
            } else {
                context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            }
        } catch (_: ActivityNotFoundException) {
            showToast(context, "Abre Ajustes de Android y busca Aplicación de inicio.")
        } catch (_: SecurityException) {
            showToast(context, "Android no permitió abrir el selector de inicio.")
        }
    }

    BackHandler(enabled = page != LauncherPage.HOME) {
        page = LauncherPage.HOME
        search = ""
    }

    val visibleApps = remember(apps, search) {
        filterLauncherApps(apps, search)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = Background,
            surface = CardBackground,
            onPrimary = Background,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF10253D), Background, Color(0xFF0C2035))
                    )
                )
        ) {
            when (page) {
                LauncherPage.HOME -> HomeScreen(
                    apps = apps,
                    isDefaultHome = isDefaultHome,
                    onOpenDrawer = { search = ""; page = LauncherPage.DRAWER },
                    onOpenSettings = { page = LauncherPage.SETTINGS },
                    onRefresh = onRefresh,
                    onLaunchApp = onLaunchApp
                )
                LauncherPage.DRAWER -> AppDrawerScreen(
                    apps = visibleApps,
                    search = search,
                    onSearchChanged = { search = it },
                    onBack = { page = LauncherPage.HOME; search = "" },
                    onLaunchApp = onLaunchApp
                )
                LauncherPage.SETTINGS -> LauncherSettingsScreen(
                    isDefaultHome = isDefaultHome,
                    onBack = { page = LauncherPage.HOME },
                    onSetDefault = ::requestDefaultHome
                )
            }
        }
    }
}

private fun showToast(context: android.content.Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}

@Composable
private fun HomeScreen(
    apps: List<LaunchableApp>,
    isDefaultHome: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val time = remember(now) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
    }
    val date = remember(now) {
        SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es", "MX"))
            .format(Date(now))
            .replaceFirstChar { it.titlecase(Locale("es", "MX")) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("SEGURY", color = Color.White, fontSize = 13.sp, letterSpacing = 4.sp)
                Text("PHONE", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, "Actualizar aplicaciones", tint = Color.White)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, "Ajustes del launcher", tint = Color.White)
                }
            }
        }

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(time, color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Light)
            Text(date, color = SecondaryText, fontSize = 14.sp)
            Spacer(Modifier.height(28.dp))
            Surface(
                color = Color.White.copy(alpha = 0.07f),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = Accent.copy(alpha = 0.15f), shape = CircleShape) {
                            Icon(Icons.Rounded.Shield, null, tint = Accent, modifier = Modifier.padding(10.dp).size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("SEGURY CORE", color = Color.White, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
                            Text("Entorno de inicio Android", color = SecondaryText, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(8.dp).background(
                                if (isDefaultHome) Color(0xFF61D997) else Accent,
                                CircleShape
                            )
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isDefaultHome) "Launcher predeterminado" else "Listo para seleccionar como launcher",
                            color = if (isDefaultHome) Color(0xFF8FE5B4) else SecondaryText,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(apps.size.toString() + " aplicaciones detectadas", color = SecondaryText, fontSize = 11.sp)
                }
            }
        }

        Column {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ACCESOS", color = SecondaryText, fontSize = 10.sp, letterSpacing = 2.sp)
                Text(apps.size.toString() + " apps", color = SecondaryText, fontSize = 10.sp)
            }
            Spacer(Modifier.height(14.dp))
            if (apps.isEmpty()) {
                Text(
                    "Android no informó aplicaciones disponibles. Actualiza la lista o abre el cajón.",
                    color = SecondaryText,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    apps.take(4).forEach { app ->
                        DockApp(app = app, onClick = { onLaunchApp(app) })
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Surface(
                color = Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDrawer)
            ) {
                Row(
                    Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Apps, null, tint = Accent)
                    Spacer(Modifier.width(10.dp))
                    Text("Todas las aplicaciones", color = Color.White, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.ArrowForward, null, tint = SecondaryText, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "SEGURY SYSTEMS CORE",
                color = Color.White.copy(alpha = 0.35f),
                fontSize = 9.sp,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DockApp(app: LaunchableApp, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(68.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(app, 52)
        Spacer(Modifier.height(6.dp))
        Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AppDrawerScreen(
    apps: List<LaunchableApp>,
    search: String,
    onSearchChanged: (String) -> Unit,
    onBack: () -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, "Volver", tint = Color.White)
            }
            Column {
                Text("Aplicaciones", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Aplicaciones de inicio detectadas por Android", color = SecondaryText, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChanged,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Buscar aplicación…", color = SecondaryText) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Accent) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { onSearchChanged("") }) {
                        Icon(Icons.Rounded.Close, "Limpiar búsqueda", tint = SecondaryText)
                    }
                }
            },
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Accent,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                cursorColor = Accent
            )
        )
        Spacer(Modifier.height(16.dp))
        if (apps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (search.isBlank()) "No se encontraron aplicaciones de inicio." else "No hay coincidencias.",
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(apps, key = { it.packageName + "/" + it.activityName }) { app ->
                    Column(
                        Modifier.fillMaxWidth().clickable { onLaunchApp(app) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppIcon(app, 50)
                        Spacer(Modifier.height(7.dp))
                        Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 2, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(app: LaunchableApp, size: Int) {
    val bitmap = app.icon
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = app.label,
            modifier = Modifier.size(size.dp).clip(RoundedCornerShape(15.dp)),
            contentScale = ContentScale.Fit
        )
    } else {
        Surface(
            color = CardBackground,
            shape = RoundedCornerShape(15.dp),
            modifier = Modifier.size(size.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(app.label.take(1).uppercase(Locale.getDefault()), color = Accent, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LauncherSettingsScreen(
    isDefaultHome: Boolean,
    onBack: () -> Unit,
    onSetDefault: () -> Unit
) {
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, "Volver", tint = Color.White)
            }
            Text("Ajustes", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
        SettingsCard(
            iconContent = { Icon(Icons.Rounded.Home, null, tint = Accent, modifier = Modifier.size(30.dp)) },
            title = "Aplicación de inicio",
            description = if (isDefaultHome) {
                "SEGURY PHONE está seleccionado como launcher predeterminado."
            } else {
                "Solicita a Android seleccionar SEGURY PHONE como aplicación de inicio. La decisión permanece bajo tu control."
            },
            actionLabel = if (isDefaultHome) "Ver selector de inicio" else "Establecer como predeterminado",
            onAction = onSetDefault
        )
        Spacer(Modifier.height(14.dp))
        SettingsCard(
            iconContent = { Icon(Icons.Rounded.Brush, null, tint = Accent, modifier = Modifier.size(30.dp)) },
            title = "Fondo de pantalla",
            description = "Abre el selector de fondos de Android. El sistema controla la selección y los permisos.",
            actionLabel = "Elegir fondo",
            onAction = { safeStart(context, Intent(Intent.ACTION_SET_WALLPAPER)) }
        )
        Spacer(Modifier.height(14.dp))
        SettingsCard(
            iconContent = { Icon(Icons.Rounded.Settings, null, tint = Accent, modifier = Modifier.size(30.dp)) },
            title = "Ajustes de Android",
            description = "Accede a los controles del sistema sin ocultar ni reemplazar sus funciones.",
            actionLabel = "Abrir ajustes",
            onAction = { safeStart(context, Intent(Settings.ACTION_SETTINGS)) }
        )
        Spacer(Modifier.height(14.dp))
        SettingsCard(
            iconContent = { Icon(Icons.Rounded.Info, null, tint = Accent, modifier = Modifier.size(30.dp)) },
            title = "Información de SEGURY PHONE",
            description = "Abre la ficha de la aplicación en los ajustes de Android.",
            actionLabel = "Ver información de la aplicación",
            onAction = {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + context.packageName)
                )
                safeStart(context, intent)
            }
        )
        Spacer(Modifier.height(18.dp))
        Text(
            "SEGURY PHONE no sustituye la pantalla de bloqueo ni modifica permisos del sistema. Para volver al launcher anterior, selecciona otra aplicación de inicio en Ajustes de Android.",
            color = SecondaryText,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(22.dp))
        Text("VERSIÓN 0.1.0 · SEGURY SYSTEMS CORE", color = SecondaryText, fontSize = 10.sp, letterSpacing = 1.4.sp)
    }
}

@Composable
private fun SettingsCard(
    iconContent: @Composable () -> Unit,
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(color = Color.White.copy(alpha = 0.07f), shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            iconContent()
            Spacer(Modifier.height(10.dp))
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(description, color = SecondaryText, fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun safeStart(context: android.content.Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        showToast(context, "Esta opción no está disponible en este dispositivo.")
    } catch (_: SecurityException) {
        showToast(context, "Android no permitió abrir esta opción.")
    }
}
