package dev.kevin.kevpirogue.domain.rules

import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Outcome
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.RaceEvent
import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.model.Refusal
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.Status

/** Où une pirogue pourrait aller avec le dé, ou pourquoi elle ne peut pas. */
sealed interface Reach {
    data class To(
        val position: Int,
    ) : Reach

    data class No(
        val reason: Refusal,
    ) : Reach
}

/**
 * Les règles de la course, en fonctions pures. Un tour : lancer le dé, puis avancer une pirogue du
 * chiffre sorti ; sans coup possible, la main passe. On gagne en amenant toutes ses pirogues au
 * débarcadère, au chiffre exact. Les règles de [Rule] s'ajoutent une à une.
 */
object Rules {
    /** La course au départ : pirogues au village, ou déjà à l'eau quand il n'est pas besoin d'un 6 pour sortir. */
    fun initial(config: RaceConfig): RaceState {
        require(config.players in RaceConfig.MIN_PLAYERS..RaceConfig.MAX_PLAYERS) { "2 à 4 joueurs" }
        require(config.pirogues in 1..RaceConfig.MAX_PIROGUES) { "1 à 4 pirogues par camp" }
        val fresh = if (Rule.SORTIE in config.rules) Track.HOME else 0
        val positions =
            config.start?.map { seat -> List(config.pirogues) { i -> seat.getOrElse(i) { fresh }.coerceIn(Track.HOME, Track.FINISH) } }
                ?: List(config.players) { List(config.pirogues) { fresh } }
        require(positions.size == config.players) { "Une liste de positions par place" }
        return RaceState(config, positions)
    }

    /** Où irait la pirogue [pirogue] de la place qui joue avec la face [face]. */
    fun reach(
        state: RaceState,
        pirogue: Int,
        face: Int,
    ): Reach {
        val pos = state.positionsOf(state.turn).getOrNull(pirogue) ?: return Reach.No(Refusal.NO_SUCH)
        return when {
            pos == Track.FINISH -> Reach.No(Refusal.ARRIVED)
            pos == Track.HOME && Rule.SORTIE in state.config.rules && face != SIX -> Reach.No(Refusal.NEEDS_SIX)
            pos == Track.HOME -> Reach.To(0)
            pos + face > Track.FINISH -> Reach.No(Refusal.OVERSHOOT)
            else -> Reach.To(pos + face)
        }
    }

    /** Les pirogues de la place qui joue qui peuvent jouer le dé en attente. */
    fun movable(state: RaceState): List<Int> {
        val face = state.roll ?: return emptyList()
        return state.positionsOf(state.turn).indices.filter { reach(state, it, face) is Reach.To }
    }

    /** Un seul vrai choix : toutes les pirogues jouables partent de la même case (et vont donc au même endroit). */
    fun forced(state: RaceState): Int? {
        val moves = movable(state)
        val from = moves.map { state.positionsOf(state.turn)[it] }.distinct()
        return if (from.size == 1) moves.first() else null
    }

    /** Case où l'on ne peut pas être pris (avec la règle des pontons). */
    fun isSafe(
        state: RaceState,
        square: Int,
    ): Boolean = Rule.PONTONS in state.config.rules && square in Track.PONTONS

    /** Les pirogues adverses qu'on prendrait en arrivant à la position [to] (place qui joue). */
    fun victims(
        state: RaceState,
        to: Int,
    ): List<Pair<Int, Int>> {
        if (Rule.PRISE !in state.config.rules) return emptyList()
        val square = Track.square(state.camp(state.turn), to) ?: return emptyList()
        if (isSafe(state, square)) return emptyList()
        val list = ArrayList<Pair<Int, Int>>()
        state.positions.forEachIndexed { seat, pirogues ->
            if (seat == state.turn) return@forEachIndexed
            pirogues.forEachIndexed { i, p -> if (Track.square(state.camp(seat), p) == square) list += seat to i }
        }
        return list
    }

    fun apply(
        state: RaceState,
        action: Action,
    ): Outcome {
        if (state.status == Status.OVER) return Outcome.Refused(Refusal.GAME_OVER)
        return when (action) {
            Action.Roll -> if (state.roll != null) Outcome.Refused(Refusal.ALREADY_ROLLED) else roll(state)
            is Action.Move -> {
                val face = state.roll ?: return Outcome.Refused(Refusal.ROLL_FIRST)
                when (val reach = reach(state, action.pirogue, face)) {
                    is Reach.No -> Outcome.Refused(reach.reason)
                    is Reach.To -> move(state, action.pirogue, reach.position)
                }
            }
        }
    }

    private fun roll(state: RaceState): Outcome.Done {
        val seat = state.turn
        val face = Dice.face(state.config.seed, state.rolls)
        val relance = Rule.RELANCE in state.config.rules
        val sixes = if (face == SIX && relance) state.sixes + 1 else 0
        val events = arrayListOf<RaceEvent>(RaceEvent.Rolled(seat, face, state.rolls))
        val rolled = state.copy(roll = face, rolls = state.rolls + 1, sixes = sixes)
        if (sixes >= MAX_SIXES) {
            events += RaceEvent.ThirdSix(seat)
            return Outcome.Done(pass(rolled), events)
        }
        if (movable(rolled).isEmpty()) {
            events += RaceEvent.NoMove(seat, face)
            return Outcome.Done(endTurn(rolled, face, events), events)
        }
        return Outcome.Done(rolled, events)
    }

    private fun move(
        state: RaceState,
        pirogue: Int,
        to: Int,
    ): Outcome.Done {
        val seat = state.turn
        val from = state.positionsOf(seat)[pirogue]
        val events = arrayListOf<RaceEvent>(RaceEvent.Moved(seat, pirogue, from, to))
        val taken = victims(state, to)
        val positions =
            state.positions.mapIndexed { s, list ->
                list.mapIndexed { i, p ->
                    when {
                        s == seat && i == pirogue -> to
                        (s to i) in taken -> Track.HOME
                        else -> p
                    }
                }
            }
        taken.forEach { (s, i) -> events += RaceEvent.Captured(s, i, state.positions[s][i], seat) }
        if (to == Track.FINISH) events += RaceEvent.Arrived(seat, pirogue)
        val moved = state.copy(positions = positions)
        if (positions[seat].all { it == Track.FINISH }) {
            events += RaceEvent.Won(seat)
            return Outcome.Done(moved.copy(roll = null, winner = seat), events)
        }
        return Outcome.Done(endTurn(moved, state.roll ?: 0, events), events)
    }

    /** Après un coup (ou faute de coup) : un 6 avec la relance fait rejouer, sinon la main passe. */
    private fun endTurn(
        state: RaceState,
        face: Int,
        events: MutableList<RaceEvent>,
    ): RaceState =
        if (face == SIX && Rule.RELANCE in state.config.rules) {
            events += RaceEvent.Again(state.turn)
            state.copy(roll = null)
        } else {
            pass(state)
        }

    private fun pass(state: RaceState): RaceState = state.copy(turn = (state.turn + 1) % state.config.players, roll = null, sixes = 0)

    const val SIX = 6
    const val MAX_SIXES = 3
}
