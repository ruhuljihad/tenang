package com.example

import com.example.data.AppIconProcessor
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
            AppEntry("com.android.camera2", "Cam", "Kamera", null, 'K', true),
            AppEntry("com.android.chrome", "Browser", "Chrome", null, 'C', true),
            AppEntry("com.whatsapp", "Main", "WhatsApp", null, 'W', false),
            AppEntry("com.google.android.calendar", "Cal", "Calendar", null, 'C', true),
            AppEntry("com.google.android.gm", "Mail", "Gmail", null, 'G', true),
            AppEntry("com.android.calculator2", "Calc", "Calculator", null, 'C', true)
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

    @Test
    fun cleanWhiteBackgroundPixels_removesOuterWhiteCardAndPreservesInnerWhiteLogo() {
        val size = 24
        val white = 0xFFFFFFFF.toInt()
        val red = 0xFFE53935.toInt()
        val pixels = IntArray(size * size) { white }

        // Draw a closed colored box from 6..17, with enclosed interior white pixels from 9..14
        for (y in 6..17) {
            for (x in 6..17) {
                val isBorder = x <= 7 || x >= 16 || y <= 7 || y >= 16
                pixels[y * size + x] = if (isBorder) red else white
            }
        }

        AppIconProcessor.cleanWhiteBackgroundPixels(pixels, size, size)

        // Outer corner & outer white card pixels must be transparent (alpha == 0)
        assertEquals(0, (pixels[0] ushr 24) and 0xFF)
        assertEquals(0, (pixels[3 * size + 3] ushr 24) and 0xFF)
        assertEquals(0, (pixels[5 * size + 12] ushr 24) and 0xFF)

        // Enclosed interior white pixel at center (12, 12) must stay opaque white
        val centerAlpha = (pixels[12 * size + 12] ushr 24) and 0xFF
        assertEquals(255, centerAlpha)
        assertEquals(white, pixels[12 * size + 12])

        // Colored logo body pixel (6, 10) must stay colored
        assertTrue(((pixels[10 * size + 6] ushr 24) and 0xFF) > 150)
    }

    @Test
    fun cleanWhiteBackgroundPixels_preservesAllWhiteMonochromeGlyph() {
        val size = 24
        val white = 0xFFFFFFFF.toInt()
        val pixels = IntArray(size * size) { 0 }

        for (y in 8..15) {
            for (x in 8..15) {
                pixels[y * size + x] = white
            }
        }

        AppIconProcessor.cleanWhiteBackgroundPixels(pixels, size, size)

        // Pure white glyph on transparent canvas must not be erased
        assertEquals(white, pixels[12 * size + 12])
    }
}
