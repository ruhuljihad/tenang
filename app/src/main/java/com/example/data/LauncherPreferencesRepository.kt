package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LauncherPreferences
import com.example.model.LauncherTab
import com.example.model.WallpaperPreset
import com.example.model.defaultTabs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tenang_launcher_prefs"
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val TABS_JSON = stringPreferencesKey("tabs_json")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val EYE_COMFORT_DIM = floatPreferencesKey("eye_comfort_dim")
        val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val HAS_INITIALIZED = booleanPreferencesKey("has_initialized_defaults")
    }

    val preferencesFlow: Flow<LauncherPreferences> = context.launcherDataStore.data.map { prefs ->
        val tabs = decodeTabs(prefs[Keys.TABS_JSON]) ?: defaultTabs()
        LauncherPreferences(
            tabs = tabs,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            wallpaperPreset = WallpaperPreset.fromId(prefs[Keys.WALLPAPER_PRESET]),
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
            glassIntensity = prefs[Keys.GLASS_INTENSITY] ?: 0.72f,
            eyeComfortDim = prefs[Keys.EYE_COMFORT_DIM] ?: 0.14f,
            monochromeGlassIcons = prefs[Keys.MONOCHROME_ICONS] ?: true,
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: true,
            hasInitializedDefaults = prefs[Keys.HAS_INITIALIZED] ?: false
        )
    }

    suspend fun initializeDefaultTabsIfNeeded(
        favoritPackages: List<String>,
        workPackages: List<String>
    ) {
        context.launcherDataStore.edit { prefs ->
            if (prefs[Keys.HAS_INITIALIZED] == true) return@edit
            val initialTabs = listOf(
                LauncherTab(id = "favorit", title = "Favorit", packageNames = favoritPackages),
                LauncherTab(id = "kerjaan", title = "Kerjaan", packageNames = workPackages)
            )
            prefs[Keys.TABS_JSON] = encodeTabs(initialTabs)
            prefs[Keys.HAS_INITIALIZED] = true
        }
    }

    suspend fun addTab(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val current = decodeTabs(prefs[Keys.TABS_JSON]) ?: defaultTabs()
            val newTab = LauncherTab(
                id = UUID.randomUUID().toString().take(8),
                title = trimmed,
                packageNames = emptyList()
            )
            prefs[Keys.TABS_JSON] = encodeTabs(current + newTab)
            prefs[Keys.HAS_INITIALIZED] = true
        }
    }

    suspend fun renameTab(tabId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val current = decodeTabs(prefs[Keys.TABS_JSON]) ?: defaultTabs()
            val updated = current.map { tab ->
                if (tab.id == tabId) tab.copy(title = trimmed) else tab
            }
            prefs[Keys.TABS_JSON] = encodeTabs(updated)
        }
    }

    suspend fun deleteTab(tabId: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodeTabs(prefs[Keys.TABS_JSON]) ?: defaultTabs()
            if (current.size <= 1) return@edit
            val updated = current.filterNot { it.id == tabId }
            prefs[Keys.TABS_JSON] = encodeTabs(updated)
        }
    }

    suspend fun toggleAppInTab(tabId: String, packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodeTabs(prefs[Keys.TABS_JSON]) ?: defaultTabs()
            val updated = current.map { tab ->
                if (tab.id == tabId) {
                    val nextList = if (packageName in tab.packageNames) {
                        tab.packageNames - packageName
                    } else {
                        tab.packageNames + packageName
                    }
                    tab.copy(packageNames = nextList)
                } else {
                    tab
                }
            }
            prefs[Keys.TABS_JSON] = encodeTabs(updated)
            prefs[Keys.HAS_INITIALIZED] = true
        }
    }

    suspend fun moveAppToPosition(
        tabId: String,
        packageName: String,
        targetVisibleIndex: Int,
        visiblePackagesInOrder: List<String>? = null
    ) {
        context.launcherDataStore.edit { prefs ->
            val current = decodeTabs(prefs[Keys.TABS_JSON]) ?: defaultTabs()
            val updated = current.map { tab ->
                if (tab.id == tabId) {
                    val reordered = reorderTabPackages(
                        currentPackages = tab.packageNames,
                        packageName = packageName,
                        targetVisibleIndex = targetVisibleIndex,
                        visiblePackagesInOrder = visiblePackagesInOrder
                    )
                    tab.copy(packageNames = reordered)
                } else {
                    tab
                }
            }
            prefs[Keys.TABS_JSON] = encodeTabs(updated)
            prefs[Keys.HAS_INITIALIZED] = true
        }
    }

    suspend fun hideApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val currentHidden = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()
            prefs[Keys.HIDDEN_PACKAGES] = currentHidden + packageName
            val currentTabs = decodeTabs(prefs[Keys.TABS_JSON]) ?: defaultTabs()
            val cleanedTabs = currentTabs.map { tab ->
                tab.copy(packageNames = tab.packageNames.filterNot { it == packageName })
            }
            prefs[Keys.TABS_JSON] = encodeTabs(cleanedTabs)
        }
    }

    suspend fun unhideApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val currentHidden = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()
            prefs[Keys.HIDDEN_PACKAGES] = currentHidden - packageName
        }
    }

    suspend fun setWallpaperPreset(preset: WallpaperPreset) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.WALLPAPER_PRESET] = preset.id
        }
    }

    suspend fun setCustomWallpaperUri(uri: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_WALLPAPER_URI] = uri
            prefs[Keys.WALLPAPER_PRESET] = WallpaperPreset.CUSTOM.id
        }
    }

    suspend fun setGlassIntensity(intensity: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.GLASS_INTENSITY] = intensity.coerceIn(0.3f, 1.0f)
        }
    }

    suspend fun setEyeComfortDim(dim: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.EYE_COMFORT_DIM] = dim.coerceIn(0.0f, 0.65f)
        }
    }

    suspend fun setMonochromeGlassIcons(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.MONOCHROME_ICONS] = enabled
        }
    }

    suspend fun setUse24HourClock(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.USE_24H_CLOCK] = enabled
        }
    }

    companion object {
        fun reorderTabPackages(
            currentPackages: List<String>,
            packageName: String,
            targetVisibleIndex: Int,
            visiblePackagesInOrder: List<String>? = null
        ): List<String> {
            val baseVisible = (visiblePackagesInOrder ?: currentPackages).toMutableList()
            if (packageName !in baseVisible) {
                if (packageName !in currentPackages) return currentPackages
                baseVisible.add(packageName)
            }
            baseVisible.remove(packageName)
            val clampedIdx = targetVisibleIndex.coerceIn(0, baseVisible.size)
            baseVisible.add(clampedIdx, packageName)
            val hiddenOrMissing = currentPackages.filterNot { it in baseVisible }
            return baseVisible + hiddenOrMissing
        }

        fun encodeTabs(tabs: List<LauncherTab>): String {
            return tabs.joinToString(separator = "\n") { tab ->
                val idEnc = URLEncoder.encode(tab.id, "UTF-8")
                val titleEnc = URLEncoder.encode(tab.title, "UTF-8")
                val pkgsEnc = tab.packageNames.joinToString(",") {
                    URLEncoder.encode(it, "UTF-8")
                }
                "$idEnc|$titleEnc|$pkgsEnc"
            }
        }

        fun decodeTabs(encoded: String?): List<LauncherTab>? {
            if (encoded.isNullOrBlank()) return null
            return runCatching {
                encoded.lineSequence()
                    .filter { it.isNotBlank() }
                    .mapNotNull { line ->
                        val parts = line.split("|", limit = 3)
                        if (parts.size < 2) return@mapNotNull null
                        val id = URLDecoder.decode(parts[0], "UTF-8")
                        val title = URLDecoder.decode(parts[1], "UTF-8")
                        val pkgsRaw = parts.getOrNull(2).orEmpty()
                        val packages = if (pkgsRaw.isBlank()) {
                            emptyList()
                        } else {
                            pkgsRaw.split(",")
                                .filter { it.isNotBlank() }
                                .map { URLDecoder.decode(it, "UTF-8") }
                        }
                        LauncherTab(id = id, title = title, packageNames = packages)
                    }
                    .toList()
                    .takeIf { it.isNotEmpty() }
            }.getOrNull()
        }
    }
}
