package io.onefish.mifocus

import android.app.UiModeManager
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Color(0xFF66548B),
    secondary = Color(0xFF625A70),
    tertiary = Color(0xFF805722),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFCFBDF6),
    secondary = Color(0xFFCDC2DA),
    tertiary = Color(0xFFF5BD7A),
)

internal enum class ThemeMode(val label: String, val platformMode: Int) {
    System("跟随系统", UiModeManager.MODE_NIGHT_AUTO),
    Light("浅色", UiModeManager.MODE_NIGHT_NO),
    Dark("深色", UiModeManager.MODE_NIGHT_YES),
}

@Composable
internal fun ModuleTheme(dark: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val colors = remember(context, configuration, dark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (dark) DarkColors else LightColors
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}
