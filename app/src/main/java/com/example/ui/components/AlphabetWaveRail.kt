package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkInk
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SoftPeriwinkle
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

sealed interface RailSlot {
    data object FavoritesStar : RailSlot
    data class Letter(val char: Char) : RailSlot
    data object SearchDot : RailSlot
}

private val defaultRailSlots: List<RailSlot> = buildList {
    add(RailSlot.FavoritesStar)
    add(RailSlot.Letter('#'))
    for (ch in 'A'..'Z') {
        add(RailSlot.Letter(ch))
    }
    add(RailSlot.SearchDot)
}

/**
 * Background-free vertical A-Z wave scrubber with an outward-popping 3D liquid-glass lens bubble.
 * Letters bend in a smooth wave arc following the user's finger while the active letter stays
 * crisply highlighted inside the refractive 3D droplet dome.
 */
@Composable
fun AlphabetWaveRail(
    activeLetter: Char?,
    isAlphabetMode: Boolean,
    isSearchMode: Boolean = false,
    glassIntensity: Float,
    onSelectFavorites: () -> Unit,
    onSelectLetter: (Char) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slots = remember { defaultRailSlots }
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    val lensShader = rememberLiquidLensShader()

    val railHeightPx = remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    var dragSlotFloat by remember { mutableFloatStateOf(0f) }
    var lastSelectedIdx by remember { mutableIntStateOf(-1) }

    val activeSlotIndex = remember(isAlphabetMode, isSearchMode, activeLetter) {
        when {
            isSearchMode -> slots.lastIndex
            isAlphabetMode && activeLetter != null -> {
                slots.indexOfFirst { it is RailSlot.Letter && it.char == activeLetter }
                    .takeIf { it >= 0 } ?: 1
            }
            isAlphabetMode -> 1
            else -> 0
        }
    }

    val animatedSlotPos by animateFloatAsState(
        targetValue = if (isDragging) dragSlotFloat else activeSlotIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "verticalBubblePos"
    )

    val dragPopStrength by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "verticalDragPop"
    )

    val normalLayouts = remember(textMeasurer) {
        slots.map { slot ->
            val label = when (slot) {
                RailSlot.FavoritesStar -> "★"
                is RailSlot.Letter -> slot.char.toString()
                RailSlot.SearchDot -> "•"
            }
            textMeasurer.measure(
                text = label,
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
                )
            )
        }
    }

    val boldBubbleLayouts = remember(textMeasurer) {
        slots.map { slot ->
            val label = when (slot) {
                RailSlot.FavoritesStar -> "★"
                is RailSlot.Letter -> slot.char.toString()
                RailSlot.SearchDot -> ""
            }
            textMeasurer.measure(
                text = label,
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            )
        }
    }

    fun selectAtY(yPx: Float) {
        val h = railHeightPx.intValue.coerceAtLeast(1)
        val clampedY = yPx.coerceIn(0f, h.toFloat())
        val rawSlot = ((clampedY / h.toFloat()) * slots.size - 0.5f)
            .coerceIn(0f, (slots.size - 1).toFloat())
        dragSlotFloat = rawSlot
        val idx = rawSlot.roundToInt().coerceIn(0, slots.lastIndex)
        if (idx != lastSelectedIdx) {
            lastSelectedIdx = idx
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            when (val slot = slots[idx]) {
                RailSlot.FavoritesStar -> onSelectFavorites()
                is RailSlot.Letter -> onSelectLetter(slot.char)
                RailSlot.SearchDot -> onOpenSearch()
            }
        }
    }

    val overhangLeft = 64.dp
    val overhangRight = 14.dp
    val overhangY = 26.dp

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(34.dp)
    ) {
        // Expanded shader container without any full-height background box:
        // keeps letters floating cleanly over wallpaper while curving in a wave
        // and applying GPU convex zoom + gravitational lensing to the 3D crystal bubble.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .expandedRenderBounds(
                    extraStart = overhangLeft,
                    extraTop = overhangY,
                    extraEnd = overhangRight,
                    extraBottom = overhangY
                )
                .liquidLensRenderEffect(lensShader) { lens ->
                    val ol = overhangLeft.toPx()
                    val or = overhangRight.toPx()
                    val oy = overhangY.toPx()
                    val vPad = 4.dp.toPx()

                    val trackW = (size.width - ol - or).coerceAtLeast(1f)
                    val canvasH = (size.height - oy * 2f - vPad * 2f).coerceAtLeast(1f)
                    val slotH = canvasH / slots.size

                    val pos = if (isDragging) dragSlotFloat else animatedSlotPos
                    val travelDelta = abs(activeSlotIndex.toFloat() - animatedSlotPos)
                    val travelPop = (travelDelta / 1.2f).coerceIn(0f, 1f)
                    val popOut = maxOf(dragPopStrength, travelPop).coerceIn(0f, 1f)

                    val baseBubbleW = trackW - 6.dp.toPx()
                    val baseBubbleH = maxOf(slotH, 22.dp.toPx())
                    val extraLeftW = 44.dp.toPx() * popOut
                    val extraRightW = 4.dp.toPx() * popOut
                    val extraH = 28.dp.toPx() * popOut

                    val bubbleW = baseBubbleW + extraLeftW + extraRightW
                    val bubbleH = baseBubbleH + extraH
                    val localCenterY = ((pos + 0.5f) * slotH).coerceIn(
                        baseBubbleH / 2f,
                        (canvasH - baseBubbleH / 2f).coerceAtLeast(baseBubbleH / 2f)
                    )
                    val localLeftX = (trackW - baseBubbleW) / 2f - extraLeftW

                    lens.centerX = ol + localLeftX + bubbleW * 0.5f
                    lens.centerY = oy + vPad + localCenterY
                    lens.halfWidth = bubbleW * 0.5f
                    lens.halfHeight = bubbleH * 0.5f
                    lens.cornerRadius = minOf(lens.halfWidth, lens.halfHeight)
                    lens.popOut = popOut
                    lens.zoomStrength = 0.16f
                    lens.lensStrength = 6.dp.toPx()
                    // Zero RGB split on transparent-backed letters so white glyphs never turn into neon fringes
                    lens.dispersion = 0f
                    lens.shadowOffset = 3.5.dp.toPx() * popOut
                    lens.shadowAlpha = 0.34f
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = overhangLeft,
                        top = overhangY,
                        end = overhangRight,
                        bottom = overhangY
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 4.dp)
                ) {
                    val h = size.height.coerceAtLeast(1f)
                    val w = size.width
                    val slotH = h / slots.size

                    val pos = if (isDragging) dragSlotFloat else animatedSlotPos
                    val travelDelta = abs(activeSlotIndex.toFloat() - animatedSlotPos)
                    val travelPop = (travelDelta / 1.2f).coerceIn(0f, 1f)
                    val popOut = maxOf(dragPopStrength, travelPop).coerceIn(0f, 1f)

                    val baseBubbleW = w - 6.dp.toPx()
                    val baseBubbleH = maxOf(slotH, 22.dp.toPx())
                    val extraLeftW = 44.dp.toPx() * popOut
                    val extraRightW = 4.dp.toPx() * popOut
                    val extraH = 28.dp.toPx() * popOut

                    val bubbleW = baseBubbleW + extraLeftW + extraRightW
                    val bubbleH = baseBubbleH + extraH
                    val centerY = ((pos + 0.5f) * slotH).coerceIn(baseBubbleH / 2f, h - baseBubbleH / 2f)
                    val leftX = (w - baseBubbleW) / 2f - extraLeftW
                    val topY = centerY - bubbleH / 2f
                    val corner = bubbleH / 2f

                    val hasAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensShader != null

                    // 1. Resting active-slot highlight pill (only around the active symbol, no rail background)
                    if (!hasAgsl || popOut < 0.72f) {
                        val restingFade = if (hasAgsl) (1f - popOut * 1.45f).coerceIn(0f, 1f) else 1f
                        if (restingFade > 0.01f) {
                            val shadowExpand = 3.dp.toPx() * popOut
                            drawRoundRect(
                                color = Color(0xFF050A1F).copy(alpha = (0.20f + 0.14f * popOut) * restingFade),
                                topLeft = Offset(
                                    leftX - shadowExpand * 0.4f,
                                    topY + 2.dp.toPx() + 3.dp.toPx() * popOut
                                ),
                                size = Size(bubbleW + shadowExpand * 0.8f, bubbleH + shadowExpand * 0.6f),
                                cornerRadius = CornerRadius(corner, corner)
                            )

                            val restingAlpha = if (hasAgsl) {
                                (0.86f + 0.08f * glassIntensity) * restingFade
                            } else {
                                0.90f * (1f - 0.66f * popOut)
                            }
                            val lensTintAlpha = if (hasAgsl) 0f else 0.24f * popOut
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = (restingAlpha + 0.10f * popOut * restingFade).coerceIn(0f, 1f)),
                                        Color(0xFFDCE6FF).copy(alpha = (restingAlpha * 0.96f + lensTintAlpha).coerceIn(0f, 1f)),
                                        Color.White.copy(alpha = (restingAlpha + 0.12f * popOut * restingFade).coerceIn(0f, 1f))
                                    ),
                                    startY = topY,
                                    endY = topY + bubbleH
                                ),
                                topLeft = Offset(leftX, topY),
                                size = Size(bubbleW, bubbleH),
                                cornerRadius = CornerRadius(corner, corner)
                            )

                            if (!hasAgsl) {
                                val shinePadX = bubbleW * 0.18f
                                val topShineH = bubbleH * (0.20f + 0.10f * popOut)
                                val topShineY = topY + 3.dp.toPx()
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.55f + 0.42f * popOut),
                                            Color.White.copy(alpha = 0.08f * popOut)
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
                                    val bottomShineY = topY + bubbleH - bottomShineH - 3.dp.toPx()
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.08f * popOut),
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
                                        Color.White.copy(alpha = 0.96f * restingFade),
                                        Color.White.copy(alpha = (0.58f + 0.26f * popOut) * restingFade),
                                        Color.White.copy(alpha = 0.92f * restingFade)
                                    ),
                                    startY = topY,
                                    endY = topY + bubbleH
                                ),
                                topLeft = Offset(leftX, topY),
                                size = Size(bubbleW, bubbleH),
                                cornerRadius = CornerRadius(corner, corner),
                                style = Stroke(width = (1.1f + 0.8f * popOut).dp.toPx())
                            )
                        }
                    }

                    // 2. Draw all A-Z symbols curving outward in a smooth wave arc following the finger
                    val currentIdx = pos.roundToInt().coerceIn(0, slots.lastIndex)
                    val bubbleCenterX = leftX + bubbleW * 0.5f
                    val maxWaveShiftPx = (w * 0.5f - bubbleCenterX).coerceAtLeast(14.dp.toPx())

                    for (i in slots.indices) {
                        val slot = slots[i]
                        val itemCenterY = (i + 0.5f) * slotH
                        val dist = abs(pos - i.toFloat())
                        val isBubbleFocus = i == currentIdx

                        // Hide duplicate tiny glyph at the peak once the bold highlighted dome letter fades in
                        if (isBubbleFocus && popOut > 0.26f) continue

                        // Smooth Gaussian wave curving outward toward the left following the finger
                        val wave = exp(-(dist * dist) / 4.2f) * popOut
                        val shiftX = -maxWaveShiftPx * wave
                        val itemScale = 1f + 0.34f * wave

                        val itemColor = when {
                            isBubbleFocus && popOut <= 0.26f -> DarkInk
                            wave > 0.32f -> Color.White
                            else -> GlassTextPrimary.copy(alpha = 0.84f)
                        }

                        val cx = w * 0.5f + shiftX
                        if (slot is RailSlot.SearchDot) {
                            val r = 3.8.dp.toPx() * itemScale
                            drawCircle(
                                color = itemColor,
                                radius = r,
                                center = Offset(cx - 0.8.dp.toPx(), itemCenterY - 0.8.dp.toPx()),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                            drawLine(
                                color = itemColor,
                                start = Offset(cx + r * 0.45f, itemCenterY + r * 0.45f),
                                end = Offset(cx + r * 1.1f, itemCenterY + r * 1.1f),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        } else {
                            val layout = normalLayouts[i]
                            val topLeft = Offset(
                                x = cx - layout.size.width / 2f,
                                y = itemCenterY - layout.size.height / 2f
                            )
                            if (itemScale > 1.01f) {
                                scale(scale = itemScale, pivot = Offset(cx, itemCenterY)) {
                                    drawText(
                                        textLayoutResult = layout,
                                        color = itemColor,
                                        topLeft = topLeft
                                    )
                                }
                            } else {
                                drawText(
                                    textLayoutResult = layout,
                                    color = itemColor,
                                    topLeft = topLeft
                                )
                            }
                        }
                    }

                    // 3. Highlighted bold active letter centered cleanly in the clear optical dome of the
                    // 3D bubble (at the wave peak) so it glows and magnifies crisply without edge smearing
                    val focusFade = ((popOut - 0.20f) / 0.38f).coerceIn(0f, 1f)
                    if (focusFade > 0.01f) {
                        val glowRadius = 15.dp.toPx() * focusFade
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SoftPeriwinkle.copy(alpha = 0.52f * focusFade),
                                    Color.White.copy(alpha = 0.18f * focusFade),
                                    Color.Transparent
                                ),
                                center = Offset(bubbleCenterX, centerY),
                                radius = glowRadius.coerceAtLeast(1f)
                            ),
                            radius = glowRadius,
                            center = Offset(bubbleCenterX, centerY)
                        )

                        if (slots[currentIdx] is RailSlot.SearchDot) {
                            val r = (6.2f + 1.4f * popOut).dp.toPx()
                            val iconColor = Color.White.copy(alpha = focusFade)
                            drawCircle(
                                color = iconColor,
                                radius = r,
                                center = Offset(bubbleCenterX - 1.5.dp.toPx(), centerY - 1.5.dp.toPx()),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawLine(
                                color = iconColor,
                                start = Offset(bubbleCenterX + r * 0.5f, centerY + r * 0.5f),
                                end = Offset(bubbleCenterX + r * 1.25f, centerY + r * 1.25f),
                                strokeWidth = 2.2.dp.toPx()
                            )
                        } else {
                            val focusLayout = boldBubbleLayouts[currentIdx]
                            val focusTopLeft = Offset(
                                x = bubbleCenterX - focusLayout.size.width / 2f,
                                y = centerY - focusLayout.size.height / 2f
                            )
                            val focusScale = 0.90f + 0.14f * popOut
                            scale(scale = focusScale, pivot = Offset(bubbleCenterX, centerY)) {
                                drawText(
                                    textLayoutResult = focusLayout,
                                    color = Color.White.copy(alpha = focusFade),
                                    topLeft = focusTopLeft
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fixed un-expanded hit surface aligned 1:1 with the 34.dp vertical rail slots
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp)
                .onSizeChanged { railHeightPx.intValue = it.height.coerceAtLeast(1) }
                .pointerInput(slots) {
                    detectTapGestures { offset ->
                        lastSelectedIdx = -1
                        selectAtY(offset.y)
                        isDragging = false
                    }
                }
                .pointerInput(slots) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            lastSelectedIdx = -1
                            selectAtY(offset.y)
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            selectAtY(change.position.y)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false }
                    )
                }
                .semantics {
                    contentDescription = "Indeks alfabet A sampai Z dan pencarian aplikasi"
                }
        )
    }
}
