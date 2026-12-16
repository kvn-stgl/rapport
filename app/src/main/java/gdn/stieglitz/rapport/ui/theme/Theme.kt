package gdn.stieglitz.rapport.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Own palette (indigo with a coral accent), used below Android 12 or with dynamic color off.
internal val LightColors = lightColorScheme(
    primary = Color(0xFF4F46B8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3DFFF),
    onPrimaryContainer = Color(0xFF14006E),
    secondary = Color(0xFF5E5B71),
    secondaryContainer = Color(0xFFE4DFF9),
    onSecondaryContainer = Color(0xFF1B192C),
    tertiary = Color(0xFFA23F21),
    tertiaryContainer = Color(0xFFFFDBD1),
    onTertiaryContainer = Color(0xFF3B0900),
    surface = Color(0xFFFCF8FF),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F2FC),
    surfaceContainer = Color(0xFFF0ECF6),
    surfaceContainerHigh = Color(0xFFEAE7F1),
    surfaceContainerHighest = Color(0xFFE4E1EB),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFC4C0FF),
    onPrimary = Color(0xFF261A97),
    primaryContainer = Color(0xFF3D33A0),
    onPrimaryContainer = Color(0xFFE3DFFF),
    secondary = Color(0xFFC8C3DC),
    secondaryContainer = Color(0xFF464459),
    onSecondaryContainer = Color(0xFFE4DFF9),
    tertiary = Color(0xFFFFB5A0),
    tertiaryContainer = Color(0xFF822810),
    onTertiaryContainer = Color(0xFFFFDBD1),
    surface = Color(0xFF131318),
    surfaceContainerLowest = Color(0xFF0E0E13),
    surfaceContainerLow = Color(0xFF1B1B21),
    surfaceContainer = Color(0xFF1F1F25),
    surfaceContainerHigh = Color(0xFF2A292F),
    surfaceContainerHighest = Color(0xFF35343A),
)

/**
 * App theme: Material 3 Expressive with dynamic color on Android 12+.
 *
 * @param dynamicColor false forces the app palette (screenshot tests, user setting).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RapportTheme(darkTheme: Boolean = isSystemInDarkTheme(), dynamicColor: Boolean = true, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> DarkColors

        else -> LightColors
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
