package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlin.math.abs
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
 * Vertical Liquid-Toggle inspired A-Z scrubber.
 * Features a frosted capsule track and an outward-popping 3D crystal lens bubble
 * that swells outward and glides smoothly on both tap and vertical drag.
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

    val trackShape = remember { RoundedCornerShape(18.dp) }
    val trackBgBrush = remember(glassIntensity) {
        val alpha = (0.12f + 0.10f * glassIntensity).coerceIn(0.08f, 0.24f)
        Brush.horizontalGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.85f),
                Color.White.copy(alpha = alpha * 1.15f)
            )
        )
    }
    val trackRimBrush = remember(glassIntensity) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.48f * glassIntensity).coerceIn(0.20f, 0.60f)),
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.28f)
            )
        )
    }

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
                    fontSize = 11.sp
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
                    fontSize = 18.sp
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

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(34.dp)
    ) {
        // Clipped vertical frosted glass track
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(trackShape)
                .background(trackBgBrush)
                .border(width = 1.dp, brush = trackRimBrush, shape = trackShape)
        )

        // Unclipped canvas drawing the vertical 3D outward-popping liquid bubble + letters
        Canvas(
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
        ) {
            val h = size.height.coerceAtLeast(1f)
            val w = size.width
            val slotH = h / slots.size

            val pos = if (isDragging) dragSlotFloat else animatedSlotPos
            val travelDelta = abs(activeSlotIndex.toFloat() - animatedSlotPos)
            val travelPop = (travelDelta / 1.2f).coerceIn(0f, 1f)
            val popOut = maxOf(dragPopStrength, travelPop).coerceIn(0f, 1f)

            // Outward-popping 3D Liquid Glass Bubble (swells outward beyond left, right, top & bottom of track!)
            val baseBubbleW = w - 4.dp.toPx()
            val baseBubbleH = maxOf(slotH, 22.dp.toPx())
            val extraLeftW = 36.dp.toPx() * popOut // protrudes generously left so thumb never hides it
            val extraRightW = 6.dp.toPx() * popOut
            val extraH = 26.dp.toPx() * popOut

            val bubbleW = baseBubbleW + extraLeftW + extraRightW
            val bubbleH = baseBubbleH + extraH
            val centerY = ((pos + 0.5f) * slotH).coerceIn(baseBubbleH / 2f, h - baseBubbleH / 2f)
            val leftX = (w - baseBubbleW) / 2f - extraLeftW
            val topY = centerY - bubbleH / 2f
            val corner = bubbleH / 2f

            // 1. Soft outer drop shadow under the raised crystal bubble
            val shadowExpand = 3.dp.toPx() * popOut
            drawRoundRect(
                color = Color(0xFF050A1F).copy(alpha = 0.22f + 0.16f * popOut),
                topLeft = Offset(leftX - shadowExpand * 0.4f, topY + 2.dp.toPx() + 3.dp.toPx() * popOut),
                size = Size(bubbleW + shadowExpand * 0.8f, bubbleH + shadowExpand * 0.6f),
                cornerRadius = CornerRadius(corner, corner)
            )

            // 2. Bubble glass body: crisp frosted pill at rest -> clear refractive 3D crystal lens when popped out
            val restingAlpha = 0.90f * (1f - 0.66f * popOut)
            val lensTintAlpha = 0.24f * popOut
            val bubbleBodyBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = (restingAlpha + 0.12f * popOut).coerceIn(0f, 1f)),
                    Color(0xFFDCE6FF).copy(alpha = (restingAlpha * 0.96f + lensTintAlpha).coerceIn(0f, 1f)),
                    Color.White.copy(alpha = (restingAlpha + 0.14f * popOut).coerceIn(0f, 1f))
                ),
                startY = topY,
                endY = topY + bubbleH
            )
            drawRoundRect(
                brush = bubbleBodyBrush,
                topLeft = Offset(leftX, topY),
                size = Size(bubbleW, bubbleH),
                cornerRadius = CornerRadius(corner, corner)
            )

            // 3. Glossy TOP & BOTTOM curved meniscus highlights (matching horizontal liquid-toggle & reference image)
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

            // 4. Raised 3D crystal rim highlight around the bubble
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        Color.White.copy(alpha = 0.58f + 0.26f * popOut),
                        Color.White.copy(alpha = 0.92f)
                    ),
                    startY = topY,
                    endY = topY + bubbleH
                ),
                topLeft = Offset(leftX, topY),
                size = Size(bubbleW, bubbleH),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = (1.1f + 0.8f * popOut).dp.toPx())
            )

            // 5. Draw all rail symbols inside the vertical track
            val currentIdx = pos.roundToInt().coerceIn(0, slots.lastIndex)
            for (i in slots.indices) {
                val slot = slots[i]
                val itemCenterY = (i + 0.5f) * slotH
                val dist = abs(pos - i.toFloat())
                val isBubbleFocus = i == currentIdx

                // Subtle outward bulge on nearby letters when the 3D crystal bubble passes over them
                val focusFactor = (1f - dist / 2.2f).coerceIn(0f, 1f) * popOut
                val itemScale = 1f + 0.25f * focusFactor
                val shiftX = -8.dp.toPx() * focusFactor

                val itemColor = when {
                    isBubbleFocus && popOut < 0.35f -> DarkInk
                    isBubbleFocus -> Color.White
                    else -> GlassTextPrimary.copy(alpha = 0.86f)
                }

                val centerX = w * 0.5f + shiftX
                if (slot is RailSlot.SearchDot && !(isBubbleFocus && popOut > 0.25f)) {
                    val r = 3.8.dp.toPx() * itemScale
                    drawCircle(
                        color = itemColor,
                        radius = r,
                        center = Offset(centerX - 0.8.dp.toPx(), itemCenterY - 0.8.dp.toPx()),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawLine(
                        color = itemColor,
                        start = Offset(centerX + r * 0.45f, itemCenterY + r * 0.45f),
                        end = Offset(centerX + r * 1.1f, itemCenterY + r * 1.1f),
                        strokeWidth = 1.5.dp.toPx()
                    )
                } else if (!isBubbleFocus || popOut < 0.25f) {
                    val layout = normalLayouts[i]
                    val topLeft = Offset(
                        x = centerX - layout.size.width / 2f,
                        y = itemCenterY - layout.size.height / 2f
                    )
                    if (itemScale > 1.01f) {
                        scale(scale = itemScale, pivot = Offset(centerX, itemCenterY)) {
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

            // 6. When popped out, draw the magnified active letter (or search icon) crisply inside the protruding 3D lens
            if (popOut > 0.20f) {
                val lensCenterX = leftX + bubbleW * 0.44f
                val focusAlpha = (popOut * 1.2f).coerceIn(0f, 1f)
                if (slots[currentIdx] is RailSlot.SearchDot) {
                    val r = (6.5f + 2f * popOut).dp.toPx()
                    val iconColor = Color.White.copy(alpha = focusAlpha)
                    drawCircle(
                        color = iconColor,
                        radius = r,
                        center = Offset(lensCenterX - 1.5.dp.toPx(), centerY - 1.5.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawLine(
                        color = iconColor,
                        start = Offset(lensCenterX + r * 0.5f, centerY + r * 0.5f),
                        end = Offset(lensCenterX + r * 1.25f, centerY + r * 1.25f),
                        strokeWidth = 2.2.dp.toPx()
                    )
                } else {
                    val focusLayout = boldBubbleLayouts[currentIdx]
                    val focusTopLeft = Offset(
                        x = lensCenterX - focusLayout.size.width / 2f,
                        y = centerY - focusLayout.size.height / 2f
                    )
                    val focusScale = 0.88f + 0.22f * popOut
                    scale(scale = focusScale, pivot = Offset(lensCenterX, centerY)) {
                        drawText(
                            textLayoutResult = focusLayout,
                            color = Color.White.copy(alpha = focusAlpha),
                            topLeft = focusTopLeft
                        )
                    }
                }
            }
        }
    }
}
