package dev.kevin.kevpirogue.game

import dev.kevin.kevpirogue.domain.ai.Advisor
import dev.kevin.kevpirogue.domain.ai.Tactics
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Outcome
import dev.kevin.kevpirogue.domain.model.Refusal
import dev.kevin.kevpirogue.domain.rules.Reach
import dev.kevin.kevpirogue.domain.rules.Rules
import dev.kevin.kevpirogue.domain.session.Match
import dev.kevin.kevpirogue.domain.session.SavedRun
import dev.kevin.kevpirogue.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordDiceUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordRaceUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordWinUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveRaceUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveRunUseCase
import dev.kevin.kevpirogue.scene.Cue
import dev.kevin.kevpirogue.scene.RaceScene
import dev.kevin.kevpirogue.scene.Timing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** La progression vue d'une partie : garder la course en cours, enregistrer son issue. */
class GameStore(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val saveRace: SaveRaceUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val recordRace: RecordRaceUseCase,
    val recordDice: RecordDiceUseCase,
)

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val store: GameStore,
    val feedback: RaceFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
)

/**
 * Le déroulé d'une course, en Kotlin pur : il applique les gestes du joueur aux règles, fait jouer les
 * adversaires chacun à son tour (après un temps de réflexion visible), joue tout seul un coup sans choix,
 * programme la scène animée et les sons, sauvegarde à chaque geste, montre la main fantôme des
 * tutoriels et présente l'issue une fois les animations finies.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    private val setup = ModeSetup.of(mode, deps.store.observeProgress().value)
    private var match = Match(setup.config, setup.saved ?: SavedRun())
    val scene = RaceScene(deps.timing)
    private val conclusion = Conclusion(mode, deps)
    private val mutable: MutableStateFlow<GameUiState>
    private var refusals = 0
    private var bots: Job? = null
    private var auto: Job? = null

    val state: StateFlow<GameUiState>

    init {
        mutable = MutableStateFlow(snapshot(GameUiState(mode, match.state, seed = setup.config.seed, fingerprint = match.fingerprint)))
        state = mutable.asStateFlow()
        pump()
    }

    fun onEvent(event: GameEvent) {
        val overlay = state.value.overlay
        when (event) {
            GameEvent.DieTapped -> if (overlay == Overlay.None) roll()
            is GameEvent.PirogueTapped -> if (overlay == Overlay.None) tap(event.seat, event.pirogue)
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.JournalClicked ->
                if (overlay == Overlay.None ||
                    overlay == Overlay.Pause
                ) {
                    mutable.update { it.copy(overlay = Overlay.Journal) }
                }
            GameEvent.JournalClosed -> if (overlay == Overlay.Journal) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
        }
    }

    private fun roll() {
        if (!match.isHumanTurn) return
        if (match.state.roll != null) {
            refuse(Refusal.ALREADY_ROLLED, null)
            return
        }
        human(Action.Roll)
    }

    private fun tap(
        seat: Int,
        pirogue: Int,
    ) {
        val race = match.state
        if (!match.isHumanTurn) return
        val face = race.roll
        when {
            seat != race.turn -> refuse(Refusal.NOT_YOUR_TURN, pirogue)
            face == null -> refuse(Refusal.ROLL_FIRST, pirogue)
            else ->
                when (val reach = Rules.reach(race, pirogue, face)) {
                    is Reach.No -> refuse(reach.reason, pirogue)
                    is Reach.To -> human(Action.Move(pirogue))
                }
        }
    }

    private fun refuse(
        reason: Refusal,
        pirogue: Int?,
    ) {
        deps.feedback.refused()
        mutable.update { it.copy(refused = Refused(reason, pirogue, ++refusals), hint = null) }
    }

    private fun human(action: Action) {
        auto?.cancel()
        val outcome = match.human(action) as? Outcome.Done ?: return
        cues(scene.apply(outcome.events, deps.clock()))
        save()
        mutable.update { snapshot(it).copy(hint = null, refused = null) }
        pump()
    }

    /** Enchaîne : issue de la course, coup sans choix joué tout seul, ou tour des adversaires. */
    private fun pump() {
        if (match.isOver) {
            bots?.cancel()
            conclude()
            return
        }
        if (match.isHumanTurn) {
            mutable.update { snapshot(it).copy(thinking = null) }
            val forced = if (match.state.roll != null) Rules.forced(match.state) else null
            if (forced != null) {
                auto =
                    scope.launch {
                        delay(wait() + deps.timing.autoMs)
                        human(Action.Move(forced))
                    }
            } else if (match.state.roll == null) {
                deps.feedback.turn()
            }
            return
        }
        bots?.cancel()
        mutable.update { snapshot(it).copy(thinking = match.state.turn) }
        bots =
            scope.launch {
                val pause = if (match.state.roll == null) deps.timing.thinkMs else deps.timing.choiceMs
                delay(wait() + pause)
                val done = match.botStep() ?: return@launch
                cues(scene.apply(done.events, deps.clock()))
                if (match.isOver || match.isHumanTurn) save()
                mutable.update { snapshot(it) }
                pump()
            }
    }

    /** Temps qu'il reste avant que la scène soit au repos. */
    private fun wait(): Long = (scene.settleAt - deps.clock()).coerceIn(0, MAX_WAIT)

    private fun hint() {
        if (state.value.overlay != Overlay.None || !match.isHumanTurn) return
        deps.feedback.hint()
        match.useHint()
        save()
        mutable.update { it.copy(hint = Advisor.advise(match.state), refused = null) }
    }

    private fun restart() {
        bots?.cancel()
        auto?.cancel()
        conclusion.cancel()
        match = Match(setup.config)
        scene.reset()
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, refused = null, thinking = null) }
        pump()
    }

    private fun conclude() {
        mutable.update { snapshot(it).copy(thinking = null) }
        conclusion.present(scope, match, scene.settleAt) { overlay -> mutable.update { it.copy(overlay = overlay) } }
    }

    private fun cues(list: List<Cue>) {
        if (list.isEmpty()) return
        scope.launch {
            for (cue in list) {
                delay((cue.at - deps.clock()).coerceIn(0, MAX_WAIT))
                deps.feedback.cue(cue.kind, cue.step)
            }
        }
    }

    private fun save() = conclusion.save(match)

    private fun snapshot(previous: GameUiState): GameUiState {
        val race = match.state
        val mine = match.isHumanTurn
        val choices = if (mine && race.roll != null && Rules.forced(race) == null) Tactics.moves(race) else emptyList()
        return previous.copy(
            race = race,
            myTurn = mine,
            canRoll = mine && race.roll == null,
            choices = choices,
            lesson = setup.lesson,
            pointer = Tutor.pointer(setup.lesson, match),
            upcoming = (mode as? GameMode.Challenge)?.let { Campaign.upcoming(it.number) },
            rolls = match.rolls,
        )
    }

    private companion object {
        const val MAX_WAIT = 5_000L
    }
}
