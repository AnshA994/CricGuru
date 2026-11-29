
package com.cricguru.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NXTinningsColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = White,

    secondary = BrightBlue,
    onSecondary = White,

    tertiary = DeepBlue,
    onTertiary = White,

    background = Black,
    onBackground = White,

    surface = DarkBackground,
    onSurface = White,

    surfaceVariant = DarkCard,
    onSurfaceVariant = LightGrey
)

@Composable
fun CricGuruTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NXTinningsColorScheme,
        typography = Typography,
        content = content
    )
}
