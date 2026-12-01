package dev.kevin.kevpirogue.domain.ai

import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.rules.Rules
import dev.kevin.kevpirogue.domain.rules.Track

/** Pourquoi le conseiller propose ce coup (l'indice le dit, le joueur fait le geste lui-même). */
enum class Reason {
    /** Le dé n'est pas encore lancé. */
    ROLL,

    /** Un seul coup possible. */
    ONLY,

    /** Elle accoste au débarcadère. */
    ARRIVE,

    /** Elle prend une pirogue adverse. */
    CAPTURE,

    /** Elle est menacée : ce coup la met hors de portée. */
    ESCAPE,

    /** Elle entre dans la remontée, où plus personne ne peut la prendre. */
    CHANNEL,

    /** Un 6 : une pirogue de plus à l'eau. */
    LAUNCH,

    /** Elle se pose sur un ponton, à l'abri. */
    SHELTER,

    /** Les autres coups la laisseraient à portée d'un adversaire. */
    SAFE,

    /** Rien ne presse : on avance celle qui en a le plus besoin. */
    ADVANCE,
}

/** Un conseil : la pirogue à jouer (ou `null` : lancer le dé) et la raison. */
data class Advice(
    val pirogue: Int?,
    val reason: Reason,
    /** Le coup conseillé, pour que l'écran montre où il mène. */
    val move: MoveInfo? = null,
)

/**
 * Le conseiller (et Mami Adjoa) : il pèse chaque coup — accoster, prendre, se sauver, sortir, rentrer
 * dans la remontée, se mettre à l'abri — et dit pourquoi il choisit celui-là.
 */
object Advisor {
    fun advise(state: RaceState): Advice? {
        if (state.winner != null) return null
        if (state.roll == null) return Advice(null, Reason.ROLL)
        val moves = Tactics.moves(state)
        val best = best(state, moves) ?: return null
        return Advice(best.pirogue, reasonFor(state, best, moves), best)
    }

    /** Le meilleur coup selon la pesée, ou `null` s'il n'y en a aucun. */
    fun best(
        state: RaceState,
        moves: List<MoveInfo> = Tactics.moves(state),
    ): MoveInfo? = moves.maxByOrNull { score(state, it) }

    fun score(
        state: RaceState,
        move: MoveInfo,
    ): Double {
        var s = (move.to - move.from).toDouble() * STEP
        if (move.arrives) s += ARRIVE
        move.captures.forEach { (seat, i) -> s += CAPTURE + state.positions[seat][i].coerceAtLeast(0) * VICTIM }
        if (move.launches) s += LAUNCH
        if (move.entersChannel) s += CHANNEL + move.from * AT_RISK
        if (!move.launches) s += move.dangerBefore * (ESCAPE + move.from * AT_RISK)
        s -= move.dangerAfter * (EXPOSED + move.to.coerceAtLeast(0) * AT_RISK)
        if (onPonton(state, move.to)) s += PONTON
        return s
    }

    private fun reasonFor(
        state: RaceState,
        move: MoveInfo,
        moves: List<MoveInfo>,
    ): Reason =
        when {
            moves.size == 1 -> Reason.ONLY
            move.arrives -> Reason.ARRIVE
            move.captures.isNotEmpty() -> Reason.CAPTURE
            move.dangerBefore > 0 && move.dangerAfter == 0 && !move.launches ->
                if (onPonton(state, move.to)) Reason.SHELTER else Reason.ESCAPE
            move.entersChannel -> Reason.CHANNEL
            move.launches -> Reason.LAUNCH
            onPonton(state, move.to) -> Reason.SHELTER
            move.dangerAfter == 0 && moves.any { it.dangerAfter > 0 } -> Reason.SAFE
            else -> Reason.ADVANCE
        }

    private fun onPonton(
        state: RaceState,
        to: Int,
    ): Boolean = Track.square(state.camp(state.turn), to)?.let { Rules.isSafe(state, it) } ?: false

    private const val STEP = 0.6
    private const val ARRIVE = 120.0
    private const val CAPTURE = 55.0
    private const val VICTIM = 1.2
    private const val LAUNCH = 42.0
    private const val CHANNEL = 28.0
    private const val ESCAPE = 14.0
    private const val EXPOSED = 12.0
    private const val AT_RISK = 0.8
    private const val PONTON = 9.0
}
