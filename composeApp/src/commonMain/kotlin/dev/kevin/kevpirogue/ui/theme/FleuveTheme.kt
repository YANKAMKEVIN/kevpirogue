package dev.kevin.kevpirogue.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : sable clair, encre brune, bordeaux du bissap pour agir ; Material 3 pour les composants système. */
@Composable
fun FleuveTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = FleuveColors.Action,
            onPrimary = FleuveColors.White,
            secondary = FleuveColors.Sun,
            onSecondary = FleuveColors.Ink,
            background = FleuveColors.Sand,
            onBackground = FleuveColors.Ink,
            surface = FleuveColors.Paper,
            onSurface = FleuveColors.Ink,
            surfaceVariant = FleuveColors.SandDeep,
            onSurfaceVariant = FleuveColors.InkSoft,
            outline = FleuveColors.SandLine,
            error = FleuveColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalFleuveTypography provides fleuveTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `FleuveTheme.type.title`. */
object FleuveTheme {
    val type: FleuveTypography
        @Composable @ReadOnlyComposable
        get() = LocalFleuveTypography.current
}
