package dev.kevin.kevpirogue.ui.game

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevpirogue.game.GameEvent
import dev.kevin.kevpirogue.game.GameMode
import dev.kevin.kevpirogue.game.GameUiState
import dev.kevin.kevpirogue.game.Overlay
import dev.kevin.kevpirogue.presentation.game.GameViewModel
import dev.kevin.kevpirogue.scene.RaceScene
import dev.kevin.kevpirogue.ui.components.ScreenBackground
import dev.kevin.kevpirogue.ui.components.isLowLandscape
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.Spacing
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    mode: GameMode,
    viewModel: GameViewModel = koinViewModel { parametersOf(mode) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    PlatformBackHandler(enabled = true) { viewModel.onBack() }
    GameScreenContent(
        state,
        viewModel.scene,
        viewModel::now,
        viewModel.pattern,
        viewModel::onEvent,
        viewModel::starShown,
        viewModel::chestShown,
    )
}

/**
 * L'écran de course. De haut en bas, toujours au même endroit : la barre de la course, les camps en
 * course, le bandeau de conseil (hauteur fixe : le fleuve ne bouge jamais), le fleuve, puis les outils
 * sous le pouce (téléphone couché : tout cela en colonne à gauche, le fleuve à droite). Les fenêtres
 * (pause, journal des dés, issue) s'ouvrent par-dessus, sur un voile.
 */
@Composable
fun GameScreenContent(
    state: GameUiState,
    scene: RaceScene,
    now: () -> Long,
    pattern: Int,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit = {},
    onChest: () -> Unit = {},
) {
    ScreenBackground(Modifier.testTag("ecran-partie")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val race: @Composable (Modifier) -> Unit = { modifier ->
                RaceView(state, scene, now, pattern, onEvent, modifier)
            }
            if (isLowLandscape(maxWidth, maxHeight)) {
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.width(Dimens.sideColumn).fillMaxHeight()) {
                        GameTopBar(state, onEvent)
                        SeatsRow(state)
                        MessageStrip(state, Modifier.height(Dimens.messageStripTall))
                        Spacer(Modifier.weight(1f))
                        GameToolBar(state, onEvent)
                    }
                    race(Modifier.weight(1f).fillMaxHeight().padding(Spacing.s))
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    GameTopBar(state, onEvent)
                    SeatsRow(state)
                    MessageStrip(state)
                    race(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.s))
                    GameToolBar(state, onEvent)
                }
            }
        }
        when (val overlay = state.overlay) {
            Overlay.None -> Unit
            Overlay.Pause -> PauseSheet(state, onEvent)
            Overlay.Journal -> JournalSheet(state, onEvent)
            is Overlay.Won -> WinOverlay(overlay, state, onEvent, onStar, onChest)
            is Overlay.Lost -> LostOverlay(overlay, onEvent)
        }
    }
}
