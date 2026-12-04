package dev.kevin.kevpirogue.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import dev.kevin.kevpirogue.ui.proue.ProueSkin
import dev.kevin.kit.ui.skin.LocalGameSkin

/**
 * Thème du jeu : l'habillage « Proue peinte » (fleuve brun, bois sombre, coque bleue, frises jaune et
 * rouge) fourni au gabarit commun, la typographie, et Material 3 accordé pour les composants système.
 */
@Composable
fun FleuveTheme(content: @Composable () -> Unit) {
    val scheme =
        darkColorScheme(
            primary = ProueColors.Frise,
            onPrimary = ProueColors.Bois,
            secondary = ProueColors.Coque,
            onSecondary = ProueColors.Chaux,
            background = ProueColors.Fleuve,
            onBackground = ProueColors.Chaux,
            surface = ProueColors.Bois,
            onSurface = ProueColors.Chaux,
            surfaceVariant = ProueColors.Planche,
            onSurfaceVariant = ProueColors.ChauxPassee,
            outline = ProueColors.BoisBrutOmbre,
            error = ProueColors.Rouge,
            onError = ProueColors.Blanc,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalFleuveTypography provides fleuveTypography(),
            LocalGameSkin provides ProueSkin,
            content = content,
        )
    }
}

/** Accès court aux styles du jeu : `FleuveTheme.type.title`. */
object FleuveTheme {
    val type: FleuveTypography
        @Composable @ReadOnlyComposable
        get() = LocalFleuveTypography.current
}
