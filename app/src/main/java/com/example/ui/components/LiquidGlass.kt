package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppEntry
import com.example.model.LauncherTab
import com.example.ui.theme.DarkInk
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val IconContrastRimBrush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.82f),
        Color(0xFF8CA4F8).copy(alpha = 0.36f),
        Color.White.copy(alpha = 0.56f)
    )
)

private val IconOuterContrastStroke = Color(0xFF060B22).copy(alpha = 0.24f)

private val FrostyPopupBgBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF232D58).copy(alpha = 0.94f),
        Color(0xFF171E3E).copy(alpha = 0.96f)
    ),
    start = Offset.Zero,
    end = Offset(700f, 900f)
)

private val FrostyPopupSheenBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.18f),
        Color.White.copy(alpha = 0.04f),
        Color.Transparent
    )
)

private val FrostyPopupBorderBrush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.62f),
        Color.White.copy(alpha = 0.18f),
        Color.White.copy(alpha = 0.34f)
    ),
    start = Offset.Zero,
    end = Offset(550f, 650f)
)

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    glassIntensity: Float = 0.72f,
    isElevated: Boolean = false,
    tintColor: Color = Color.White,
    content: @Composable BoxScope.() -> Unit
) {
    val fillBrush = remember(glassIntensity, isElevated, tintColor) {
        val baseAlpha = if (isElevated) {
            (0.22f + 0.16f * glassIntensity).coerceIn(0.16f, 0.44f)
        } else {
            (0.09f + 0.14f * glassIntensity).coerceIn(0.07f, 0.28f)
        }
        Brush.linearGradient(
            colors = listOf(
                tintColor.copy(alpha = baseAlpha * 1.28f),
                tintColor.copy(alpha = baseAlpha * 0.76f),
                tintColor.copy(alpha = baseAlpha * 0.94f)
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )
    }

    val rimBrush = remember(glassIntensity) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.55f * glassIntensity).coerceIn(0.18f, 0.65f)),
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.26f)
            ),
            start = Offset.Zero,
            end = Offset(450f, 450f)
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = rimBrush, shape = shape),
        content = content
    )
}

@Composable
fun FrostyPopupSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(30.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(FrostyPopupBgBrush)
            .background(FrostyPopupSheenBrush)
            .border(width = 1.2.dp, brush = FrostyPopupBorderBrush, shape = shape),
        content = content
    )
}

/**
 * Liquid-Toggle inspired gooey frosted glass tab switcher.
 * Supports tap, horizontal drag across the track, and live pager swipe sync with elastic droplet stretch.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidToggleTabBar(
    tabs: List<LauncherTab>,
    selectedIndex: Int,
    pagerPositionProvider: () -> Float,
    glassIntensity: Float,
    onSelectTab: (Int) -> Unit,
    onLongPressTab: (LauncherTab) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    val lensShader = rememberLiquidLensShader()
    val trackShape = remember { RoundedCornerShape(26.dp) }
    var trackWidthPx by remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var lastHapticIndex by remember { mutableIntStateOf(selectedIndex) }

    val dragProgress by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquidToggleDrag"
    )

    val isSwipingTabs by remember(selectedIndex) {
        androidx.compose.runtime.derivedStateOf {
            abs(pagerPositionProvider() - selectedIndex.toFloat()) > 0.06f
        }
    }
    val isBubbleClearGlass = isDragging || isSwipingTabs

    val trackBgBrush = remember(glassIntensity) {
        val alpha = (0.14f + 0.12f * glassIntensity).coerceIn(0.10f, 0.30f)
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.85f),
                Color.White.copy(alpha = alpha * 1.20f)
            )
        )
    }

    val trackRimBrush = remember(glassIntensity) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.52f * glassIntensity).coerceIn(0.22f, 0.65f)),
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.32f)
            )
        )
    }

    val tabCount = tabs.size.coerceAtLeast(1)
    val overhangX = 16.dp
    val overhangY = 20.dp

    Box(
        modifier = modifier
            .height(52.dp)
            .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
            .pointerInput(tabCount) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val slotW = (trackWidthPx.toFloat() / tabCount).coerceAtLeast(1f)
                        val raw = (offset.x / slotW - 0.5f).coerceIn(0f, (tabCount - 1).toFloat())
                        dragFraction = raw
                        lastHapticIndex = raw.roundToInt().coerceIn(0, tabCount - 1)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val slotW = (trackWidthPx.toFloat() / tabCount).coerceAtLeast(1f)
                        val raw = (change.position.x / slotW - 0.5f).coerceIn(0f, (tabCount - 1).toFloat())
                        dragFraction = raw
                        val nearest = raw.roundToInt().coerceIn(0, tabCount - 1)
                        if (nearest != lastHapticIndex) {
                            lastHapticIndex = nearest
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(nearest)
                        }
                    },
                    onDragEnd = {
                        val target = dragFraction.roundToInt().coerceIn(0, tabCount - 1)
                        isDragging = false
                        onSelectTab(target)
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            }
    ) {
        // Expanded shader container: renders track + resting pill + tab text, then applies
        // GPU AGSL lens distortion & gravitational lensing whenever the 3D bubble swells/glides.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .expandedRenderBounds(
                    extraStart = overhangX,
                    extraTop = overhangY,
                    extraEnd = overhangX,
                    extraBottom = overhangY
                )
                .liquidLensRenderEffect(lensShader) { lens ->
                    val ox = overhangX.toPx()
                    val oy = overhangY.toPx()
                    val pad = 4.dp.toPx()
                    val innerW = (size.width - ox * 2f - pad * 2f).coerceAtLeast(1f)
                    val innerH = (size.height - oy * 2f - pad * 2f).coerceAtLeast(1f)
                    val slotW = innerW / tabCount

                    val pos = if (isDragging) dragFraction else pagerPositionProvider().coerceIn(
                        0f,
                        (tabCount - 1).toFloat()
                    )
                    val frac = pos - pos.toInt().toFloat()
                    val travelWave = sin(frac * PI).toFloat()
                    val popOut = maxOf(travelWave, dragProgress).coerceIn(0f, 1f)

                    val extraH = 18.dp.toPx() * popOut
                    val extraW = 14.dp.toPx() * popOut
                    val bubbleW = slotW + extraW
                    val bubbleH = innerH + extraH
                    val rawCenterX = ox + pad + (pos + 0.5f) * slotW
                    val minCx = ox + pad + bubbleW * 0.5f - extraW * 0.45f
                    val maxCx = ox + pad + innerW - bubbleW * 0.5f + extraW * 0.45f

                    lens.centerX = rawCenterX.coerceIn(minOf(minCx, maxCx), maxOf(minCx, maxCx))
                    lens.centerY = size.height * 0.5f
                    lens.halfWidth = bubbleW * 0.5f
                    lens.halfHeight = bubbleH * 0.5f
                    lens.cornerRadius = bubbleH * 0.5f
                    lens.popOut = popOut
                    lens.zoomStrength = 0.24f
                    lens.lensStrength = 16.dp.toPx()
                    lens.dispersion = 2.6.dp.toPx()
                    lens.shadowOffset = 4.dp.toPx() * popOut
                    lens.shadowAlpha = 0.34f
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = overhangX, vertical = overhangY)
            ) {
                // Clipped frosted background track
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(trackShape)
                        .background(trackBgBrush)
                        .border(width = 1.dp, brush = trackRimBrush, shape = trackShape)
                )

                // Resting pill (fades out cleanly as the clear refractive 3D crystal lens takes over)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .drawBehind {
                            val slotW = size.width / tabCount
                            val pos = if (isDragging) dragFraction else pagerPositionProvider().coerceIn(
                                0f,
                                (tabCount - 1).toFloat()
                            )
                            val frac = pos - pos.toInt().toFloat()
                            val travelWave = sin(frac * PI).toFloat()
                            val popOut = maxOf(travelWave, dragProgress).coerceIn(0f, 1f)

                            val extraH = 18.dp.toPx() * popOut
                            val extraW = 14.dp.toPx() * popOut
                            val bubbleW = slotW + extraW
                            val bubbleH = size.height + extraH
                            val centerX = (pos + 0.5f) * slotW
                            val leftX = (centerX - bubbleW / 2f).coerceIn(
                                -extraW * 0.45f,
                                size.width - bubbleW + extraW * 0.45f
                            )
                            val topY = (size.height - bubbleH) / 2f
                            val corner = bubbleH / 2f

                            val hasAgsl = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU && lensShader != null
                            if (!hasAgsl || popOut < 0.72f) {
                                val restingFade = if (hasAgsl) (1f - popOut * 1.45f).coerceIn(0f, 1f) else 1f
                                if (restingFade > 0.01f) {
                                    // Ambient shadow under pill
                                    drawRoundRect(
                                        color = Color(0xFF050A1F).copy(alpha = (0.22f + 0.12f * popOut) * restingFade),
                                        topLeft = Offset(leftX, topY + 2.dp.toPx()),
                                        size = Size(bubbleW, bubbleH),
                                        cornerRadius = CornerRadius(corner, corner)
                                    )
                                    val restingAlpha = if (hasAgsl) 0.92f * restingFade else 0.92f * (1f - 0.68f * popOut)
                                    val lensTintAlpha = if (hasAgsl) 0f else 0.24f * popOut
                                    val dropletBrush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = (restingAlpha + 0.10f * popOut * restingFade).coerceIn(0f, 1f)),
                                            Color(0xFFDCE6FF).copy(alpha = (restingAlpha * 0.96f + lensTintAlpha).coerceIn(0f, 1f)),
                                            Color.White.copy(alpha = (restingAlpha + 0.14f * popOut * restingFade).coerceIn(0f, 1f))
                                        ),
                                        startY = topY,
                                        endY = topY + bubbleH
                                    )
                                    drawRoundRect(
                                        brush = dropletBrush,
                                        topLeft = Offset(leftX, topY),
                                        size = Size(bubbleW, bubbleH),
                                        cornerRadius = CornerRadius(corner, corner)
                                    )
                                    if (!hasAgsl) {
                                        val shinePadX = bubbleW * 0.16f
                                        val topShineH = bubbleH * (0.22f + 0.08f * popOut)
                                        val topShineY = topY + 3.5.dp.toPx()
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.55f + 0.42f * popOut),
                                                    Color.White.copy(alpha = 0.12f * popOut)
                                                ),
                                                startY = topShineY,
                                                endY = topShineY + topShineH
                                            ),
                                            topLeft = Offset(leftX + shinePadX, topShineY),
                                            size = Size((bubbleW - shinePadX * 2f).coerceAtLeast(1f), topShineH),
                                            cornerRadius = CornerRadius(topShineH / 2f, topShineH / 2f)
                                        )
                                        if (popOut > 0.04f) {
                                            val bottomShineH = bubbleH * (0.18f * popOut + 0.04f)
                                            val bottomShineY = topY + bubbleH - bottomShineH - 3.5.dp.toPx()
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.White.copy(alpha = 0.10f * popOut),
                                                        Color.White.copy(alpha = 0.88f * popOut)
                                                    ),
                                                    startY = bottomShineY,
                                                    endY = bottomShineY + bottomShineH
                                                ),
                                                topLeft = Offset(leftX + shinePadX, bottomShineY),
                                                size = Size((bubbleW - shinePadX * 2f).coerceAtLeast(1f), bottomShineH),
                                                cornerRadius = CornerRadius(bottomShineH / 2f, bottomShineH / 2f)
                                            )
                                        }
                                    }
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.94f * restingFade),
                                                Color.White.copy(alpha = 0.56f * restingFade),
                                                Color.White.copy(alpha = 0.88f * restingFade)
                                            ),
                                            startY = topY,
                                            endY = topY + bubbleH
                                        ),
                                        topLeft = Offset(leftX, topY),
                                        size = Size(bubbleW, bubbleH),
                                        cornerRadius = CornerRadius(corner, corner),
                                        style = Stroke(width = 1.1.dp.toPx())
                                    )
                                }
                            }
                        }
                )

                // Tab labels row sitting inside the shader-refracted layer so text bends & zooms under the lens
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                ) {
                    val labelFontSize = if (tabs.size <= 3) 16.sp else 13.sp
                    tabs.forEachIndexed { index, tab ->
                        val isSelected = index == selectedIndex
                        val targetTextColor = when {
                            isBubbleClearGlass -> GlassTextPrimary
                            isSelected -> DarkInk
                            else -> GlassTextPrimary
                        }
                        val textColor by androidx.compose.animation.animateColorAsState(
                            targetValue = targetTextColor,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "tabLabelColor_$index"
                        )
                        val fallbackScale = if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU && isBubbleClearGlass && isSelected) 1.08f else 1f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(22.dp))
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectTab(index) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPressTab(tab)
                                    }
                                )
                                .testTag("tab_pill_${tab.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.title,
                                fontFamily = OutfitFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = labelFontSize,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .graphicsLayer {
                                        scaleX = fallbackScale
                                        scaleY = fallbackScale
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidGlassAppIcon(
    app: AppEntry,
    glassIntensity: Float,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val glassFillBrush = remember(glassIntensity) {
        val g = glassIntensity.coerceIn(0.3f, 1.0f)
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f * g + 0.08f),
                Color(0xFFDCE6FF).copy(alpha = 0.09f * g + 0.04f),
                Color.White.copy(alpha = 0.16f * g + 0.06f)
            )
        )
    }

    val glassTopSheen = remember(glassIntensity) {
        val g = glassIntensity.coerceIn(0.3f, 1.0f)
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.30f * g + 0.08f),
                Color.White.copy(alpha = 0.03f),
                Color.Transparent
            )
        )
    }

    val displayBitmap = app.icon

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                // Subtle outer contrast ring so the glass border remains distinct over light wallpapers
                drawCircle(
                    color = IconOuterContrastStroke,
                    radius = this.size.minDimension * 0.5f + 0.8.dp.toPx(),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            .clip(CircleShape)
            .background(glassFillBrush)
            .background(glassTopSheen)
            .border(width = 1.dp, brush = IconContrastRimBrush, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (displayBitmap != null) {
            Image(
                bitmap = displayBitmap,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.15f)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = app.label,
                tint = GlassTextPrimary,
                modifier = Modifier.size(size * 0.50f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherAppRow(
    app: AppEntry,
    glassIntensity: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val rowShape = remember { RoundedCornerShape(18.dp) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(rowShape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White),
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlassAppIcon(
            app = app,
            glassIntensity = glassIntensity,
            size = 44.dp
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = app.label,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            color = GlassTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
