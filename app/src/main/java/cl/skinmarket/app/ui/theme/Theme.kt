package cl.skinmarket.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Violet = Color(0xFF9D6CFF)
val Night = Color(0xFF090D17)
val Panel = Color(0xFF121927)
private val Dark =
    darkColorScheme(
        primary = Violet,
        onPrimary = Color(0xFF160B2A),
        secondary = Color(0xFF47D7BD),
        background = Night,
        surface = Panel,
        surfaceVariant = Color(0xFF1C2537),
        onSurface = Color(0xFFF1F0F8),
        outline = Color(0xFF38425A),
    )
private val Light =
    lightColorScheme(
        primary = Color(0xFF7138D9),
        secondary = Color(0xFF087F70),
        background = Color(0xFFF5F3FC),
        surface = Color.White,
    )

@Composable
fun SkinMarketTheme(theme: String = "dark", content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme =
            if (theme == "light" || theme == "system" && !isSystemInDarkTheme()) Light else Dark,
        content = content,
    )
}
