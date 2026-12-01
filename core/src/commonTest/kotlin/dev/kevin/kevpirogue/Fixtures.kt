package dev.kevin.kevpirogue

import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Outcome
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.Seat
import dev.kevin.kevpirogue.domain.repository.ProgressRepository
import dev.kevin.kevpirogue.domain.rules.Dice
import dev.kevin.kevpirogue.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

val ALL_RULES: Set<Rule> = Rule.entries.toSet()

/**
 * Une course arrangée : positions imposées (place par place), et une graine dont les premiers dés sont
 * [dice] (cherchée à partir de 1). Le joueur est en place 0, les autres sont des adversaires.
 */
fun race(
    positions: List<List<Int>>,
    rules: Set<Rule> = ALL_RULES,
    dice: List<Int> = emptyList(),
    bots: List<Opponent> = List(positions.size - 1) { Opponent.YAYA },
    seed: Long? = null,
): RaceState {
    val seats = listOf<Seat>(Seat.Human()) + bots.map { Seat.Bot(it) }
    val chosen = seed ?: Dice.seedStartingWith(dice)
    return Rules.initial(RaceConfig(seats, positions.first().size, rules, chosen, positions))
}

fun RaceState.done(action: Action): Outcome.Done = Rules.apply(this, action) as Outcome.Done

fun RaceState.then(action: Action): RaceState = done(action).state

/** L'état avec le dé [face] déjà lancé par la place qui joue (sans passer par la graine). */
fun RaceState.rolled(face: Int): RaceState = copy(roll = face)

fun move(pirogue: Int) = Action.Move(pirogue)
