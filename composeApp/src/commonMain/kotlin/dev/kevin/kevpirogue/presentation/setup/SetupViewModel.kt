package dev.kevin.kevpirogue.presentation.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.campaign.FreeRace
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.usecase.NewSeedUseCase
import dev.kevin.kevpirogue.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveSetupUseCase
import dev.kevin.kevpirogue.game.GameMode
import dev.kevin.kevpirogue.presentation.navigation.AppNavigator
import dev.kevin.kevpirogue.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class SetupUiState(
    val setup: RaceSetup,
    /** Une course libre de ce genre (seul ou à deux) est en cours : on peut la reprendre. */
    val canResume: Boolean = false,
    /** On peut encore ajouter un adversaire. */
    val canAdd: Boolean = true,
    /** Courses libres gagnées et jouées contre les adversaires. */
    val wins: Int = 0,
    val played: Int = 0,
)

sealed interface SetupEvent {
    data class OpponentToggled(
        val opponent: Opponent,
    ) : SetupEvent

    data class PiroguesChosen(
        val pirogues: Int,
    ) : SetupEvent

    data object PlayClicked : SetupEvent

    data object ResumeClicked : SetupEvent

    data object BackClicked : SetupEvent
}

/** La course libre : choisir ses adversaires (ou jouer à deux) et la longueur de la course. */
class SetupViewModel(
    private val duo: Boolean,
    observeProgress: ObserveProgressUseCase,
    private val saveSetup: SaveSetupUseCase,
    private val newSeed: NewSeedUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val progress = observeProgress()

    val state: StateFlow<SetupUiState> =
        progress
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(progress.value))

    fun onEvent(event: SetupEvent) {
        val setup = state.value.setup
        when (event) {
            is SetupEvent.OpponentToggled -> saveSetup(FreeRace.toggle(setup, event.opponent))
            is SetupEvent.PiroguesChosen -> saveSetup(setup.copy(pirogues = event.pirogues))
            SetupEvent.PlayClicked -> navigator.replace(Route.Game(GameMode.Free(setup, newSeed())))
            SetupEvent.ResumeClicked ->
                progress.value.race?.takeIf { it.setup.duo == duo }?.let {
                    navigator.replace(Route.Game(GameMode.Free(it.setup, it.seed)))
                }
            SetupEvent.BackClicked -> navigator.back()
        }
    }

    private fun toUiState(p: Progress): SetupUiState {
        val setup = if (duo) p.duo else p.solo
        val max = Campaign.MAX_OPPONENTS - if (duo) 1 else 0
        return SetupUiState(
            setup = setup,
            canResume = p.race?.setup?.duo == duo,
            canAdd = setup.opponents.size < max,
            wins = p.raceWins,
            played = p.racePlayed,
        )
    }
}
