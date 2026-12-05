package com.example

import com.example.data.InstalledAppsRepository
import com.example.data.LauncherPreferencesRepository
import com.example.model.AppEntry
import com.example.model.LauncherTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun tabsSerialization_roundTripPreservesOrderAndPackages() {
        val tabs = listOf(
            LauncherTab("favorit", "Favorit", listOf("com.android.camera", "com.whatsapp")),
            LauncherTab("kerjaan", "Kerjaan", listOf("com.google.android.gm")),
            LauncherTab("custom1", "Belajar", emptyList())
        )
        val encoded = LauncherPreferencesRepository.encodeTabs(tabs)
        val decoded = LauncherPreferencesRepository.decodeTabs(encoded)
        assertEquals(tabs, decoded)
    }

    @Test
    fun suggestDefaultTabPackages_populatesFavoritAndKerjaan() {
        val sampleApps = listOf(
            AppEntry("com.android.camera2", "Cam", "Kamera", null, null, 'K', true),
            AppEntry("com.android.chrome", "Browser", "Chrome", null, null, 'C', true),
            AppEntry("com.whatsapp", "Main", "WhatsApp", null, null, 'W', false),
            AppEntry("com.google.android.calendar", "Cal", "Calendar", null, null, 'C', true),
            AppEntry("com.google.android.gm", "Mail", "Gmail", null, null, 'G', true),
            AppEntry("com.android.calculator2", "Calc", "Calculator", null, null, 'C', true)
        )
        val (favs, work) = InstalledAppsRepository.suggestDefaultTabPackages(sampleApps)
        assertTrue(favs.contains("com.android.camera2"))
        assertTrue(favs.contains("com.whatsapp"))
        assertTrue(work.contains("com.google.android.calendar"))
        assertTrue(work.contains("com.google.android.gm"))
    }

    @Test
    fun reorderTabPackages_movesAppToExactPosition() {
        val initial = listOf("pkg.a", "pkg.b", "pkg.c", "pkg.d")
        val movedFirst = LauncherPreferencesRepository.reorderTabPackages(
            currentPackages = initial,
            packageName = "pkg.c",
            targetVisibleIndex = 0
        )
        assertEquals(listOf("pkg.c", "pkg.a", "pkg.b", "pkg.d"), movedFirst)

        val movedLast = LauncherPreferencesRepository.reorderTabPackages(
            currentPackages = movedFirst,
            packageName = "pkg.c",
            targetVisibleIndex = 3
        )
        assertEquals(listOf("pkg.a", "pkg.b", "pkg.d", "pkg.c"), movedLast)
    }
}
