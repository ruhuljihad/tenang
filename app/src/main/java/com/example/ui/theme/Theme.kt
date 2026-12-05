package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val TenangDarkColorScheme = darkColorScheme(
    primary = SoftPeriwinkle,
    onPrimary = DarkInk,
    primaryContainer = Color(0xFF28346B),
    onPrimaryContainer = FrostedWhiteSoft,
    secondary = CobaltAccent,
    onSecondary = Color.White,
    tertiary = MistSageAccent,
    onTertiary = DarkInk,
    background = DeepIndigoBase,
    onBackground = GlassTextPrimary,
    surface = GlassSurfaceDark,
    onSurface = GlassTextPrimary,
    surfaceVariant = Color(0xFF1E274E),
    onSurfaceVariant = GlassTextSecondary,
    outline = Color(0x4DFFFFFF)
)

private val TenangShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun TenangTheme(
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(LocalContext.current)
    } else {
        TenangDarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TenangShapes,
        content = content
    )
}
