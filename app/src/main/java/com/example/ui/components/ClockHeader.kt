package com.example.ui.components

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClockHeader(
    use24HourClock: Boolean,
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

    val hourText = remember(currentTimeMillis, use24HourClock) {
        val pattern = if (use24HourClock) "HH" else "hh"
        SimpleDateFormat(pattern, indonesianLocale).format(dateNow)
    }
    val minuteText = remember(currentTimeMillis) {
        SimpleDateFormat("mm", indonesianLocale).format(dateNow)
    }
    val amPmText = remember(currentTimeMillis, use24HourClock) {
        if (use24HourClock) null
        else SimpleDateFormat("a", Locale.getDefault()).format(dateNow)
    }
    val dateText = remember(currentTimeMillis) {
        SimpleDateFormat("EEE, d MMM", indonesianLocale).format(dateNow)
            .replace(".", "")
    }

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = hourText,
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 62.sp,
                    lineHeight = 62.sp,
                    letterSpacing = (-1.5).sp,
                    color = GlassTextPrimary
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = minuteText,
                modifier = Modifier.padding(bottom = 7.dp),
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 36.sp,
                    lineHeight = 36.sp,
                    letterSpacing = (-0.5).sp,
                    color = GlassTextPrimary.copy(alpha = 0.94f)
                )
            )
            if (amPmText != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = amPmText,
                    modifier = Modifier.padding(bottom = 10.dp),
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = GlassTextSecondary
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = dateText,
            style = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                letterSpacing = 0.2.sp,
                color = GlassTextSecondary
            )
        )
    }
}
