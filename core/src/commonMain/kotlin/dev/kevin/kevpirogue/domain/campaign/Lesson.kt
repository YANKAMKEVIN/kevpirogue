package dev.kevin.kevpirogue.domain.campaign

import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.rules.Track

/**
 * Les défis-tutoriels : une règle à la fois, apprise en jouant. Chacun part d'une course arrangée (positions
 * imposées, graine dont les premiers dés sont [firstRolls]) où le bon geste est évident ; la main fantôme
 * le montre. Le premier se gagne en un seul geste : lancer le dé.
 *
 * Positions : place 0 (le joueur, camp de l'étoile, départ case 0) puis place 1 (camp du poisson, départ
 * case 20 de la boucle).
 */
enum class Lesson(
    val number: Int,
    val start: List<List<Int>>,
    val firstRolls: List<Int>,
    val opponents: List<Opponent> = listOf(Opponent.YAYA),
) {
    /** Lancer le dé : la pirogue avance d'autant, et le 3 la fait accoster. */
    ROLL(1, listOf(listOf(41), listOf(10)), listOf(3)),

    /** Deux pirogues : on choisit laquelle avance (celle qui accoste). */
    CHOOSE(2, listOf(listOf(30, 42), listOf(24, 16)), listOf(2)),

    /** Au débarcadère, il faut le chiffre exact : la pirogue de tête attend, l'autre avance. */
    EXACT(3, listOf(listOf(41, 30), listOf(26, 20)), listOf(4)),

    /** Il faut un 6 pour mettre une pirogue à l'eau. */
    LAUNCH(11, listOf(listOf(Track.HOME, 28), listOf(30, 22)), listOf(6)),

    /** Tomber sur une pirogue adverse la renvoie au village. */
    CAPTURE(21, listOf(listOf(5, 14), listOf(29, 12)), listOf(4), listOf(Opponent.FATOU)),

    /** Sur un ponton, personne ne peut te prendre. */
    SHELTER(31, listOf(listOf(5, 14), listOf(22, 6)), listOf(3), listOf(Opponent.FATOU)),

    /** Un 6 fait relancer. */
    AGAIN(41, listOf(listOf(Track.HOME, 20), listOf(30, 12)), listOf(6, 3), listOf(Opponent.SEKOU)),
    ;

    companion object {
        fun at(number: Int): Lesson? = entries.firstOrNull { it.number == number }
    }
}
