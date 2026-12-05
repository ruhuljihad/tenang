package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.model.AppEntry
import com.example.model.LauncherPreferences
import com.example.model.LauncherTab
import com.example.model.WallpaperPreset
import com.example.ui.components.FrostyPopupSurface
import com.example.ui.components.LiquidGlassAppIcon
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DeepIndigoBase
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SoftPeriwinkle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppContextModal(
    app: AppEntry,
    activeTab: LauncherTab?,
    activeTabApps: List<AppEntry>,
    tabs: List<LauncherTab>,
    preferences: LauncherPreferences,
    onToggleAppInTab: (tabId: String, packageName: String) -> Unit,
    onMoveAppToPosition: (tabId: String, packageName: String, targetVisibleIndex: Int) -> Unit,
    onOpenAppInfo: (AppEntry) -> Unit,
    onHideApp: (AppEntry) -> Unit,
    onUninstallApp: (AppEntry) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val favoritTab = remember(tabs) {
        tabs.firstOrNull { it.id == "favorit" || it.title.equals("Favorit", ignoreCase = true) }
    }
    val currentVisibleIdx = remember(activeTabApps, app.packageName) {
        activeTabApps.indexOfFirst { it.packageName == app.packageName }
    }
    val isInActiveTab = activeTab != null && currentVisibleIdx >= 0
    val isInFavorit = favoritTab != null && app.packageName in favoritTab.packageNames

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F24).copy(alpha = 0.66f))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        FrostyPopupSurface(
            shape = RoundedCornerShape(30.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .testTag("app_context_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LiquidGlassAppIcon(
                        app = app,
                        monochromeGlass = preferences.monochromeGlassIcons,
                        glassIntensity = preferences.glassIntensity,
                        size = 48.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = GlassTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = 12.sp,
                            color = GlassTextSecondary.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_context_modal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = GlassTextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Position reordering controls + Remove button when inside an active tab (e.g. Favorit)
                if (activeTab != null && isInActiveTab) {
                    if (activeTabApps.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${stringResource(R.string.order_in_tab, activeTab.title)} • #${currentVisibleIdx + 1}",
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = GlassTextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                enabled = currentVisibleIdx > 0,
                                onClick = {
                                    onMoveAppToPosition(activeTab.id, app.packageName, currentVisibleIdx - 1)
                                },
                                modifier = Modifier.testTag("move_app_up_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = stringResource(R.string.move_up),
                                    tint = if (currentVisibleIdx > 0) GlassTextPrimary else GlassTextSecondary.copy(alpha = 0.35f)
                                )
                            }
                            IconButton(
                                enabled = currentVisibleIdx < activeTabApps.lastIndex,
                                onClick = {
                                    onMoveAppToPosition(activeTab.id, app.packageName, currentVisibleIdx + 1)
                                },
                                modifier = Modifier.testTag("move_app_down_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.move_down),
                                    tint = if (currentVisibleIdx < activeTabApps.lastIndex) GlassTextPrimary else GlassTextSecondary.copy(alpha = 0.35f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (posIdx in activeTabApps.indices) {
                                val isCurrentPos = posIdx == currentVisibleIdx
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(
                                            if (isCurrentPos) SoftPeriwinkle
                                            else Color.White.copy(alpha = 0.14f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isCurrentPos) Color.White else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            if (!isCurrentPos) {
                                                onMoveAppToPosition(activeTab.id, app.packageName, posIdx)
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("position_pill_${posIdx + 1}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${posIdx + 1}",
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isCurrentPos) DarkInk else GlassTextPrimary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    ContextActionRow(
                        icon = Icons.Rounded.BookmarkRemove,
                        label = stringResource(R.string.remove_from_named_tab, activeTab.title),
                        tint = Color(0xFFFFC7B8),
                        onClick = {
                            onToggleAppInTab(activeTab.id, app.packageName)
                            onDismiss()
                        },
                        modifier = Modifier
                            .background(Color(0xFFFFB4AB).copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .testTag("remove_from_active_tab_button")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                } else if (favoritTab != null) {
                    ContextActionRow(
                        icon = if (isInFavorit) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        label = if (isInFavorit) {
                            stringResource(R.string.remove_from_named_tab, favoritTab.title)
                        } else {
                            stringResource(R.string.add_to_favorites)
                        },
                        tint = if (isInFavorit) Color(0xFFFFC7B8) else SoftPeriwinkle,
                        onClick = {
                            onToggleAppInTab(favoritTab.id, app.packageName)
                            onDismiss()
                        },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                            .testTag("toggle_favorite_quick_button")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Text(
                    text = stringResource(R.string.add_to_tab),
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = GlassTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEach { tab ->
                        val isAssigned = app.packageName in tab.packageNames
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isAssigned) SoftPeriwinkle
                                    else Color.White.copy(alpha = 0.14f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isAssigned) Color.White else Color.White.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { onToggleAppInTab(tab.id, app.packageName) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("context_toggle_tab_${tab.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isAssigned) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = DarkInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = tab.title,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (isAssigned) DarkInk else GlassTextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(10.dp))

                ContextActionRow(
                    icon = Icons.Rounded.Info,
                    label = stringResource(R.string.app_info),
                    onClick = {
                        onOpenAppInfo(app)
                        onDismiss()
                    }
                )
                ContextActionRow(
                    icon = Icons.Rounded.VisibilityOff,
                    label = stringResource(R.string.hide_app),
                    onClick = {
                        onHideApp(app)
                        onDismiss()
                    }
                )
                if (!app.isSystemApp) {
                    ContextActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.uninstall_app),
                        tint = Color(0xFFFFB4AB),
                        onClick = {
                            onUninstallApp(app)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = GlassTextPrimary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = tint
        )
    }
}

@Composable
fun TabAppsPickerModal(
    tab: LauncherTab,
    allVisibleApps: List<AppEntry>,
    preferences: LauncherPreferences,
    onToggleAppInTab: (tabId: String, packageName: String) -> Unit,
    onMoveAppToPosition: (tabId: String, packageName: String, targetVisibleIndex: Int) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    var filterQuery by remember { mutableStateOf("") }

    val orderedAssignedApps = remember(tab.packageNames, allVisibleApps) {
        val byPkg = allVisibleApps.associateBy { it.packageName }
        tab.packageNames.mapNotNull { byPkg[it] }
    }
    val unassignedApps = remember(tab.packageNames, allVisibleApps, filterQuery) {
        val assignedSet = tab.packageNames.toSet()
        val q = filterQuery.trim().lowercase()
        allVisibleApps.filter { app ->
            app.packageName !in assignedSet &&
                (q.isEmpty() || app.label.lowercase().contains(q))
        }
    }
    val filteredAssignedApps = remember(orderedAssignedApps, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) orderedAssignedApps
        else orderedAssignedApps.filter { it.label.lowercase().contains(q) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F24).copy(alpha = 0.68f))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        FrostyPopupSurface(
            shape = RoundedCornerShape(30.dp),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .clickable(enabled = false) {}
                .testTag("tab_apps_picker_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(R.string.add_apps_to_tab)} • ${tab.title}",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = GlassTextPrimary
                        )
                        Text(
                            text = "${orderedAssignedApps.size} aplikasi • Atur urutan atau centang",
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = 13.sp,
                            color = GlassTextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.done),
                            tint = SoftPeriwinkle
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_apps_hint),
                            color = GlassTextSecondary.copy(alpha = 0.7f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = GlassTextSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GlassTextPrimary,
                        unfocusedTextColor = GlassTextPrimary,
                        focusedBorderColor = SoftPeriwinkle,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedContainerColor = Color.White.copy(alpha = 0.08f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.06f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (filteredAssignedApps.isNotEmpty()) {
                        item(key = "section_assigned") {
                            Text(
                                text = stringResource(R.string.selected_apps_order),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = SoftPeriwinkle,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                            )
                        }

                        items(
                            items = filteredAssignedApps,
                            key = { "assigned_${it.packageName}_${it.activityName}" }
                        ) { app ->
                            val idxInTab = orderedAssignedApps.indexOfFirst { it.packageName == app.packageName }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.07f))
                                    .clickable { onToggleAppInTab(tab.id, app.packageName) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idxInTab + 1}",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = SoftPeriwinkle,
                                    modifier = Modifier.width(24.dp)
                                )
                                LiquidGlassAppIcon(
                                    app = app,
                                    monochromeGlass = preferences.monochromeGlassIcons,
                                    glassIntensity = preferences.glassIntensity,
                                    size = 38.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = app.label,
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = GlassTextPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (filterQuery.isBlank() && orderedAssignedApps.size > 1) {
                                    IconButton(
                                        enabled = idxInTab > 0,
                                        onClick = {
                                            onMoveAppToPosition(tab.id, app.packageName, idxInTab - 1)
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.move_up),
                                            tint = if (idxInTab > 0) GlassTextPrimary else GlassTextSecondary.copy(alpha = 0.25f)
                                        )
                                    }
                                    IconButton(
                                        enabled = idxInTab < orderedAssignedApps.lastIndex,
                                        onClick = {
                                            onMoveAppToPosition(tab.id, app.packageName, idxInTab + 1)
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.move_down),
                                            tint = if (idxInTab < orderedAssignedApps.lastIndex) GlassTextPrimary else GlassTextSecondary.copy(alpha = 0.25f)
                                        )
                                    }
                                }
                                Checkbox(
                                    checked = true,
                                    onCheckedChange = { onToggleAppInTab(tab.id, app.packageName) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = SoftPeriwinkle,
                                        checkmarkColor = DarkInk,
                                        uncheckedColor = GlassTextSecondary
                                    )
                                )
                            }
                        }
                    }

                    if (unassignedApps.isNotEmpty()) {
                        item(key = "section_available") {
                            Text(
                                text = stringResource(R.string.available_apps_label),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = GlassTextSecondary,
                                modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)
                            )
                        }

                        items(
                            items = unassignedApps,
                            key = { "unassigned_${it.packageName}_${it.activityName}" }
                        ) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onToggleAppInTab(tab.id, app.packageName) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassAppIcon(
                                    app = app,
                                    monochromeGlass = preferences.monochromeGlassIcons,
                                    glassIntensity = preferences.glassIntensity,
                                    size = 38.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.label,
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = GlassTextPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Checkbox(
                                    checked = false,
                                    onCheckedChange = { onToggleAppInTab(tab.id, app.packageName) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = SoftPeriwinkle,
                                        checkmarkColor = DarkInk,
                                        uncheckedColor = GlassTextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsModal(
    preferences: LauncherPreferences,
    hiddenApps: List<AppEntry>,
    onSelectWallpaper: (WallpaperPreset) -> Unit,
    onCustomWallpaperPicked: (Uri) -> Unit,
    onGlassIntensityChange: (Float) -> Unit,
    onEyeComfortDimChange: (Float) -> Unit,
    onMonochromeIconsChange: (Boolean) -> Unit,
    onUse24HourClockChange: (Boolean) -> Unit,
    onAddTab: (String) -> Unit,
    onRenameTab: (String, String) -> Unit,
    onDeleteTab: (String) -> Unit,
    onOpenTabAppPicker: (LauncherTab) -> Unit,
    onUnhideApp: (String) -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCustomWallpaperPicked(uri)
        }
    }

    var newTabName by remember { mutableStateOf("") }
    var editingTabId by remember { mutableStateOf<String?>(null) }
    var editingTabTitle by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F24).copy(alpha = 0.70f))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        FrostyPopupSurface(
            shape = RoundedCornerShape(30.dp),
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .clickable(enabled = false) {}
                .testTag("settings_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = GlassTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = GlassTextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Wallpaper section
                Text(
                    text = stringResource(R.string.wallpaper_section),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = GlassTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val presets = listOf(
                        WallpaperPreset.COBALT_WAVE,
                        WallpaperPreset.MIST_SAGE,
                        WallpaperPreset.TWILIGHT_SILK
                    )
                    presets.forEach { preset ->
                        val isSelected = preferences.wallpaperPreset == preset
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(104.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSelectWallpaper(preset) }
                                .padding(4.dp)
                                .testTag("wallpaper_preset_${preset.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 96.dp, height = 148.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                            ) {
                                preset.drawableRes?.let { resId ->
                                    Image(
                                        painter = painterResource(id = resId),
                                        contentDescription = preset.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = DarkInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = preset.title,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = GlassTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Custom gallery wallpaper picker tile
                    val isCustomSelected = preferences.wallpaperPreset == WallpaperPreset.CUSTOM &&
                        !preferences.customWallpaperUri.isNullOrBlank()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(104.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(4.dp)
                            .testTag("pick_gallery_wallpaper_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 96.dp, height = 148.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(
                                    width = if (isCustomSelected) 2.5.dp else 1.dp,
                                    color = if (isCustomSelected) Color.White else Color.White.copy(alpha = 0.30f),
                                    shape = RoundedCornerShape(18.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCustomSelected && preferences.customWallpaperUri != null) {
                                Image(
                                    painter = rememberAsyncImagePainter(preferences.customWallpaperUri),
                                    contentDescription = stringResource(R.string.choose_gallery_wallpaper),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = stringResource(R.string.choose_gallery_wallpaper),
                                    tint = GlassTextPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.choose_gallery_wallpaper),
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = GlassTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(16.dp))

                // Liquid Glass & Eye Comfort controls
                Text(
                    text = "${stringResource(R.string.glass_intensity_label)} (${(preferences.glassIntensity * 100).toInt()}%)",
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = GlassTextPrimary
                )
                Slider(
                    value = preferences.glassIntensity,
                    onValueChange = onGlassIntensityChange,
                    valueRange = 0.30f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = SoftPeriwinkle,
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${stringResource(R.string.eye_comfort_dim_label)} (${(preferences.eyeComfortDim * 100).toInt()}%)",
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = GlassTextPrimary
                )
                Slider(
                    value = preferences.eyeComfortDim,
                    onValueChange = onEyeComfortDimChange,
                    valueRange = 0.0f..0.60f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = SoftPeriwinkle,
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingsSwitchRow(
                    title = stringResource(R.string.monochrome_icons_label),
                    checked = preferences.monochromeGlassIcons,
                    onCheckedChange = onMonochromeIconsChange
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.clock_24h_label),
                    checked = preferences.use24HourClock,
                    onCheckedChange = onUse24HourClockChange
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(16.dp))

                // Manage Home Tabs
                Text(
                    text = stringResource(R.string.manage_tabs_label),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = GlassTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                preferences.tabs.forEach { tab ->
                    if (editingTabId == tab.id) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            OutlinedTextField(
                                value = editingTabTitle,
                                onValueChange = { editingTabTitle = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = GlassTextPrimary,
                                    unfocusedTextColor = GlassTextPrimary,
                                    focusedBorderColor = SoftPeriwinkle,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                                )
                            )
                            IconButton(onClick = {
                                onRenameTab(tab.id, editingTabTitle)
                                editingTabId = null
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.done),
                                    tint = SoftPeriwinkle
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenTabAppPicker(tab) }
                            ) {
                                Text(
                                    text = tab.title,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = GlassTextPrimary
                                )
                                Text(
                                    text = "${tab.packageNames.size} aplikasi • Ketuk untuk atur",
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 12.sp,
                                    color = GlassTextSecondary.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(onClick = {
                                editingTabId = tab.id
                                editingTabTitle = tab.title
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Ubah nama tab",
                                    tint = GlassTextSecondary
                                )
                            }
                            if (preferences.tabs.size > 1) {
                                IconButton(onClick = { onDeleteTab(tab.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus tab",
                                        tint = Color(0xFFFFB4AB)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newTabName,
                        onValueChange = { newTabName = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.new_tab_hint),
                                fontSize = 13.sp,
                                color = GlassTextSecondary.copy(alpha = 0.65f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = GlassTextPrimary,
                            unfocusedTextColor = GlassTextPrimary,
                            focusedBorderColor = SoftPeriwinkle,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_tab_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SoftPeriwinkle)
                            .clickable {
                                if (newTabName.isNotBlank()) {
                                    onAddTab(newTabName)
                                    newTabName = ""
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("add_tab_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.add_tab),
                            tint = DarkInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.add_tab),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = DarkInk
                        )
                    }
                }

                if (hiddenApps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.unhide_apps),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = GlassTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        hiddenApps.forEach { app ->
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable { onUnhideApp(app.packageName) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = GlassTextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = app.label,
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 13.sp,
                                    color = GlassTextPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenDefaultLauncher)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("set_default_launcher_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = GlassTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.set_default_launcher),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = GlassTextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = GlassTextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DeepIndigoBase,
                checkedTrackColor = SoftPeriwinkle,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color.White.copy(alpha = 0.20f)
            )
        )
    }
}
