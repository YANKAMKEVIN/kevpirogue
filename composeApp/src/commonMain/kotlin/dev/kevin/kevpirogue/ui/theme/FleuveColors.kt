package dev.kevin.kevpirogue.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.style.Palette

/**
 * Palette du fleuve, tirée de [Palette] (vérifiée par les tests du moteur) : fond crème, encre brune, eau
 * turquoise. Une seule couleur d'action, le bordeaux du bissap, qu'aucun camp n'utilise. Les quatre camps
 * restent distincts pour les trois daltonismes et portent chacun leur emblème.
 */
object FleuveColors {
    val Sand = Color(Palette.SAND)
    val SandDeep = Color(Palette.SAND_DEEP)
    val SandLine = Color(Palette.SAND_LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(Palette.INK_FAINT)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Sun = Color(Palette.SUN)
    val SunDeep = Color(Palette.SUN_DEEP)
    val Danger = Color(Palette.DANGER)
    val White = Color(Palette.WHITE)
    val Shadow = Color(Palette.SHADOW)
    val Scrim = Color(Palette.SCRIM)

    /** Le fleuve, ses rives, l'île du débarcadère et le bois des pirogues. */
    val Water = Color(Palette.WATER)
    val WaterDeep = Color(Palette.WATER_DEEP)
    val WaterLight = Color(Palette.WATER_LIGHT)
    val Bank = Color(Palette.BANK)
    val BankDeep = Color(Palette.BANK_DEEP)
    val Island = Color(Palette.ISLAND)
    val Wood = Color(Palette.WOOD)
    val WoodDeep = Color(Palette.WOOD_DEEP)
}

/** Couleur de coque d'un camp et sa nuance sombre (bord, emblème, texte sur papier). */
data class CampColors(
    val main: Color,
    val dark: Color,
)

val Camp.colors: CampColors
    get() = CampColors(Color(Palette.hull(this)), Color(Palette.deep(this)))
