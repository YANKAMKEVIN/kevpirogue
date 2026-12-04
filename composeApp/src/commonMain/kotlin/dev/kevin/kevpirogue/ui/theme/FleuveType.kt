package dev.kevin.kevpirogue.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.bungee_regular
import dev.kevin.kevpirogue.resources.nunito_bold
import dev.kevin.kevpirogue.resources.nunito_extrabold
import dev.kevin.kevpirogue.resources.nunito_regular
import dev.kevin.kit.ui.i18n.scriptAware
import org.jetbrains.compose.resources.Font

/**
 * Typographie : Bungee, la lettre d'enseigne peinte en capitales, pour les titres, les boutons et les
 * chiffres ; Nunito pour le texte courant. Tout est écrit à la chaux, sur le fleuve ou sur le bois ;
 * les surfaces claires (banderole jaune, pagaie de bois brut) donnent leur propre couleur d'encre.
 */
@Immutable
data class FleuveTypography(
    /** Titres d'émotion (victoire, nom du jeu) : peints avec une ombre portée nette. */
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

@Composable
fun fleuveTypography(): FleuveTypography {
    val paintedLatin = FontFamily(Font(Res.font.bungee_regular, FontWeight.Normal))
    val sansLatin =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    val painted = scriptAware(paintedLatin)
    val sans = scriptAware(sansLatin)
    // Hors de l'écriture latine, la police du système prend le relais : elle a besoin de son gras.
    val paintedWeight = if (painted == paintedLatin) FontWeight.Normal else FontWeight.Bold

    fun painted(
        size: Int,
        line: Int,
        color: Color,
    ) = TextStyle(fontFamily = painted, fontWeight = paintedWeight, fontSize = size.sp, lineHeight = line.sp, color = color)

    fun sans(
        weight: FontWeight,
        size: Int,
        line: Int,
        color: Color,
    ) = TextStyle(fontFamily = sans, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, color = color)
    return FleuveTypography(
        display = painted(32, 36, ProueColors.Frise),
        title = painted(24, 28, ProueColors.Frise),
        heading = painted(16, 20, ProueColors.Chaux),
        button = painted(20, 22, ProueColors.Chaux),
        number = painted(17, 20, ProueColors.Chaux),
        body = sans(FontWeight.Normal, 16, 22, ProueColors.Chaux),
        bodyStrong = sans(FontWeight.ExtraBold, 16, 22, ProueColors.Chaux),
        label = sans(FontWeight.Bold, 13, 16, ProueColors.ChauxPassee),
        caption = sans(FontWeight.Normal, 12, 15, ProueColors.ChauxPassee),
    )
}

val LocalFleuveTypography = staticCompositionLocalOf<FleuveTypography> { error("FleuveTheme absent") }
