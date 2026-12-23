@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.segury.phone

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlin.math.ceil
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
    private val pinnedKeysState = mutableStateOf<List<String>>(emptyList())
    private val hostedWidgetsState = mutableStateOf<List<HostedWidget>>(emptyList())
    private val workspacePreferencesState = mutableStateOf(WorkspacePreferences())
    private val workspacePrefs by lazy { getSharedPreferences("segury_phone_workspace", MODE_PRIVATE) }
    private val appWidgetHost by lazy { AppWidgetHost(this, APP_WIDGET_HOST_ID) }
    private val appWidgetManager by lazy { AppWidgetManager.getInstance(this) }
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        pinnedKeysState.value = loadPinnedKeys()
        workspacePreferencesState.value = loadWorkspacePreferences()
        setContent {
            SeguryPhoneLauncher(
                apps = appsState.value,
                pinnedKeys = pinnedKeysState.value,
                hostedWidgets = hostedWidgetsState.value,
                workspacePreferences = workspacePreferencesState.value,
                widgetHost = appWidgetHost,
                isDefaultHome = defaultHomeState.value,
                onLaunchApp = ::launchInstalledApp,
                onRefresh = ::refreshLauncherState,
                onTogglePin = ::togglePinnedApp,
                onMovePinned = ::movePinnedApp,
                onAddWidget = ::requestAddWidget,
                onRemoveWidget = ::removeWidget,
                onSaveWorkspacePreferences = ::saveWorkspacePreferences,
                onOpenSystemPanel = ::openSystemPanel
            )
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
        refreshHostedWidgets()
    }

    override fun onStop() {
        runCatching { appWidgetHost.stopListening() }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshLauncherState()
    }

    private fun appKey(app: LaunchableApp) = app.packageName + "/" + app.activityName

    private fun loadPinnedKeys(): List<String> =
        workspacePrefs.getString("pinned_apps", "").orEmpty()
            .split("\n").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    private fun savePinnedKeys(keys: List<String>) {
        val safe = keys.distinct()
        workspacePrefs.edit().putString("pinned_apps", safe.joinToString("\n")).apply()
        pinnedKeysState.value = safe
    }

    private fun loadWorkspacePreferences(): WorkspacePreferences {
        val columns = workspacePrefs.getInt("home_columns", 4).coerceIn(3, 5)
        val showLabels = workspacePrefs.getBoolean("home_show_labels", true)
        return WorkspacePreferences(columns = columns, showLabels = showLabels)
    }

    private fun saveWorkspacePreferences(preferences: WorkspacePreferences) {
        val safe = preferences.copy(columns = preferences.columns.coerceIn(3, 5))
        workspacePrefs.edit()
            .putInt("home_columns", safe.columns)
            .putBoolean("home_show_labels", safe.showLabels)
            .apply()
        workspacePreferencesState.value = safe
    }

    private fun togglePinnedApp(app: LaunchableApp) {
        val key = appKey(app)
        val current = pinnedKeysState.value.toMutableList()
        if (key in current) current.remove(key) else current.add(key)
        savePinnedKeys(current)
    }

    private fun movePinnedApp(app: LaunchableApp, delta: Int) {
        val current = pinnedKeysState.value.toMutableList()
        val index = current.indexOf(appKey(app))
        val target = index + delta
        if (index < 0 || target !in current.indices) return
        val moved = current.removeAt(index)
        current.add(target, moved)
        savePinnedKeys(current)
    }

    private fun refreshLauncherState() {
        val found = loadLaunchableApps()
        appsState.value = found
        val validKeys = found.map(::appKey).toSet()
        val cleanedPins = pinnedKeysState.value.filter { it in validKeys }
        if (cleanedPins != pinnedKeysState.value) savePinnedKeys(cleanedPins)
        defaultHomeState.value = isDefaultHomeRoleHeld()
        refreshHostedWidgets()
    }

    private fun isDefaultHomeRoleHeld(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = getSystemService(RoleManager::class.java) ?: return false
            return manager.isRoleAvailable(RoleManager.ROLE_HOME) && manager.isRoleHeld(RoleManager.ROLE_HOME)
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == packageName
    }

    private fun loadLaunchableApps(): List<LaunchableApp> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(query, 0)
        }
        return resolved.mapNotNull { info ->
            val activityInfo = info.activityInfo ?: return@mapNotNull null
            if (!activityInfo.enabled || !activityInfo.exported || !activityInfo.applicationInfo.enabled) return@mapNotNull null
            val label = runCatching { info.loadLabel(packageManager).toString() }.getOrDefault(activityInfo.packageName)
            val icon = runCatching { info.loadIcon(packageManager).toBitmap(112, 112, Bitmap.Config.ARGB_8888) }.getOrNull()
            LaunchableApp(label, activityInfo.packageName, activityInfo.name, icon)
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

    private fun requestAddWidget() {
        val id = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        val picker = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(picker, REQUEST_PICK_WIDGET)
        } catch (_: ActivityNotFoundException) {
            discardPendingWidget()
            Toast.makeText(this, "El selector de widgets no está disponible.", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Widget provider activities use Android activity results.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PICK_WIDGET) {
            val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
            if (resultCode != Activity.RESULT_OK || id == AppWidgetManager.INVALID_APPWIDGET_ID) {
                discardPendingWidget()
                return
            }
            pendingWidgetId = id
            val provider = appWidgetManager.getAppWidgetInfo(id)
            if (provider?.configure != null) {
                val configure = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = provider.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                try {
                    @Suppress("DEPRECATION")
                    startActivityForResult(configure, REQUEST_CONFIGURE_WIDGET)
                } catch (_: ActivityNotFoundException) {
                    discardPendingWidget()
                    Toast.makeText(this, "No se pudo abrir la configuración del widget.", Toast.LENGTH_LONG).show()
                }
            } else {
                persistPendingWidget(id)
            }
            return
        }
        if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            if (resultCode == Activity.RESULT_OK) persistPendingWidget(pendingWidgetId) else discardPendingWidget()
        }
    }

    private fun persistPendingWidget(id: Int) {
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val ids = loadWidgetIds().toMutableSet()
            ids.add(id)
            workspacePrefs.edit().putString("widget_ids", ids.joinToString(",")).apply()
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        refreshHostedWidgets()
    }

    private fun discardPendingWidget() {
        if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) runCatching { appWidgetHost.deleteAppWidgetId(pendingWidgetId) }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun loadWidgetIds(): List<Int> =
        workspacePrefs.getString("widget_ids", "").orEmpty().split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it != AppWidgetManager.INVALID_APPWIDGET_ID }.distinct()

    private fun refreshHostedWidgets() {
        hostedWidgetsState.value = loadWidgetIds().mapNotNull { id ->
            appWidgetManager.getAppWidgetInfo(id)?.let { HostedWidget(id, it) }
        }
    }

    private fun removeWidget(id: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(id) }
        val remaining = loadWidgetIds().filterNot { it == id }
        workspacePrefs.edit().putString("widget_ids", remaining.joinToString(",")).apply()
        refreshHostedWidgets()
    }

    private fun openSystemPanel(panel: String) {
        val action = when (panel) {
            "wifi" -> if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS
            "internet" -> if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIRELESS_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "volume" -> if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_VOLUME else Settings.ACTION_SOUND_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        try {
            startActivity(Intent(action))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Este panel no está disponible; abre Ajustes de Android.", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android no permitió abrir este panel.", Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        private const val APP_WIDGET_HOST_ID = 0x53475048
        private const val REQUEST_PICK_WIDGET = 4101
        private const val REQUEST_CONFIGURE_WIDGET = 4102
    }
}

private enum class LauncherPage { HOME, DRAWER, SETTINGS, WIDGETS, CONTROLS, WORKSPACE }

private data class HostedWidget(val id: Int, val providerInfo: AppWidgetProviderInfo)

private data class WorkspacePreferences(
    val columns: Int = 4,
    val showLabels: Boolean = true
)

@Composable
private fun SeguryPhoneLauncher(
    apps: List<LaunchableApp>,
    pinnedKeys: List<String>,
    hostedWidgets: List<HostedWidget>,
    workspacePreferences: WorkspacePreferences,
    widgetHost: AppWidgetHost,
    isDefaultHome: Boolean,
    onLaunchApp: (LaunchableApp) -> Unit,
    onRefresh: () -> Unit,
    onTogglePin: (LaunchableApp) -> Unit,
    onMovePinned: (LaunchableApp, Int) -> Unit,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onSaveWorkspacePreferences: (WorkspacePreferences) -> Unit,
    onOpenSystemPanel: (String) -> Unit
) {
    var page by remember { mutableStateOf(LauncherPage.HOME) }
    var search by remember { mutableStateOf("") }
    val context = LocalContext.current
    val pinnedApps = remember(apps, pinnedKeys) {
        val byKey = apps.associateBy { it.packageName + "/" + it.activityName }
        pinnedKeys.mapNotNull { byKey[it] }
    }
    val homeRoleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { onRefresh() }

    fun requestDefaultHome() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roles = context.getSystemService(RoleManager::class.java)
                if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    homeRoleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
                } else showToast(context, "Android no ofrece el selector de aplicación de inicio.")
            } else context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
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
    val visibleApps = remember(apps, search) { filterLauncherApps(apps, search) }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Accent, background = Background, surface = CardBackground,
        onPrimary = Background, onBackground = Color.White, onSurface = Color.White
    )) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF10253D), Background, Color(0xFF0C2035))))) {
            when (page) {
                LauncherPage.HOME -> HomeScreen(
                    apps = apps, pinnedApps = pinnedApps, workspacePreferences = workspacePreferences, isDefaultHome = isDefaultHome,
                    onOpenDrawer = { search = ""; page = LauncherPage.DRAWER },
                    onOpenSettings = { page = LauncherPage.SETTINGS },
                    onOpenWidgets = { page = LauncherPage.WIDGETS },
                    onOpenControls = { page = LauncherPage.CONTROLS },
                    onRefresh = onRefresh, onLaunchApp = onLaunchApp,
                    onUnpin = onTogglePin, onMovePinned = onMovePinned,
                    onOpenWorkspaceSettings = { page = LauncherPage.WORKSPACE }
                )
                LauncherPage.DRAWER -> AppDrawerScreen(
                    apps = visibleApps, search = search, pinnedKeys = pinnedKeys.toSet(),
                    onSearchChanged = { search = it },
                    onBack = { page = LauncherPage.HOME; search = "" },
                    onLaunchApp = onLaunchApp, onTogglePin = onTogglePin
                )
                LauncherPage.SETTINGS -> LauncherSettingsScreen(
                    isDefaultHome = isDefaultHome, onBack = { page = LauncherPage.HOME },
                    onSetDefault = ::requestDefaultHome,
                    onOpenControls = { page = LauncherPage.CONTROLS },
                    onOpenWorkspaceSettings = { page = LauncherPage.WORKSPACE }
                )
                LauncherPage.WIDGETS -> WidgetHostScreen(
                    widgets = hostedWidgets, host = widgetHost,
                    onBack = { page = LauncherPage.HOME }, onAddWidget = onAddWidget,
                    onRemoveWidget = onRemoveWidget
                )
                LauncherPage.WORKSPACE -> WorkspaceSettingsScreen(
                    preferences = workspacePreferences,
                    onBack = { page = LauncherPage.HOME },
                    onSave = onSaveWorkspacePreferences
                )
                LauncherPage.CONTROLS -> SystemControlsScreen(
                    onBack = { page = LauncherPage.HOME }, onOpenPanel = onOpenSystemPanel
                )
            }
        }
    }
}

private fun showToast(context: android.content.Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeScreen(
    apps: List<LaunchableApp>,
    pinnedApps: List<LaunchableApp>,
    workspacePreferences: WorkspacePreferences,
    isDefaultHome: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenControls: () -> Unit,
    onRefresh: () -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit,
    onUnpin: (LaunchableApp) -> Unit,
    onMovePinned: (LaunchableApp, Int) -> Unit,
    onOpenWorkspaceSettings: () -> Unit
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000L) } }
    val time = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)) }
    val date = remember(now) {
        SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es", "MX")).format(Date(now))
            .replaceFirstChar { it.titlecase(Locale("es", "MX")) }
    }
    val itemsPerPage = workspacePreferences.columns * 2
    val pageCount = maxOf(1, ceil(pinnedApps.size / itemsPerPage.toDouble()).toInt())
    val pagerState = rememberPagerState(pageCount = { pageCount })

    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("SEGURY", color = Color.White, fontSize = 13.sp, letterSpacing = 4.sp)
                    Text("PHONE", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenControls) { Icon(Icons.Rounded.Tune, "Controles", tint = Color.White) }
                    IconButton(onClick = onOpenWidgets) { Icon(Icons.Rounded.Widgets, "Widgets", tint = Color.White) }
                    IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "Actualizar aplicaciones", tint = Color.White) }
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Rounded.Settings, "Ajustes", tint = Color.White) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(time, color = Color.White, fontSize = 68.sp, fontWeight = FontWeight.Light)
                Text(date, color = SecondaryText, fontSize = 13.sp)
            }
            Spacer(Modifier.height(16.dp))
            Surface(color = Color.White.copy(alpha = 0.07f), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, null, tint = Accent, modifier = Modifier.size(27.dp))
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("SEGURY CORE", color = Color.White, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                        Text(if (isDefaultHome) "Launcher predeterminado" else "Listo para ser tu pantalla de inicio",
                            color = if (isDefaultHome) Color(0xFF8FE5B4) else SecondaryText, fontSize = 11.sp)
                    }
                    Text("${apps.size} apps", color = SecondaryText, fontSize = 11.sp)
                }
            }
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("MI ESCRITORIO", color = SecondaryText, fontSize = 10.sp, letterSpacing = 2.sp)
                Text("Mantén pulsado para organizar", color = SecondaryText, fontSize = 9.sp)
            }
            Spacer(Modifier.height(12.dp))
            if (pinnedApps.isEmpty()) {
                Surface(color = Color.White.copy(alpha = 0.06f), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Apps, null, tint = Accent, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Tu escritorio está vacío", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Abre Todas las aplicaciones y mantén pulsada una app para fijarla aquí.", color = SecondaryText, fontSize = 11.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onOpenDrawer) { Text("Añadir aplicaciones") }
                    }
                }
            } else {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().height(218.dp)) { page ->
                    val pageApps = pinnedApps.drop(page * itemsPerPage).take(itemsPerPage)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(workspacePreferences.columns), modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp), userScrollEnabled = false
                    ) {
                        items(pageApps, key = { it.packageName + "/" + it.activityName }) { app ->
                            HomeAppTile(
                                app = app, showLabel = workspacePreferences.showLabels, onLaunch = { onLaunchApp(app) },
                                onRemove = { onUnpin(app) },
                                onMoveEarlier = { onMovePinned(app, -1) },
                                onMoveLater = { onMovePinned(app, 1) }
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(pageCount) { index ->
                        val selected = pagerState.currentPage == index
                        Box(Modifier.padding(horizontal = 4.dp).size(if (selected) 8.dp else 6.dp)
                            .background(if (selected) Accent else Color.White.copy(alpha = 0.35f), CircleShape))
                    }
                }
            }
        }

        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(color = Color.White.copy(alpha = 0.10f), shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).clickable(onClick = onOpenDrawer)) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Apps, null, tint = Accent); Spacer(Modifier.width(8.dp))
                        Text("Aplicaciones", color = Color.White, fontWeight = FontWeight.Medium)
                    }
                }
                Surface(color = Color.White.copy(alpha = 0.10f), shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).clickable(onClick = onOpenWidgets)) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Widgets, null, tint = Accent); Spacer(Modifier.width(8.dp))
                        Text("Widgets", color = Color.White, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("SEGURY SYSTEMS CORE", color = Color.White.copy(alpha = 0.35f), fontSize = 9.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun HomeAppTile(
    app: LaunchableApp,
    showLabel: Boolean,
    onLaunch: () -> Unit,
    onRemove: () -> Unit,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        Column(Modifier.fillMaxWidth().combinedClickable(onClick = onLaunch, onLongClick = { menuExpanded = true }),
            horizontalAlignment = Alignment.CenterHorizontally) {
            AppIcon(app, 50)
            Spacer(Modifier.height(6.dp))
            if (showLabel) Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 2, textAlign = TextAlign.Center)
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DropdownMenuItem(text = { Text("Mover antes") }, onClick = { menuExpanded = false; onMoveEarlier() })
            DropdownMenuItem(text = { Text("Mover después") }, onClick = { menuExpanded = false; onMoveLater() })
            DropdownMenuItem(text = { Text("Quitar del escritorio") }, onClick = { menuExpanded = false; onRemove() })
        }
    }
}

@Composable
private fun AppDrawerScreen(
    apps: List<LaunchableApp>,
    search: String,
    pinnedKeys: Set<String>,
    onSearchChanged: (String) -> Unit,
    onBack: () -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit,
    onTogglePin: (LaunchableApp) -> Unit
) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Volver", tint = Color.White) }
            Column {
                Text("Aplicaciones", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Mantén pulsada una app para fijarla o quitarla", color = SecondaryText, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = search, onValueChange = onSearchChanged, modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Buscar aplicación…", color = SecondaryText) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Accent) },
            trailingIcon = { if (search.isNotEmpty()) IconButton(onClick = { onSearchChanged("") }) { Icon(Icons.Rounded.Close, "Limpiar", tint = SecondaryText) } },
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = Accent, unfocusedBorderColor = Color.White.copy(alpha = 0.2f), cursorColor = Accent)
        )
        Spacer(Modifier.height(16.dp))
        if (apps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (search.isBlank()) "No se encontraron aplicaciones de inicio." else "No hay coincidencias.", color = SecondaryText, textAlign = TextAlign.Center)
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                items(apps, key = { it.packageName + "/" + it.activityName }) { app ->
                    val key = app.packageName + "/" + app.activityName
                    Column(Modifier.fillMaxWidth().combinedClickable(onClick = { onLaunchApp(app) }, onLongClick = { onTogglePin(app) }),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            AppIcon(app, 50)
                            if (key in pinnedKeys) {
                                Box(Modifier.align(Alignment.BottomEnd).size(16.dp).background(Accent, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Star, null, tint = Background, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 2, textAlign = TextAlign.Center)
                        Text(if (key in pinnedKeys) "Fijada" else "Mantén para fijar", color = if (key in pinnedKeys) Accent else SecondaryText, fontSize = 8.sp)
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
private fun WorkspaceSettingsScreen(
    preferences: WorkspacePreferences,
    onBack: () -> Unit,
    onSave: (WorkspacePreferences) -> Unit
) {
    Column(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, "Volver", tint = Color.White)
            }
            Text("Personalizar escritorio", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
        Text("Columnas de iconos", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("Elige cuántos iconos aparecen en cada fila.", color = SecondaryText, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            (3..5).forEach { count ->
                Button(
                    onClick = { onSave(preferences.copy(columns = count)) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (preferences.columns == count) Accent else CardBackground,
                        contentColor = if (preferences.columns == count) Background else Color.White
                    )
                ) {
                    Text(count.toString())
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Surface(color = Color.White.copy(alpha = 0.07f), shape = RoundedCornerShape(18.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Mostrar nombres", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Muestra u oculta el texto debajo de cada icono.", color = SecondaryText, fontSize = 11.sp)
                }
                Switch(
                    checked = preferences.showLabels,
                    onCheckedChange = { onSave(preferences.copy(showLabels = it)) }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Los cambios se guardan automáticamente en este dispositivo.", color = SecondaryText, fontSize = 11.sp)
    }
}

@Composable
private fun WidgetHostScreen(
    widgets: List<HostedWidget>,
    host: AppWidgetHost,
    onBack: () -> Unit,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Volver", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("Widgets", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Widgets reales de tus aplicaciones", color = SecondaryText, fontSize = 10.sp)
            }
            IconButton(onClick = onAddWidget) { Icon(Icons.Rounded.Add, "Añadir widget", tint = Accent) }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onAddWidget, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Añadir widget")
        }
        Spacer(Modifier.height(14.dp))
        if (widgets.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Widgets, null, tint = Accent, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Todavía no hay widgets", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Añade reloj, calendario, clima y otros widgets instalados.", color = SecondaryText, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                widgets.forEach { widget ->
                    Surface(color = Color.White.copy(alpha = 0.07f), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(widget.providerInfo.loadLabel(context.packageManager).toString(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                IconButton(onClick = { onRemoveWidget(widget.id) }) { Icon(Icons.Rounded.Close, "Quitar widget", tint = SecondaryText) }
                            }
                            AndroidView(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                                factory = { ctx -> host.createView(ctx, widget.id, widget.providerInfo).apply { setAppWidget(widget.id, widget.providerInfo) } },
                                update = { view -> view.setAppWidget(widget.id, widget.providerInfo) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemControlsScreen(onBack: () -> Unit, onOpenPanel: (String) -> Unit) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars).padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Volver", tint = Color.White) }
            Text("Controles del sistema", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Text("Accesos a los paneles oficiales de Android. SEGURY PHONE no cambia ajustes protegidos por su cuenta.", color = SecondaryText, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        SystemPanelButton("Wi-Fi", "wifi", onOpenPanel)
        SystemPanelButton("Internet y conectividad", "internet", onOpenPanel)
        SystemPanelButton("Bluetooth", "bluetooth", onOpenPanel)
        SystemPanelButton("Volumen y sonido", "volume", onOpenPanel)
        SystemPanelButton("Batería", "battery", onOpenPanel)
        SystemPanelButton("Pantalla", "display", onOpenPanel)
    }
}

@Composable
private fun SystemPanelButton(label: String, panel: String, onOpenPanel: (String) -> Unit) {
    Surface(color = Color.White.copy(alpha = 0.08f), shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onOpenPanel(panel) }) {
        Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Tune, null, tint = Accent); Spacer(Modifier.width(12.dp))
            Text(label, color = Color.White, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ArrowForward, null, tint = SecondaryText)
        }
    }
}

@Composable
private fun LauncherSettingsScreen(
    isDefaultHome: Boolean,
    onBack: () -> Unit,
    onSetDefault: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenWorkspaceSettings: () -> Unit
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
        Spacer(Modifier.height(14.dp))
        SettingsCard(
            iconContent = { Icon(Icons.Rounded.Brush, null, tint = Accent, modifier = Modifier.size(30.dp)) },
            title = "Personalizar escritorio",
            description = "Elige cuántos iconos caben por fila y si quieres mostrar los nombres debajo.",
            actionLabel = "Personalizar",
            onAction = onOpenWorkspaceSettings
        )
        Spacer(Modifier.height(14.dp))
        SettingsCard(
            iconContent = { Icon(Icons.Rounded.Tune, null, tint = Accent, modifier = Modifier.size(30.dp)) },
            title = "Controles del sistema",
            description = "Accesos a Wi-Fi, Bluetooth, sonido, batería y pantalla mediante paneles oficiales de Android.",
            actionLabel = "Abrir controles",
            onAction = onOpenControls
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
