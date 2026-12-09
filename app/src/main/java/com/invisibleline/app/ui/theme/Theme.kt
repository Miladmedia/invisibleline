package com.invisibleline.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val AmoledBlack = Color(0xFF000000)
val GlassSurface = Color(0x1AFFFFFF)
val GlassBorder = Color(0x33FFFFFF)
val CyanAccent = Color(0xFF64DFDF)
val WarmGold = Color(0xFFFFD166)
val SoftRose = Color(0xFFFF6B6B)

private val InvisibleLineColorScheme = darkColorScheme(
    primary = CyanAccent,
    secondary = WarmGold,
    tertiary = SoftRose,
    background = AmoledBlack,
    surface = Color(0xFF0C0E14),
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun InvisibleLineTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = InvisibleLineColorScheme,
        content = content
    )
}

fun Modifier.glassCard(cornerRadiusDp: Int = 22): Modifier = this
    .clip(RoundedCornerShape(cornerRadiusDp.dp))
    .background(
        Brush.verticalGradient(
            colors = listOf(Color(0x24FFFFFF), Color(0x0DFFFFFF))
        )
    )
    .border(
        width = 1.dp,
        color = GlassBorder,
        shape = RoundedCornerShape(cornerRadiusDp.dp)
    )
