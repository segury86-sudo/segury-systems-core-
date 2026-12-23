package com.segury.phone

import org.junit.Assert.assertEquals
import org.junit.Test

class AppFilterTest {
    private val apps = listOf(
        LaunchableApp("Ajustes", "android.settings", "SettingsActivity", null),
        LaunchableApp("Cámara", "android.camera", "CameraActivity", null),
        LaunchableApp("Contactos", "android.contacts", "ContactsActivity", null)
    )

    @Test
    fun blankQueryReturnsAllApps() {
        assertEquals(3, filterLauncherApps(apps, " ").size)
    }

    @Test
    fun searchIsCaseInsensitive() {
        val result = filterLauncherApps(apps, "cÁM")
        assertEquals(listOf("Cámara"), result.map { it.label })
    }

    @Test
    fun noMatchReturnsEmptyList() {
        assertEquals(emptyList<LaunchableApp>(), filterLauncherApps(apps, "NoExiste"))
    }
}
