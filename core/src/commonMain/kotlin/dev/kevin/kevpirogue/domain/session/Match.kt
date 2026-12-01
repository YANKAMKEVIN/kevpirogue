package dev.kevin.kevpirogue.domain.session

import dev.kevin.kevpirogue.domain.ai.Brains
import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Outcome
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.RaceEvent
import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.model.Refusal
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.Seat
import dev.kevin.kevpirogue.domain.model.Status
import dev.kevin.kevpirogue.domain.rules.Dice
import dev.kevin.kevpirogue.domain.rules.Rules
import dev.kevin.kevpirogue.domain.rules.Track

/** Partie en cours, telle qu'on la sauvegarde : les gestes des joueurs humains (encodés) et les indices. */
data class SavedRun(
    val actions: List<Int> = emptyList(),
    val hints: Int = 0,
)

/** Un lancer du journal des dés : qui l'a lancé, ce qui est sorti. */
data class RollRecord(
    val seat: Int,
    val face: Int,
)

/** La leçon à retenir après une course perdue : l'écran d'échec l'explique. */
enum class Tip {
    /** Tes pirogues se sont fait prendre alors qu'un ponton les aurait protégées. */
    SHELTER,

    /** Une pirogue seule, à six cases ou moins devant un adversaire, peut être prise. */
    CAPTURE,

    /** Dans la remontée, il faut le chiffre exact : des lancers se sont perdus. */
    EXACT,

    /** Un 6 sert aussi à sortir une pirogue : plus il y en a à l'eau, plus on a de choix. */
    LAUNCH,

    /** Chaque lancer compte : avance la pirogue qui en a le plus besoin. */
    PACE,
}

/** Encodage d'un geste en entier pour la sauvegarde : 0 lancer, 1 + n avancer la pirogue n. */
object ActionCodec {
    fun encode(action: Action): Int =
        when (action) {
            Action.Roll -> 0
            is Action.Move -> 1 + action.pirogue
        }

    fun decode(code: Int): Action? =
        when (code) {
            0 -> Action.Roll
            in 1..RaceConfig.MAX_PIROGUES -> Action.Move(code - 1)
            else -> null
        }
}

/**
 * Une course : l'état, le journal des gestes humains (la course se rejoue à l'identique à partir de la
 * graine et de ce journal), le journal des dés et ce qu'il faut pour les étoiles et les leçons.
 */
class Match(
    val config: RaceConfig,
    saved: SavedRun = SavedRun(),
) {
    private val log = ArrayList<Int>()
    private val dice = ArrayList<RollRecord>()

    var state: RaceState = Rules.initial(config)
        private set

    var hints: Int = saved.hints
        private set

    /** Pirogues humaines prises par un adversaire. */
    var lost: Int = 0
        private set

    /** Lancers humains perdus faute de chiffre exact dans la remontée. */
    var wasted: Int = 0
        private set

    /** Pirogues adverses prises par un humain. */
    var taken: Int = 0
        private set

    val fingerprint: String by lazy { Dice.fingerprint(config.seed) }

    init {
        // Une sauvegarde abîmée s'arrête au premier geste impossible : la course reste jouable.
        while (botStep() != null) Unit
        for (code in saved.actions) {
            val action = ActionCodec.decode(code) ?: break
            if (!isHumanTurn || human(action) !is Outcome.Done) break
            while (botStep() != null) Unit
        }
    }

    val isHumanTurn: Boolean get() = state.status == Status.PLAYING && config.seats[state.turn] is Seat.Human

    val isOver: Boolean get() = state.status == Status.OVER

    /** Le journal des dés de la course, dans l'ordre. */
    val rolls: List<RollRecord> get() = dice.toList()

    /** Un geste d'un joueur humain. */
    fun human(action: Action): Outcome {
        if (!isHumanTurn) return Outcome.Refused(if (isOver) Refusal.GAME_OVER else Refusal.NOT_YOUR_TURN)
        val outcome = Rules.apply(state, action)
        if (outcome is Outcome.Done) {
            log += ActionCodec.encode(action)
            record(state, outcome.events)
            state = outcome.state
        }
        return outcome
    }

    /** Fait jouer l'adversaire dont c'est le tour ; `null` si c'est à un humain ou si la course est finie. */
    fun botStep(): Outcome.Done? {
        if (state.status != Status.PLAYING) return null
        val seat = config.seats[state.turn] as? Seat.Bot ?: return null
        val outcome = Rules.apply(state, Brains.decide(state, seat.opponent))
        // Les adversaires ne proposent que des gestes permis ; par sûreté, un refus devient la pirogue jouable.
        val done = outcome as? Outcome.Done ?: Rules.apply(state, fallback(state)) as Outcome.Done
        record(state, done.events)
        state = done.state
        return done
    }

    private fun fallback(state: RaceState): Action = if (state.roll == null) Action.Roll else Action.Move(Rules.movable(state).first())

    private fun record(
        before: RaceState,
        events: List<RaceEvent>,
    ) {
        for (e in events) {
            when (e) {
                is RaceEvent.Rolled -> dice += RollRecord(e.seat, e.face)
                is RaceEvent.Captured ->
                    if (config.seats[e.seat] is Seat.Human) {
                        lost++
                    } else if (config.seats[e.by] is Seat.Human) {
                        taken++
                    }
                is RaceEvent.NoMove ->
                    if (config.seats[e.seat] is Seat.Human && before.positionsOf(e.seat).any { Track.inChannel(it) }) wasted++
                else -> Unit
            }
        }
    }

    fun useHint() {
        hints++
    }

    fun snapshot(): SavedRun = SavedRun(log.toList(), hints)

    /** La leçon à rappeler après une course perdue. */
    fun tip(): Tip =
        when {
            lost > 0 && Rule.PONTONS in config.rules -> Tip.SHELTER
            lost > 0 -> Tip.CAPTURE
            wasted >= WASTED_LESSON -> Tip.EXACT
            Rule.SORTIE in config.rules -> Tip.LAUNCH
            else -> Tip.PACE
        }

    private companion object {
        const val WASTED_LESSON = 2
    }
}
