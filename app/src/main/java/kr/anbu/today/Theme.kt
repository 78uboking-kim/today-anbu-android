package kr.anbu.today

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF0C6B62),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEFEC),
    onPrimaryContainer = Color(0xFF06302B),
    background = Color(0xFFF4F8F7),
    surface = Color.White,
    error = Color(0xFFB4321F),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF3FC1B2),
    onPrimary = Color(0xFF06201D),
    primaryContainer = Color(0xFF16322F),
    onPrimaryContainer = Color(0xFFDCEFEC),
    background = Color(0xFF0C1417),
    surface = Color(0xFF142126),
    error = Color(0xFFFF8C78),
)

@Composable
fun AnbuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        content = content,
    )
}
