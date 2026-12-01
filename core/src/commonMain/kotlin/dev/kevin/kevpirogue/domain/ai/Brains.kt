package dev.kevin.kevpirogue.domain.ai

import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kit.random.Mulberry32

/**
 * Les quatre adversaires, chacun son caractère. Leurs choix sont des fonctions de la position : une
 * course se rejoue coup pour coup à partir de sa graine (même Yaya, qui pagaie « au hasard », tire son
 * hasard de la graine de la course).
 */
object Brains {
    fun decide(
        state: RaceState,
        opponent: Opponent,
    ): Action {
        if (state.roll == null) return Action.Roll
        val moves = Tactics.moves(state)
        if (moves.isEmpty()) return Action.Roll
        val choice =
            when (opponent) {
                Opponent.YAYA -> moves[whim(state, moves.size)]
                Opponent.FATOU -> hasty(moves)
                Opponent.SEKOU -> careful(moves)
                Opponent.ADJOA -> Advisor.best(state, moves) ?: moves.first()
            }
        return Action.Move(choice.pirogue)
    }

    /** Le petit bonheur de Yaya, tiré de la graine et du rang du lancer. */
    private fun whim(
        state: RaceState,
        count: Int,
    ): Int = Mulberry32(state.config.seed * WHIM + state.rolls).nextInt(count)

    /** Fatou : la pirogue de tête d'abord ; elle ne sort une pirogue que si rien d'autre ne bouge. */
    private fun hasty(moves: List<MoveInfo>): MoveInfo = moves.filterNot { it.launches }.maxByOrNull { it.from } ?: moves.first()

    /** Tonton Sékou : prendre, accoster, se sauver, sortir ; sinon le coup le moins exposé. */
    private fun careful(moves: List<MoveInfo>): MoveInfo =
        moves.firstOrNull { it.captures.isNotEmpty() }
            ?: moves.firstOrNull { it.arrives }
            ?: moves.filter { it.dangerBefore > 0 && it.dangerAfter == 0 }.maxByOrNull { it.from }
            ?: moves.firstOrNull { it.launches }
            ?: moves.sortedWith(compareBy<MoveInfo> { it.dangerAfter }.thenByDescending { it.from }).first()

    private const val WHIM = 31L
}
