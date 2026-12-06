package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.PlusJakartaFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClockHeader(
    use24HourClock: Boolean,
    glassIntensity: Float = 0.72f,
    modifier: Modifier = Modifier
) {
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            val millisIntoMinute = currentTimeMillis % 60_000L
            delay((60_000L - millisIntoMinute).coerceAtLeast(500L))
        }
    }

    val indonesianLocale = remember { Locale("id", "ID") }
    val dateNow = remember(currentTimeMillis) { Date(currentTimeMillis) }

    val timeText = remember(currentTimeMillis, use24HourClock) {
        val pattern = if (use24HourClock) "HH:mm" else "hh:mm"
        SimpleDateFormat(pattern, indonesianLocale).format(dateNow)
    }
    val amPmText = remember(currentTimeMillis, use24HourClock) {
        if (use24HourClock) null
        else SimpleDateFormat("a", Locale.getDefault()).format(dateNow)
    }
    val dateText = remember(currentTimeMillis) {
        SimpleDateFormat("EEE, d MMM", indonesianLocale).format(dateNow)
            .replace(".", "")
    }

    val g = glassIntensity.coerceIn(0.3f, 1.0f)

    // Translucent smoked-glass fill so wallpaper details & waves subtly shine through each tall numeral
    val glassFillBrush = remember(g) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f * g + 0.10f),
                Color(0xFFD6E2FF).copy(alpha = 0.13f * g + 0.05f),
                Color.White.copy(alpha = 0.20f * g + 0.07f)
            )
        )
    }

    // Crisp 3D bevel glass rim highlight (bright top-left specular edge + subtle lower bounce light)
    val glassRimBrush = remember(g) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.78f + 0.18f * g).coerceIn(0.75f, 0.96f)),
                Color(0xFFAEC2FF).copy(alpha = 0.34f + 0.14f * g),
                Color.White.copy(alpha = 0.62f + 0.14f * g)
            ),
            start = Offset.Zero,
            end = Offset(190f, 220f)
        )
    }

    val softBackdropShadow = remember {
        Shadow(
            color = Color(0xFF04081A).copy(alpha = 0.38f),
            offset = Offset(0f, 3f),
            blurRadius = 8f
        )
    }
    val dateShadow = remember {
        Shadow(
            color = Color(0xFF04081A).copy(alpha = 0.42f),
            offset = Offset(0f, 2f),
            blurRadius = 6f
        )
    }

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            GlassNumeralText(
                text = timeText,
                fontSize = 86.sp,
                lineHeight = 86.sp,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Medium,
                strokeWidthDp = 1.15f,
                fillBrush = glassFillBrush,
                rimBrush = glassRimBrush,
                backdropShadow = softBackdropShadow,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .graphicsLayer {
                        scaleX = 0.93f
                        scaleY = 1.16f
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
            )
            if (amPmText != null) {
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = amPmText,
                    modifier = Modifier.padding(bottom = 12.dp),
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        letterSpacing = 0.4.sp,
                        fontFeatureSettings = "tnum",
                        color = GlassTextSecondary.copy(alpha = 0.90f),
                        shadow = dateShadow
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = dateText,
            style = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                letterSpacing = 0.35.sp,
                fontFeatureSettings = "tnum",
                color = GlassTextPrimary.copy(alpha = 0.90f),
                shadow = dateShadow
            )
        )
    }
}

@Composable
private fun GlassNumeralText(
    text: String,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    letterSpacing: TextUnit,
    fontWeight: FontWeight,
    strokeWidthDp: Float,
    fillBrush: Brush,
    rimBrush: Brush,
    backdropShadow: Shadow,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val strokePx = remember(density, strokeWidthDp) {
        with(density) { strokeWidthDp.dp.toPx() }
    }
    val outerContrastStrokePx = remember(density, strokeWidthDp) {
        with(density) { (strokeWidthDp + 0.7f).dp.toPx() }
    }

    val baseStyle = TextStyle(
        fontFamily = BarlowCondensedFontFamily,
        fontWeight = fontWeight,
        fontSize = fontSize,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
        fontFeatureSettings = "tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )

    Box(modifier = modifier.padding(horizontal = 1.dp)) {
        // 1. Subtle dark outer contrast halo + drop shadow for crisp separation over bright/dark wallpapers
        Text(
            text = text,
            softWrap = false,
            style = baseStyle.copy(
                color = Color(0xFF050A20).copy(alpha = 0.24f),
                drawStyle = Stroke(
                    width = outerContrastStrokePx,
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round
                ),
                shadow = backdropShadow
            )
        )
        // 2. Thin translucent glass interior fill so the wallpaper shows softly through each digit
        Text(
            text = text,
            softWrap = false,
            style = baseStyle.copy(
                brush = fillBrush
            )
        )
        // 3. Crisp bright beveled glass specular rim around the digits and colon
        Text(
            text = text,
            softWrap = false,
            style = baseStyle.copy(
                brush = rimBrush,
                drawStyle = Stroke(
                    width = strokePx,
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round
                )
            )
        )
    }
}
