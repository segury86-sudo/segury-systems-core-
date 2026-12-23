package com.segury.phone

internal data class LaunchableApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: android.graphics.Bitmap?
)

internal fun filterLauncherApps(
    apps: List<LaunchableApp>,
    query: String
): List<LaunchableApp> {
    val normalized = query.trim()
    if (normalized.isEmpty()) return apps
    return apps.filter { it.label.contains(normalized, ignoreCase = true) }
}
