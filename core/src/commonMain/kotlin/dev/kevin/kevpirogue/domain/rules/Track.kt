package dev.kevin.kevpirogue.domain.rules

import dev.kevin.kevpirogue.domain.model.Camp

/**
 * Le parcours d'une pirogue. Le fleuve fait une boucle de [LOOP] cases ; chaque camp y entre à sa case de
 * départ, en fait le tour, puis remonte son bras de rivière ([CHANNEL] cases) jusqu'au débarcadère.
 *
 * Position d'une pirogue, comptée depuis son propre départ :
 * - [HOME] : au village, pas encore à l'eau ;
 * - 0 .. [LAST_LOOP] : sur la boucle (0 = sa case de départ) ;
 * - [LAST_LOOP] + 1 .. [FINISH] - 1 : dans la remontée, où personne ne peut la prendre ;
 * - [FINISH] : arrivée au débarcadère.
 */
object Track {
    const val LOOP = 40
    const val CHANNEL = 5
    const val HOME = -1
    const val LAST_LOOP = LOOP - 2
    const val FINISH = LAST_LOOP + CHANNEL + 1
    const val CAMP_SPACING = LOOP / 4

    /** Écart entre la case de départ d'un camp et le ponton suivant. */
    const val PONTON_OFFSET = 8

    /** Cases de la boucle où personne ne peut être pris (avec la règle des pontons) : départs et pontons. */
    val PONTONS: Set<Int> = (0 until 4).flatMap { listOf(it * CAMP_SPACING, it * CAMP_SPACING + PONTON_OFFSET) }.toSet()

    fun startSquare(camp: Camp): Int = camp.ordinal * CAMP_SPACING

    /** Case de la boucle (0 .. [LOOP] - 1) où se trouve une pirogue du camp [camp] à la position [pos], ou `null` hors de la boucle. */
    fun square(
        camp: Camp,
        pos: Int,
    ): Int? = if (pos in 0..LAST_LOOP) (startSquare(camp) + pos) % LOOP else null

    fun onLoop(pos: Int): Boolean = pos in 0..LAST_LOOP

    fun inChannel(pos: Int): Boolean = pos in LAST_LOOP + 1 until FINISH

    /** Cases encore à parcourir jusqu'au débarcadère (le village compte comme une case de plus que le départ). */
    fun remaining(pos: Int): Int = if (pos == HOME) FINISH + 1 else FINISH - pos
}
