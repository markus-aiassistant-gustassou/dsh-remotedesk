package io.github.markusai.dshremotedesk.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import io.github.markusai.dshremotedesk.R

@Composable
fun DshRemoteDeskTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = colorResource(R.color.dsh_primary),
            onPrimary = colorResource(R.color.dsh_on_primary),
            primaryContainer = colorResource(R.color.dsh_primary_container),
            onPrimaryContainer = colorResource(R.color.dsh_on_primary_container),
            surface = colorResource(R.color.dsh_surface),
            onSurface = colorResource(R.color.dsh_on_surface),
            background = colorResource(R.color.dsh_surface),
            onBackground = colorResource(R.color.dsh_on_surface),
            surfaceVariant = colorResource(R.color.dsh_surface_variant),
            onSurfaceVariant = colorResource(R.color.dsh_on_surface_variant),
            outline = colorResource(R.color.dsh_outline),
            error = colorResource(R.color.dsh_error),
            errorContainer = colorResource(R.color.dsh_error_container),
            onErrorContainer = colorResource(R.color.dsh_on_error_container),
        )
    } else {
        lightColorScheme(
            primary = colorResource(R.color.dsh_primary),
            onPrimary = colorResource(R.color.dsh_on_primary),
            primaryContainer = colorResource(R.color.dsh_primary_container),
            onPrimaryContainer = colorResource(R.color.dsh_on_primary_container),
            surface = colorResource(R.color.dsh_surface),
            onSurface = colorResource(R.color.dsh_on_surface),
            background = colorResource(R.color.dsh_surface),
            onBackground = colorResource(R.color.dsh_on_surface),
            surfaceVariant = colorResource(R.color.dsh_surface_variant),
            onSurfaceVariant = colorResource(R.color.dsh_on_surface_variant),
            outline = colorResource(R.color.dsh_outline),
            error = colorResource(R.color.dsh_error),
            errorContainer = colorResource(R.color.dsh_error_container),
            onErrorContainer = colorResource(R.color.dsh_on_error_container),
        )
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
