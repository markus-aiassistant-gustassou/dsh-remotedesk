package io.github.markusai.dshremotedesk.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import io.github.markusai.dshremotedesk.R

@Composable
fun DshRemoteDeskTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = try {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } catch (e: Exception) {
        if (darkTheme) brandDarkColorScheme() else brandLightColorScheme()
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(20.dp),
        ),
        content = content,
    )
}

@Composable
private fun brandLightColorScheme() = lightColorScheme(
    primary = colorResource(R.color.dsh_primary),
    onPrimary = colorResource(R.color.dsh_on_primary),
    primaryContainer = colorResource(R.color.dsh_primary_container),
    onPrimaryContainer = colorResource(R.color.dsh_on_primary_container),
    secondary = colorResource(R.color.dsh_secondary),
    onSecondary = colorResource(R.color.dsh_on_secondary),
    secondaryContainer = colorResource(R.color.dsh_secondary_container),
    onSecondaryContainer = colorResource(R.color.dsh_on_secondary_container),
    tertiary = colorResource(R.color.dsh_tertiary),
    onTertiary = colorResource(R.color.dsh_on_tertiary),
    tertiaryContainer = colorResource(R.color.dsh_tertiary_container),
    onTertiaryContainer = colorResource(R.color.dsh_on_tertiary_container),
    surface = colorResource(R.color.dsh_surface),
    onSurface = colorResource(R.color.dsh_on_surface),
    surfaceVariant = colorResource(R.color.dsh_surface_variant),
    onSurfaceVariant = colorResource(R.color.dsh_on_surface_variant),
    surfaceContainerLowest = colorResource(R.color.dsh_surface_container_lowest),
    surfaceContainerLow = colorResource(R.color.dsh_surface_container_low),
    surfaceContainer = colorResource(R.color.dsh_surface_container),
    surfaceContainerHigh = colorResource(R.color.dsh_surface_container_high),
    surfaceContainerHighest = colorResource(R.color.dsh_surface_container_highest),
    background = colorResource(R.color.dsh_surface),
    onBackground = colorResource(R.color.dsh_on_surface),
    outline = colorResource(R.color.dsh_outline),
    outlineVariant = colorResource(R.color.dsh_outline_variant),
    inverseSurface = colorResource(R.color.dsh_inverse_surface),
    inverseOnSurface = colorResource(R.color.dsh_on_inverse_surface),
    scrim = colorResource(R.color.dsh_scrim),
    error = colorResource(R.color.dsh_error),
    errorContainer = colorResource(R.color.dsh_error_container),
    onErrorContainer = colorResource(R.color.dsh_on_error_container),
)

@Composable
private fun brandDarkColorScheme() = darkColorScheme(
    primary = colorResource(R.color.dsh_primary),
    onPrimary = colorResource(R.color.dsh_on_primary),
    primaryContainer = colorResource(R.color.dsh_primary_container),
    onPrimaryContainer = colorResource(R.color.dsh_on_primary_container),
    secondary = colorResource(R.color.dsh_secondary),
    onSecondary = colorResource(R.color.dsh_on_secondary),
    secondaryContainer = colorResource(R.color.dsh_secondary_container),
    onSecondaryContainer = colorResource(R.color.dsh_on_secondary_container),
    tertiary = colorResource(R.color.dsh_tertiary),
    onTertiary = colorResource(R.color.dsh_on_tertiary),
    tertiaryContainer = colorResource(R.color.dsh_tertiary_container),
    onTertiaryContainer = colorResource(R.color.dsh_on_tertiary_container),
    surface = colorResource(R.color.dsh_surface),
    onSurface = colorResource(R.color.dsh_on_surface),
    surfaceVariant = colorResource(R.color.dsh_surface_variant),
    onSurfaceVariant = colorResource(R.color.dsh_on_surface_variant),
    surfaceContainerLowest = colorResource(R.color.dsh_surface_container_lowest),
    surfaceContainerLow = colorResource(R.color.dsh_surface_container_low),
    surfaceContainer = colorResource(R.color.dsh_surface_container),
    surfaceContainerHigh = colorResource(R.color.dsh_surface_container_high),
    surfaceContainerHighest = colorResource(R.color.dsh_surface_container_highest),
    background = colorResource(R.color.dsh_surface),
    onBackground = colorResource(R.color.dsh_on_surface),
    outline = colorResource(R.color.dsh_outline),
    outlineVariant = colorResource(R.color.dsh_outline_variant),
    inverseSurface = colorResource(R.color.dsh_inverse_surface),
    inverseOnSurface = colorResource(R.color.dsh_on_inverse_surface),
    scrim = colorResource(R.color.dsh_scrim),
    error = colorResource(R.color.dsh_error),
    errorContainer = colorResource(R.color.dsh_error_container),
    onErrorContainer = colorResource(R.color.dsh_on_error_container),
)
