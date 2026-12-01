package dev.kevin.kevpirogue.domain.campaign

import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.Seat

/** La course libre : celle que le joueur a réglée, toutes règles en jeu ; et les motifs de coque des coffres. */
object FreeRace {
    /** La course d'une partie libre : le joueur en bas, son partenaire de canapé ensuite, puis les adversaires. */
    fun config(
        setup: RaceSetup,
        seed: Long,
    ): RaceConfig {
        val clean = normalize(setup)
        val humans = if (clean.duo) listOf(Seat.Human(0), Seat.Human(1)) else listOf(Seat.Human(0))
        return RaceConfig(humans + clean.opponents.map { Seat.Bot(it) }, clean.pirogues, Rule.entries.toSet(), seed)
    }

    /** Le réglage, rendu valide : 2 à 4 joueurs, adversaires distincts, 2 ou 4 pirogues. */
    fun normalize(setup: RaceSetup): RaceSetup {
        val max = Campaign.MAX_OPPONENTS - if (setup.duo) 1 else 0
        var opponents =
            setup.opponents
                .distinct()
                .sortedBy { it.ordinal }
                .take(max)
        if (!setup.duo && opponents.isEmpty()) opponents = listOf(Opponent.YAYA)
        val pirogues = if (setup.pirogues >= RaceSetup.LONG) RaceSetup.LONG else RaceSetup.SHORT
        return setup.copy(opponents = opponents, pirogues = pirogues)
    }

    /** Ajoute ou retire [opponent] de la course, en restant dans les limites. */
    fun toggle(
        setup: RaceSetup,
        opponent: Opponent,
    ): RaceSetup {
        val next = if (opponent in setup.opponents) setup.opponents - opponent else setup.opponents + opponent
        val max = Campaign.MAX_OPPONENTS - if (setup.duo) 1 else 0
        if (next.size > max || (!setup.duo && next.isEmpty())) return setup
        return normalize(setup.copy(opponents = next))
    }

    /** Graine d'une nouvelle course, tirée de l'horloge : affichée, elle permet de rejouer la même. */
    fun freshSeed(nowMillis: Long): Long = (nowMillis % SEED_RANGE).let { if (it < 0) -it else it }

    /** Motifs de coque : l'uni de départ, puis un par coffre. */
    const val HULLS = Campaign.STAGES + 1

    /** Motifs ouverts après [won] défis gagnés. */
    fun hullsOpen(won: Int): Int = 1 + Campaign.chests(won)

    private const val SEED_RANGE = 1_000_000_000L
}
