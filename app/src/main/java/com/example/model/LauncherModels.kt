package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.example.R

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?,
    val monochromeIcon: ImageBitmap? = null,
    val indexChar: Char,
    val isSystemApp: Boolean
)

@Immutable
data class LauncherTab(
    val id: String,
    val title: String,
    val packageNames: List<String>
)

enum class WallpaperPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    @param:DrawableRes val drawableRes: Int?,
    val tintAccent: Color
) {
    COBALT_WAVE(
        id = "cobalt_wave",
        title = "Ombak Kobalt",
        subtitle = "Biru tenang & jernih",
        drawableRes = R.drawable.img_wallpaper_cobalt_wave,
        tintAccent = Color(0xFF9FB4FF)
    ),
    MIST_SAGE(
        id = "mist_sage",
        title = "Kabut Sage",
        subtitle = "Hijau lembut peneduh mata",
        drawableRes = R.drawable.img_wallpaper_mist_sage,
        tintAccent = Color(0xFFAAD1C0)
    ),
    TWILIGHT_SILK(
        id = "twilight_silk",
        title = "Senja Sutera",
        subtitle = "Hangat & rendah cahaya biru",
        drawableRes = R.drawable.img_wallpaper_twilight_silk,
        tintAccent = Color(0xFFD5B7E3)
    ),
    CUSTOM(
        id = "custom",
        title = "Foto Sendiri",
        subtitle = "Dari galeri perangkat",
        drawableRes = null,
        tintAccent = Color(0xFFC5CEF8)
    );

    companion object {
        fun fromId(id: String?): WallpaperPreset =
            entries.firstOrNull { it.id == id } ?: COBALT_WAVE
    }
}

@Immutable
data class LauncherPreferences(
    val tabs: List<LauncherTab> = defaultTabs(),
    val hiddenPackages: Set<String> = emptySet(),
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.COBALT_WAVE,
    val customWallpaperUri: String? = null,
    val glassIntensity: Float = 0.72f,
    val eyeComfortDim: Float = 0.14f,
    val monochromeGlassIcons: Boolean = true,
    val use24HourClock: Boolean = true,
    val hasInitializedDefaults: Boolean = false
)

fun defaultTabs(): List<LauncherTab> = listOf(
    LauncherTab(id = "favorit", title = "Favorit", packageNames = emptyList()),
    LauncherTab(id = "kerjaan", title = "Kerjaan", packageNames = emptyList())
)

sealed interface LauncherScreenMode {
    data object HomeTabs : LauncherScreenMode
    data class AlphabetIndex(val activeLetter: Char? = null) : LauncherScreenMode
    data object Search : LauncherScreenMode
}
