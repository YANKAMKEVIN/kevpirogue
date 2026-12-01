package dev.kevin.kevpirogue.style

import dev.kevin.kevpirogue.domain.model.Camp

/**
 * La palette du fleuve, en ARGB (l'interface en fait ses couleurs Compose) : fond crème, encre brune,
 * eau turquoise, une seule couleur d'action (le bordeaux du bissap) qu'aucun camp n'utilise. Les quatre
 * camps restent distincts pour les trois daltonismes et portent chacun leur emblème : c'est vérifié par
 * les tests du moteur ([ColorScience]).
 */
object Palette {
    const val SAND = 0xFFFBF0DCL
    const val SAND_DEEP = 0xFFF2DFBFL
    const val SAND_LINE = 0xFFDCC196L
    const val PAPER = 0xFFFFFBF2L
    const val INK = 0xFF4A2B1AL
    const val INK_SOFT = 0xFF6B4E3AL
    const val INK_FAINT = 0x666B4E3AL
    const val ACTION = 0xFF9C2A6EL
    const val ACTION_LIGHT = 0xFFC2508FL
    const val ACTION_DEEP = 0xFF6E1A4DL
    const val SUN = 0xFFFFC53DL
    const val SUN_DEEP = 0xFFD98A0BL
    const val DANGER = 0xFFB8321FL
    const val WHITE = 0xFFFFFFFFL
    const val SHADOW = 0x33301808L
    const val SCRIM = 0xB82A1608L

    /** Le fleuve et ses rives. */
    const val WATER = 0xFF86CBD1L
    const val WATER_DEEP = 0xFF4E9FAAL
    const val WATER_LIGHT = 0xFFC2E7E8L
    const val BANK = 0xFF9CC47AL
    const val BANK_DEEP = 0xFF6E9B52L
    const val ISLAND = 0xFFF3DDB0L
    const val WOOD = 0xFFA9713EL
    const val WOOD_DEEP = 0xFF7A4E27L

    /** Couleur de coque d'un camp. */
    fun hull(camp: Camp): Long =
        when (camp) {
            Camp.ETOILE -> 0xFFE8A317L
            Camp.LUNE -> 0xFF2F5BC4L
            Camp.POISSON -> 0xFFD2452CL
            Camp.LOSANGE -> 0xFF1E8050L
        }

    /** Nuance sombre d'un camp : bord des coques, emblème, texte sur papier (contraste ≥ 4,5 vérifié). */
    fun deep(camp: Camp): Long =
        when (camp) {
            Camp.ETOILE -> 0xFF8A5A00L
            Camp.LUNE -> 0xFF1D3B85L
            Camp.POISSON -> 0xFF8E2A18L
            Camp.LOSANGE -> 0xFF115234L
        }
}
