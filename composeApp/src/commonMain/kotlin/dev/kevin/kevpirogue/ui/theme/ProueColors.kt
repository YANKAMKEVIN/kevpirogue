package dev.kevin.kevpirogue.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevpirogue.style.ProuePalette
import dev.kevin.kit.ui.skin.SkinPalette

/**
 * Les couleurs de l'habillage « Proue peinte », tirées de [ProuePalette] (contrastes vérifiés par les
 * tests du moteur) : coque bleue, frises jaune et rouge, bois sombre, fleuve brun, lettres à la chaux.
 * [FleuveColors] reste la palette des illustrations (plateau, Bouba, portraits).
 */
object ProueColors {
    val Coque = Color(ProuePalette.HULL)
    val CoqueOmbre = Color(ProuePalette.HULL_SHADE)
    val Frise = Color(ProuePalette.FRIEZE)
    val Rouge = Color(ProuePalette.RED)
    val Bois = Color(ProuePalette.WOOD)
    val BoisJoint = Color(ProuePalette.WOOD_SEAM)
    val Planche = Color(ProuePalette.WOOD_RAISED)
    val BoisBrut = Color(ProuePalette.RAW_WOOD)
    val BoisBrutOmbre = Color(ProuePalette.RAW_WOOD_SHADE)
    val Chaux = Color(ProuePalette.LIME)
    val ChauxPassee = Color(ProuePalette.LIME_SOFT)
    val Blanc = Color(ProuePalette.WHITE)
    val Fleuve = Color(ProuePalette.RIVER)
    val FleuveProfond = Color(ProuePalette.RIVER_DEEP)
    val Courant = Color(ProuePalette.CURRENT)
    val Calebasse = Color(ProuePalette.CALABASH)
    val CalebasseCreux = Color(ProuePalette.CALABASH_HOLLOW)
    val Voile = Color(ProuePalette.SCRIM)

    /** Les mêmes couleurs, rangées par rôle pour le gabarit commun. */
    val Roles =
        SkinPalette(
            ground = Fleuve,
            onGround = Chaux,
            onGroundSoft = ChauxPassee,
            panel = Bois,
            onPanel = Chaux,
            onPanelSoft = ChauxPassee,
            accent = Coque,
            onAccent = Chaux,
            highlight = Frise,
            onHighlight = Bois,
            danger = Rouge,
            onDanger = Blanc,
            scrim = Voile,
        )
}
