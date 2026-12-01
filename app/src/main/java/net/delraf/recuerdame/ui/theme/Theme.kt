package net.delraf.recuerdame.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = CempasuchilPrimary,
    onPrimary = CempasuchilOnPrimary,
    primaryContainer = CempasuchilPrimaryContainer,
    onPrimaryContainer = CempasuchilOnPrimaryContainer,
    secondary = PapelPicadoSecondary,
    onSecondary = PapelPicadoOnSecondary,
    secondaryContainer = PapelPicadoSecondaryContainer,
    onSecondaryContainer = PapelPicadoOnSecondaryContainer,
    tertiary = MarigoldGoldTertiary,
    tertiaryContainer = MarigoldGoldContainer,
    background = WarmLightBackground,
    onBackground = WarmLightOnSurface,
    surface = WarmLightSurface,
    onSurface = WarmLightOnSurface,
    surfaceVariant = WarmLightSurfaceVariant,
    onSurfaceVariant = WarmLightOnSurfaceVariant,
    outline = WarmLightOutline,
    error = DangerRed,
    errorContainer = DangerRedContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = CempasuchilDarkPrimary,
    onPrimary = CempasuchilDarkOnPrimary,
    primaryContainer = CempasuchilDarkPrimaryContainer,
    onPrimaryContainer = CempasuchilDarkOnPrimaryContainer,
    secondary = NocturnalPurpleDarkSecondary,
    onSecondary = NocturnalPurpleDarkOnSecondary,
    secondaryContainer = NocturnalPurpleDarkSecondaryContainer,
    onSecondaryContainer = NocturnalPurpleDarkOnSecondaryContainer,
    tertiary = MarigoldGoldContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = DangerRed,
    errorContainer = DangerRedContainer
)

@Composable
fun RecuerdaMeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = RecuerdaMeTypography,
        content = content
    )
}
