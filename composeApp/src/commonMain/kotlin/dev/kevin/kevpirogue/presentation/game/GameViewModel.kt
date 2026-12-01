package dev.kevin.kevpirogue.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevpirogue.domain.usecase.NewSeedUseCase
import dev.kevin.kevpirogue.game.GameController
import dev.kevin.kevpirogue.game.GameDeps
import dev.kevin.kevpirogue.game.GameEvent
import dev.kevin.kevpirogue.game.GameMode
import dev.kevin.kevpirogue.game.GameUiState
import dev.kevin.kevpirogue.game.Overlay
import dev.kevin.kevpirogue.presentation.GameClock
import dev.kevin.kevpirogue.presentation.feedback.GameFeedback
import dev.kevin.kevpirogue.presentation.navigation.AppNavigator
import dev.kevin.kevpirogue.presentation.navigation.Route
import dev.kevin.kevpirogue.scene.RaceScene
import kotlinx.coroutines.flow.StateFlow

/** Une course à l'écran : le déroulé vit dans [GameController] (Kotlin pur), ici la navigation. */
class GameViewModel(
    mode: GameMode,
    deps: GameDeps,
    private val navigator: AppNavigator,
    private val feedback: GameFeedback,
    private val clock: GameClock,
    private val newSeed: NewSeedUseCase,
) : ViewModel() {
    private val controller = GameController(mode, deps, viewModelScope)

    val state: StateFlow<GameUiState> = controller.state

    val scene: RaceScene get() = controller.scene

    /** Motif de coque choisi dans le carnet. */
    val pattern: Int =
        deps.store
            .observeProgress()
            .value.hull

    fun now(): Long = clock.now()

    fun onEvent(event: GameEvent) {
        when (event) {
            GameEvent.NextClicked -> next()
            GameEvent.HomeClicked -> navigator.home()
            else -> controller.onEvent(event)
        }
    }

    /** Retour système : ouvre la pause, ou referme la fenêtre ouverte ; après la course, retour à l'accueil. */
    fun onBack() {
        when (state.value.overlay) {
            Overlay.None -> controller.onEvent(GameEvent.PauseClicked)
            Overlay.Pause -> controller.onEvent(GameEvent.ResumeClicked)
            Overlay.Journal -> controller.onEvent(GameEvent.JournalClosed)
            else -> navigator.home()
        }
    }

    fun starShown(index: Int) = feedback.star(index)

    fun chestShown() = feedback.chest()

    /** Après une victoire : défi suivant, nouvelle course libre (mêmes réglages), ou accueil après la course du jour. */
    private fun next() {
        if (state.value.overlay !is Overlay.Won) {
            navigator.home()
            return
        }
        when (val mode = controller.mode) {
            is GameMode.Challenge -> navigator.replace(Route.Game(GameMode.Challenge(mode.number + 1)))
            is GameMode.Free -> navigator.replace(Route.Game(GameMode.Free(mode.setup, newSeed())))
            is GameMode.Daily -> navigator.home()
        }
    }
}
