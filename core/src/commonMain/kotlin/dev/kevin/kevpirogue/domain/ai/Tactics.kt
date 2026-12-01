package dev.kevin.kevpirogue.domain.ai

import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.rules.Dice
import dev.kevin.kevpirogue.domain.rules.Reach
import dev.kevin.kevpirogue.domain.rules.Rules
import dev.kevin.kevpirogue.domain.rules.Track

/** Un coup possible, lu comme un pagayeur le lit : où il mène et ce qu'il change. */
data class MoveInfo(
    val pirogue: Int,
    val from: Int,
    val to: Int,
    /** Pirogues adverses prises (place, pirogue). */
    val captures: List<Pair<Int, Int>>,
    /** Adversaires qui pourraient tomber sur la pirogue avant le coup, et après. */
    val dangerBefore: Int,
    val dangerAfter: Int,
) {
    val launches: Boolean get() = from == Track.HOME
    val arrives: Boolean get() = to == Track.FINISH

    /** Elle entre dans la remontée, où plus personne ne peut la prendre. */
    val entersChannel: Boolean get() = Track.onLoop(from) && !Track.onLoop(to)
}

/** Lecture tactique de la position : coups possibles, dangers. Sert aux adversaires et au conseiller. */
object Tactics {
    /** Les coups de la place qui joue, pour le dé en attente (un par case de départ : deux pirogues sur la même case jouent pareil). */
    fun moves(state: RaceState): List<MoveInfo> {
        val face = state.roll ?: return emptyList()
        val seat = state.turn
        val mine = state.positionsOf(seat)
        return Rules
            .movable(state)
            .distinctBy { mine[it] }
            .map { i ->
                val to = (Rules.reach(state, i, face) as Reach.To).position
                MoveInfo(i, mine[i], to, Rules.victims(state, to), danger(state, seat, mine[i]), danger(state, seat, to))
            }
    }

    /**
     * Nombre d'adversaires qui pourraient tomber, d'un seul dé, sur une pirogue de la place [seat] à la
     * position [pos] : ceux qui sont 1 à 6 cases derrière elle sur la boucle, et ceux qui sortiraient de leur
     * village juste sur elle. Zéro hors de la boucle, sur un ponton, ou sans la règle des prises.
     */
    fun danger(
        state: RaceState,
        seat: Int,
        pos: Int,
    ): Int {
        if (Rule.PRISE !in state.config.rules) return 0
        val square = Track.square(state.camp(seat), pos) ?: return 0
        if (Rules.isSafe(state, square)) return 0
        var threats = 0
        state.positions.forEachIndexed { other, pirogues ->
            if (other == seat) return@forEachIndexed
            val camp = state.camp(other)
            val hunters =
                pirogues.count { p ->
                    if (p == Track.HOME) {
                        Track.startSquare(camp) == square
                    } else {
                        (1..Dice.FACES).any { d -> Track.onLoop(p + d) && Track.square(camp, p + d) == square }
                    }
                }
            threats += hunters
        }
        return threats
    }

    /** Avance totale d'une place : cases parcourues par toutes ses pirogues. */
    fun progress(
        state: RaceState,
        seat: Int,
    ): Int = state.positionsOf(seat).sumOf { Track.FINISH + 1 - Track.remaining(it) }
}
