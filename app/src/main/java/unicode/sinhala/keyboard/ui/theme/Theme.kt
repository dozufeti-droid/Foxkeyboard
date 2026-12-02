package unicode.sinhala.keyboard.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0061A4), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEEFF), onPrimaryContainer = Color(0xFF00345B),
    secondary = Color(0xFF526779), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5EFF8), onSecondaryContainer = Color(0xFF17212B),
    tertiary = Color(0xFF526779), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE5EFF8), onTertiaryContainer = Color(0xFF17212B),
    background = Color(0xFFF5F7FA), onBackground = Color(0xFF17212B),
    surface = Color.White, onSurface = Color(0xFF17212B),
    surfaceVariant = Color(0xFFE8EDF2), onSurfaceVariant = Color(0xFF53616E),
    outline = Color(0xFF8795A2), outlineVariant = Color(0xFFD1D8DF),
    inverseSurface = Color(0xFF273238), inverseOnSurface = Color(0xFFF5F7FA),
    inversePrimary = Color(0xFFADD5FF),
    surfaceTint = Color(0xFF0061A4)
)
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFADD5FF), onPrimary = Color(0xFF00345B),
    primaryContainer = Color(0xFF00497D), onPrimaryContainer = Color(0xFFDCEEFF),
    secondary = Color(0xFFBCCBDC), onSecondary = Color(0xFF213445),
    secondaryContainer = Color(0xFF344957), onSecondaryContainer = Color(0xFFE5EFF8),
    tertiary = Color(0xFFBCCBDC), onTertiary = Color(0xFF213445),
    tertiaryContainer = Color(0xFF344957), onTertiaryContainer = Color(0xFFE5EFF8),
    background = Color(0xFF151D22), onBackground = Color(0xFFF1F5F8),
    surface = Color(0xFF202B32), onSurface = Color(0xFFF1F5F8),
    surfaceVariant = Color(0xFF34434C), onSurfaceVariant = Color(0xFFBDC8D1),
    outline = Color(0xFF8795A2), outlineVariant = Color(0xFF465660),
    inverseSurface = Color(0xFFE8EDF2), inverseOnSurface = Color(0xFF17212B),
    inversePrimary = Color(0xFF0061A4),
    surfaceTint = Color(0xFFADD5FF)
)
@Composable
fun UnicodeSinhalaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = (if (darkTheme) colorScheme.background else colorScheme.primary).toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            }
        }
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
