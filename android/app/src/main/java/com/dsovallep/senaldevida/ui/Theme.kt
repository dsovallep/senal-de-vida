package com.dsovallep.senaldevida.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * The colors of the slides. Orange is the color that stands out, so it marks what we look for:
 * a person, and each touch on the chart. Blue stays in the background: nobody, and the movement.
 */
object Palette {
    val Navy = Color(0xFF04204B)
    val NavyDark = Color(0xFF02122C)
    val Card = Color(0xFF0D3166)
    val Muted = Color(0xFFAFC3E0)
    val Blue = Color(0xFF2A80E2)
    val BlueDark = Color(0xFF1558B5)
    val BlueLight = Color(0xFF6DB1FF)  // thin lines and small text on navy
    val Orange = Color(0xFFE86A12)
    val OrangeDark = Color(0xFFC24E05)
    val OrangeLight = Color(0xFFFF9A52)

    val Background = Brush.verticalGradient(listOf(Navy, NavyDark))

    fun answer(human: Boolean) = if (human) Orange else Blue
    fun answerDark(human: Boolean) = if (human) OrangeDark else BlueDark
    fun answerLight(human: Boolean) = if (human) OrangeLight else BlueLight
}

private val Colors = darkColorScheme(
    primary = Palette.Orange,
    onPrimary = Color.White,
    secondaryContainer = Palette.BlueDark,  // the selected chip
    onSecondaryContainer = Color.White,
    background = Palette.Navy,
    onBackground = Color.White,
    surface = Palette.Navy,
    onSurface = Color.White,
    onSurfaceVariant = Palette.Muted,
    outline = Palette.Muted,
    error = Palette.OrangeLight,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Colors, content = content)
