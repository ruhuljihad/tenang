package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InstalledAppsRepository
import com.example.data.LauncherPreferencesRepository
import com.example.model.AppEntry
import com.example.model.LauncherPreferences
import com.example.model.LauncherScreenMode
import com.example.model.LauncherTab
import com.example.model.WallpaperPreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class LauncherUiState(
    val isLoading: Boolean = true,
    val allApps: List<AppEntry> = emptyList(),
    val visibleApps: List<AppEntry> = emptyList(),
    val hiddenApps: List<AppEntry> = emptyList(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val screenMode: LauncherScreenMode = LauncherScreenMode.HomeTabs,
    val activeTabIndex: Int = 0,
    val searchQuery: String = "",
    val launchingApp: AppEntry? = null,
    val returnPulseKey: Int = 0,
    val tabAppsMap: Map<String, List<AppEntry>> = emptyMap()
) {
    val tabs: List<LauncherTab>
        get() = preferences.tabs

    val activeTab: LauncherTab?
        get() = tabs.getOrNull(activeTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)))

    fun appsForTab(tab: LauncherTab): List<AppEntry> =
        tabAppsMap[tab.id] ?: emptyList()

    val filteredSearchApps: List<AppEntry>
        get() {
            val q = searchQuery.trim().lowercase()
            return if (q.isEmpty()) visibleApps
            else visibleApps.filter { it.label.lowercase().contains(q) }
        }
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appsRepository = InstalledAppsRepository(application)
    private val prefsRepository = LauncherPreferencesRepository(application)

    private val _installedApps = MutableStateFlow<List<AppEntry>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    private val _screenMode = MutableStateFlow<LauncherScreenMode>(LauncherScreenMode.HomeTabs)
    private val _activeTabIndex = MutableStateFlow(0)
    private val _searchQuery = MutableStateFlow("")
    private val _launchingApp = MutableStateFlow<AppEntry?>(null)
    private val _returnPulseKey = MutableStateFlow(0)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        refreshApps()
        observePackageUpdates()
        observeState()
    }

    private fun observePackageUpdates() {
        viewModelScope.launch {
            appsRepository.observePackageChanges().collect {
                refreshApps()
            }
        }
    }

    private fun observeState() {
        viewModelScope.launch {
            combine(
                _isLoading,
                _installedApps,
                prefsRepository.preferencesFlow,
                _screenMode,
                _activeTabIndex
            ) { loading, apps, prefs, mode, tabIdx ->
                Triple(loading to apps, prefs to mode, tabIdx)
            }.combine(
                combine(_searchQuery, _launchingApp, _returnPulseKey) { q, launching, pulse ->
                    Triple(q, launching, pulse)
                }
            ) { left, right ->
                val (loading, apps) = left.first
                val (prefs, mode) = left.second
                val tabIdx = left.third
                val (query, launching, pulse) = right

                val visible = apps.filterNot { it.packageName in prefs.hiddenPackages }
                val hidden = apps.filter { it.packageName in prefs.hiddenPackages }
                val visibleByPkg = visible.associateBy { it.packageName }
                val computedTabAppsMap = prefs.tabs.associate { tab ->
                    tab.id to tab.packageNames.mapNotNull { visibleByPkg[it] }
                }
                val safeTabIndex = tabIdx.coerceIn(0, (prefs.tabs.size - 1).coerceAtLeast(0))

                LauncherUiState(
                    isLoading = loading,
                    allApps = apps,
                    visibleApps = visible,
                    hiddenApps = hidden,
                    preferences = prefs,
                    screenMode = mode,
                    activeTabIndex = safeTabIndex,
                    searchQuery = query,
                    launchingApp = launching,
                    returnPulseKey = pulse,
                    tabAppsMap = computedTabAppsMap
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            val loaded = appsRepository.loadLaunchableApps()
            _installedApps.value = loaded
            _isLoading.value = false

            val (favs, work) = InstalledAppsRepository.suggestDefaultTabPackages(loaded)
            prefsRepository.initializeDefaultTabsIfNeeded(
                favoritPackages = favs,
                workPackages = work
            )
        }
    }

    fun selectTab(index: Int) {
        val count = _uiState.value.tabs.size
        if (count == 0) return
        _activeTabIndex.value = index.coerceIn(0, count - 1)
        _screenMode.value = LauncherScreenMode.HomeTabs
    }

    fun openAlphabetIndex(letter: Char? = null) {
        _screenMode.value = LauncherScreenMode.AlphabetIndex(activeLetter = letter)
    }

    fun returnToHomeTabs() {
        _searchQuery.value = ""
        _screenMode.value = LauncherScreenMode.HomeTabs
    }

    fun openSearch() {
        _searchQuery.value = ""
        _screenMode.value = LauncherScreenMode.Search
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun launchApp(context: Context, app: AppEntry) {
        if (_launchingApp.value != null) return
        _launchingApp.value = app
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        val options = ActivityOptionsCompat.makeCustomAnimation(
            context,
            android.R.anim.fade_in,
            android.R.anim.fade_out
        )
        runCatching {
            context.startActivity(intent, options.toBundle())
        }
        viewModelScope.launch {
            delay(180)
            _launchingApp.value = null
        }
    }

    fun onLauncherResumed() {
        _launchingApp.value = null
        _returnPulseKey.update { it + 1 }
    }

    fun openAppInfo(context: Context, app: AppEntry) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun uninstallApp(context: Context, app: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openDefaultLauncherSettings(context: Context) {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun addTab(title: String) {
        viewModelScope.launch { prefsRepository.addTab(title) }
    }

    fun renameTab(tabId: String, newTitle: String) {
        viewModelScope.launch { prefsRepository.renameTab(tabId, newTitle) }
    }

    fun deleteTab(tabId: String) {
        viewModelScope.launch { prefsRepository.deleteTab(tabId) }
    }

    fun toggleAppInTab(tabId: String, packageName: String) {
        viewModelScope.launch { prefsRepository.toggleAppInTab(tabId, packageName) }
    }

    fun moveAppToPosition(tabId: String, packageName: String, targetVisibleIndex: Int) {
        val visibleInTab = _uiState.value.tabAppsMap[tabId]?.map { it.packageName }
        viewModelScope.launch {
            prefsRepository.moveAppToPosition(
                tabId = tabId,
                packageName = packageName,
                targetVisibleIndex = targetVisibleIndex,
                visiblePackagesInOrder = visibleInTab
            )
        }
    }

    fun hideApp(packageName: String) {
        viewModelScope.launch { prefsRepository.hideApp(packageName) }
    }

    fun unhideApp(packageName: String) {
        viewModelScope.launch { prefsRepository.unhideApp(packageName) }
    }

    fun selectWallpaperPreset(preset: WallpaperPreset) {
        viewModelScope.launch { prefsRepository.setWallpaperPreset(preset) }
    }

    fun setCustomWallpaperUri(uri: String) {
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                Uri.parse(uri),
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        viewModelScope.launch { prefsRepository.setCustomWallpaperUri(uri) }
    }

    fun setGlassIntensity(intensity: Float) {
        viewModelScope.launch { prefsRepository.setGlassIntensity(intensity) }
    }

    fun setEyeComfortDim(dim: Float) {
        viewModelScope.launch { prefsRepository.setEyeComfortDim(dim) }
    }

    fun setMonochromeGlassIcons(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setMonochromeGlassIcons(enabled) }
    }

    fun setUse24HourClock(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setUse24HourClock(enabled) }
    }
}
