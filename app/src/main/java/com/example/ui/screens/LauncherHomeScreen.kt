package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.R
import com.example.model.AppEntry
import com.example.model.LauncherScreenMode
import com.example.model.LauncherTab
import com.example.model.WallpaperPreset
import com.example.ui.LauncherUiState
import com.example.ui.LauncherViewModel
import com.example.ui.components.AlphabetWaveRail
import com.example.ui.components.ClockHeader
import com.example.ui.components.LauncherAppRow
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidToggleTabBar
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DeepIndigoBase
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SoftPeriwinkle
import kotlinx.coroutines.launch

@Composable
fun LauncherHomeScreen(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var contextMenuApp by remember { mutableStateOf<AppEntry?>(null) }
    var pickerTab by remember { mutableStateOf<LauncherTab?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    val tabs = uiState.tabs
    val pagerState = rememberPagerState(
        initialPage = uiState.activeTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
        pageCount = { tabs.size.coerceAtLeast(1) }
    )

    // Keep ViewModel activeTabIndex and HorizontalPager synchronized smoothly
    LaunchedEffect(pagerState.currentPage, tabs.size) {
        if (tabs.isNotEmpty() && pagerState.currentPage != uiState.activeTabIndex) {
            viewModel.selectTab(pagerState.currentPage)
        }
    }
    LaunchedEffect(uiState.activeTabIndex, tabs.size) {
        if (tabs.isNotEmpty() && uiState.activeTabIndex in tabs.indices && pagerState.currentPage != uiState.activeTabIndex) {
            pagerState.animateScrollToPage(
                page = uiState.activeTabIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    // Handle Back button cleanly from Search or AlphabetIndex
    BackHandler(enabled = uiState.screenMode !is LauncherScreenMode.HomeTabs) {
        viewModel.returnToHomeTabs()
    }

    val prefs = uiState.preferences

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepIndigoBase)
    ) {
        // 1. Static Calm Wallpaper Layer with cached eye-comfort dimmer (0 invalidations on swipe/scroll!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF070B1E).copy(alpha = 0.22f + prefs.eyeComfortDim),
                            Color(0xFF070B1E).copy(alpha = 0.14f + prefs.eyeComfortDim),
                            Color(0xFF070B1E).copy(alpha = 0.34f + prefs.eyeComfortDim)
                        )
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush)
                    }
                }
        ) {
            if (prefs.wallpaperPreset == WallpaperPreset.CUSTOM && !prefs.customWallpaperUri.isNullOrBlank()) {
                val customUri = prefs.customWallpaperUri
                val request = remember(customUri, context) {
                    ImageRequest.Builder(context)
                        .data(customUri)
                        .size(1080, 1920)
                        .crossfade(false)
                        .build()
                }
                Image(
                    painter = rememberAsyncImagePainter(request),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val drawableId = prefs.wallpaperPreset.drawableRes ?: R.drawable.img_wallpaper_cobalt_wave
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // 2. Main Distraction-Free Home Surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = { showSettings = true }
                    )
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 12.dp, bottom = 10.dp)
                ) {
                    // Top Gooey Liquid Toggle Tab Switcher (leaves far-right corner open for Settings)
                    LiquidToggleTabBar(
                        tabs = tabs,
                        selectedIndex = uiState.activeTabIndex,
                        pagerPositionProvider = {
                            if (uiState.screenMode is LauncherScreenMode.HomeTabs) {
                                pagerState.currentPage + pagerState.currentPageOffsetFraction
                            } else {
                                uiState.activeTabIndex.toFloat()
                            }
                        },
                        glassIntensity = prefs.glassIntensity,
                        onSelectTab = { index ->
                            viewModel.selectTab(index)
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = index,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        },
                        onLongPressTab = { tab -> pickerTab = tab },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 66.dp)
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Clock & Date Header
                    AnimatedVisibility(
                        visible = uiState.screenMode is LauncherScreenMode.HomeTabs,
                        enter = fadeIn(tween(140)),
                        exit = fadeOut(tween(100))
                    ) {
                        Column(modifier = Modifier.padding(start = 26.dp, end = 48.dp)) {
                            ClockHeader(
                                use24HourClock = prefs.use24HourClock,
                                modifier = Modifier.testTag("clock_header")
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }

                    // Main Content Body: HomeTabs Pager | Alphabet Index | Instant Search
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 44.dp)
                    ) {
                        if (uiState.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = SoftPeriwinkle)
                            }
                        } else {
                            AnimatedContent(
                                targetState = uiState.screenMode::class,
                                transitionSpec = {
                                    fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                                },
                                modifier = Modifier.fillMaxSize(),
                                label = "screenModeContent"
                            ) { modeClass ->
                                when (modeClass) {
                                    LauncherScreenMode.HomeTabs::class -> {
                                        HorizontalPager(
                                            state = pagerState,
                                            key = { idx -> tabs.getOrNull(idx)?.id ?: idx },
                                            modifier = Modifier.fillMaxSize(),
                                            beyondViewportPageCount = 1
                                        ) { pageIndex ->
                                            val tab = tabs.getOrNull(pageIndex)
                                            if (tab != null) {
                                                val tabApps = uiState.appsForTab(tab)
                                                TabAppListPage(
                                                    tab = tab,
                                                    apps = tabApps,
                                                    monochromeGlass = prefs.monochromeGlassIcons,
                                                    glassIntensity = prefs.glassIntensity,
                                                    onLaunchApp = { app -> viewModel.launchApp(context, app) },
                                                    onLongClickApp = { app -> contextMenuApp = app },
                                                    onManageTabApps = { pickerTab = tab }
                                                )
                                            }
                                        }
                                    }

                                    LauncherScreenMode.AlphabetIndex::class -> {
                                        val activeLetter = (uiState.screenMode as? LauncherScreenMode.AlphabetIndex)?.activeLetter
                                        AlphabetAppsListView(
                                            apps = uiState.visibleApps,
                                            activeLetter = activeLetter,
                                            monochromeGlass = prefs.monochromeGlassIcons,
                                            glassIntensity = prefs.glassIntensity,
                                            onLaunchApp = { app -> viewModel.launchApp(context, app) },
                                            onLongClickApp = { app -> contextMenuApp = app },
                                            onSwipeToTabs = { direction ->
                                                if (direction < 0 && tabs.size > 1) {
                                                    val nextIndex = (uiState.activeTabIndex + 1) % tabs.size
                                                    viewModel.selectTab(nextIndex)
                                                } else {
                                                    viewModel.returnToHomeTabs()
                                                }
                                            }
                                        )
                                    }

                                    else -> {
                                        SearchAppsView(
                                            query = uiState.searchQuery,
                                            apps = uiState.filteredSearchApps,
                                            monochromeGlass = prefs.monochromeGlassIcons,
                                            glassIntensity = prefs.glassIntensity,
                                            onQueryChange = viewModel::updateSearchQuery,
                                            onLaunchApp = { app -> viewModel.launchApp(context, app) },
                                            onLongClickApp = { app -> contextMenuApp = app },
                                            onCloseSearch = { viewModel.returnToHomeTabs() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Far Top-Right Corner Settings Button
                LiquidGlassSurface(
                    shape = CircleShape,
                    glassIntensity = prefs.glassIntensity,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 14.dp, end = 8.dp)
                        .size(48.dp)
                        .testTag("settings_button")
                ) {
                    IconButton(
                        onClick = { showSettings = true },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = GlassTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Right-Edge Vertical Liquid-Toggle A–Z Scrubber
                AlphabetWaveRail(
                    activeLetter = (uiState.screenMode as? LauncherScreenMode.AlphabetIndex)?.activeLetter,
                    isAlphabetMode = uiState.screenMode is LauncherScreenMode.AlphabetIndex,
                    isSearchMode = uiState.screenMode is LauncherScreenMode.Search,
                    glassIntensity = prefs.glassIntensity,
                    onSelectFavorites = { viewModel.returnToHomeTabs() },
                    onSelectLetter = { letter -> viewModel.openAlphabetIndex(letter) },
                    onOpenSearch = { viewModel.openSearch() },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = 72.dp, bottom = 12.dp, end = 4.dp)
                )
            }
        }

        // 3. Frosty Pop-up Modals
        contextMenuApp?.let { app ->
            val currentActiveTab = if (uiState.screenMode is LauncherScreenMode.HomeTabs) {
                uiState.activeTab
            } else {
                null
            }
            val activeTabApps = if (currentActiveTab != null) {
                uiState.appsForTab(currentActiveTab)
            } else {
                emptyList()
            }
            AppContextModal(
                app = app,
                activeTab = currentActiveTab,
                activeTabApps = activeTabApps,
                tabs = tabs,
                preferences = prefs,
                onToggleAppInTab = viewModel::toggleAppInTab,
                onMoveAppToPosition = viewModel::moveAppToPosition,
                onOpenAppInfo = { viewModel.openAppInfo(context, it) },
                onHideApp = { viewModel.hideApp(it.packageName) },
                onUninstallApp = { viewModel.uninstallApp(context, it) },
                onDismiss = { contextMenuApp = null }
            )
        }

        pickerTab?.let { tab ->
            val freshTab = tabs.firstOrNull { it.id == tab.id } ?: tab
            TabAppsPickerModal(
                tab = freshTab,
                allVisibleApps = uiState.visibleApps,
                preferences = prefs,
                onToggleAppInTab = viewModel::toggleAppInTab,
                onMoveAppToPosition = viewModel::moveAppToPosition,
                onDismiss = { pickerTab = null }
            )
        }

        if (showSettings) {
            SettingsModal(
                preferences = prefs,
                hiddenApps = uiState.hiddenApps,
                onSelectWallpaper = viewModel::selectWallpaperPreset,
                onCustomWallpaperPicked = { uri -> viewModel.setCustomWallpaperUri(uri.toString()) },
                onGlassIntensityChange = viewModel::setGlassIntensity,
                onEyeComfortDimChange = viewModel::setEyeComfortDim,
                onMonochromeIconsChange = viewModel::setMonochromeGlassIcons,
                onUse24HourClockChange = viewModel::setUse24HourClock,
                onAddTab = viewModel::addTab,
                onRenameTab = viewModel::renameTab,
                onDeleteTab = viewModel::deleteTab,
                onOpenTabAppPicker = { tab ->
                    showSettings = false
                    pickerTab = tab
                },
                onUnhideApp = viewModel::unhideApp,
                onOpenDefaultLauncher = { viewModel.openDefaultLauncherSettings(context) },
                onDismiss = { showSettings = false }
            )
        }
    }
}

@Composable
private fun TabAppListPage(
    tab: LauncherTab,
    apps: List<AppEntry>,
    monochromeGlass: Boolean,
    glassIntensity: Float,
    onLaunchApp: (AppEntry) -> Unit,
    onLongClickApp: (AppEntry) -> Unit,
    onManageTabApps: () -> Unit
) {
    if (apps.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                glassIntensity = glassIntensity,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = stringResource(R.string.no_apps_in_tab),
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 14.sp,
                        color = GlassTextSecondary,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SoftPeriwinkle)
                            .clickable(onClick = onManageTabApps)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = DarkInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.add_apps_to_tab),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = DarkInk
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tab_app_list_${tab.id}"),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = apps,
                key = { "${tab.id}_${it.packageName}_${it.activityName}" },
                contentType = { "app_row" }
            ) { app ->
                LauncherAppRow(
                    app = app,
                    monochromeGlass = monochromeGlass,
                    glassIntensity = glassIntensity,
                    onClick = { onLaunchApp(app) },
                    onLongClick = { onLongClickApp(app) },
                    modifier = Modifier.testTag("app_row_${app.packageName}")
                )
            }
        }
    }
}

@Composable
private fun AlphabetAppsListView(
    apps: List<AppEntry>,
    activeLetter: Char?,
    monochromeGlass: Boolean,
    glassIntensity: Float,
    onLaunchApp: (AppEntry) -> Unit,
    onLongClickApp: (AppEntry) -> Unit,
    onSwipeToTabs: (direction: Int) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 72.dp.toPx() } }
    val dragX = remember { Animatable(0f) }

    val groupedListItems = remember(apps) {
        buildList<Pair<Char?, AppEntry?>> {
            var currentHeader: Char? = null
            for (app in apps) {
                if (app.indexChar != currentHeader) {
                    currentHeader = app.indexChar
                    add(currentHeader to null)
                }
                add(null to app)
            }
        }
    }

    LaunchedEffect(activeLetter, groupedListItems) {
        if (activeLetter != null) {
            val targetIndex = groupedListItems.indexOfFirst { (header, _) ->
                header == activeLetter
            }.takeIf { it >= 0 } ?: groupedListItems.indexOfFirst { (header, _) ->
                header != null && header >= activeLetter
            }
            if (targetIndex >= 0) {
                listState.scrollToItem(targetIndex)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = dragX.value
                alpha = 1f - (abs(dragX.value) / (swipeThresholdPx * 4f)).coerceIn(0f, 0.65f)
            }
            .pointerInput(swipeThresholdPx) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            dragX.snapTo(dragX.value + dragAmount)
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            val current = dragX.value
                            if (abs(current) >= swipeThresholdPx) {
                                val direction = if (current > 0f) 1 else -1
                                dragX.animateTo(
                                    targetValue = direction * swipeThresholdPx * 3.5f,
                                    animationSpec = tween(durationMillis = 120)
                                )
                                onSwipeToTabs(direction)
                            } else {
                                dragX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                        }
                    }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = activeLetter?.toString() ?: stringResource(R.string.all_apps_title),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = GlassTextPrimary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(
                items = groupedListItems,
                key = { (header, app) ->
                    if (header != null) "header_$header"
                    else "${app?.packageName}/${app?.activityName}"
                },
                contentType = { (header, _) -> if (header != null) "header" else "app_row" }
            ) { (header, app) ->
                if (header != null) {
                    Text(
                        text = header.toString(),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = SoftPeriwinkle,
                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 2.dp)
                    )
                } else if (app != null) {
                    LauncherAppRow(
                        app = app,
                        monochromeGlass = monochromeGlass,
                        glassIntensity = glassIntensity,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongClickApp(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchAppsView(
    query: String,
    apps: List<AppEntry>,
    monochromeGlass: Boolean,
    glassIntensity: Float,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongClickApp: (AppEntry) -> Unit,
    onCloseSearch: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(22.dp),
            glassIntensity = (glassIntensity + 0.14f).coerceAtMost(1f),
            isElevated = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_apps_hint),
                        color = GlassTextSecondary.copy(alpha = 0.72f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = GlassTextPrimary
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (query.isNotEmpty()) onQueryChange("") else onCloseSearch()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = GlassTextPrimary
                        )
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = GlassTextPrimary,
                    unfocusedTextColor = GlassTextPrimary,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("search_input")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 36.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tidak ada aplikasi yang cocok",
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 15.sp,
                    color = GlassTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = apps,
                    key = { "search_${it.packageName}_${it.activityName}" },
                    contentType = { "app_row" }
                ) { app ->
                    LauncherAppRow(
                        app = app,
                        monochromeGlass = monochromeGlass,
                        glassIntensity = glassIntensity,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongClickApp(app) }
                    )
                }
            }
        }
    }
}
