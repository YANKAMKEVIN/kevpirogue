package dev.kevin.kevpirogue.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.presentation.home.HomeEvent
import dev.kevin.kevpirogue.presentation.home.HomeUiState
import dev.kevin.kevpirogue.presentation.home.HomeViewModel
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.album_title
import dev.kevin.kevpirogue.resources.app_title
import dev.kevin.kevpirogue.resources.chest_in
import dev.kevin.kevpirogue.resources.game_beyond
import dev.kevin.kevpirogue.resources.game_challenge
import dev.kevin.kevpirogue.resources.game_daily
import dev.kevin.kevpirogue.resources.game_duo
import dev.kevin.kevpirogue.resources.game_free
import dev.kevin.kevpirogue.resources.home_daily_done
import dev.kevin.kevpirogue.resources.home_daily_locked
import dev.kevin.kevpirogue.resources.home_play
import dev.kevin.kevpirogue.resources.pause_resume
import dev.kevin.kevpirogue.resources.settings_title
import dev.kevin.kevpirogue.resources.stars
import dev.kevin.kevpirogue.resources.streak
import dev.kevin.kevpirogue.resources.upcoming
import dev.kevin.kevpirogue.ui.components.AppButton
import dev.kevin.kevpirogue.ui.components.ButtonStyle
import dev.kevin.kevpirogue.ui.components.FleuveIcons
import dev.kevin.kevpirogue.ui.components.IconButton
import dev.kevin.kevpirogue.ui.components.LocalUiFeedback
import dev.kevin.kevpirogue.ui.components.ProgressGauge
import dev.kevin.kevpirogue.ui.components.ScreenBackground
import dev.kevin.kevpirogue.ui.components.isLowLandscape
import dev.kevin.kevpirogue.ui.components.pulse
import dev.kevin.kevpirogue.ui.proue.Embarcation
import dev.kevin.kevpirogue.ui.proue.Fanion
import dev.kevin.kevpirogue.ui.proue.PagaieDebout
import dev.kevin.kevpirogue.ui.proue.Peinture
import dev.kevin.kevpirogue.ui.text.label
import dev.kevin.kevpirogue.ui.text.stageName
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil : la pirogue peinte qui porte le nom du jeu et Bouba, l'étape en cours et sa corde à nœuds
 * jusqu'au prochain coffre, puis une seule grande pagaie, sous le pouce, qui lance le prochain défi.
 * Les autres façons de jouer (course du jour, course libre, à deux) sont trois petites pagaies plantées
 * dessous. Téléphone couché : la pirogue et l'étape à gauche, les pagaies à droite.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    ScreenBackground(Modifier.testTag("ecran-accueil")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (isLowLandscape(maxWidth, maxHeight)) {
                Column(Modifier.fillMaxSize()) {
                    TopRow(state, onEvent)
                    Row(
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
                    ) {
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Column(
                                Modifier.verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Spacing.s),
                            ) {
                                Embarcation(stringResource(Res.string.app_title))
                                Journey(state)
                            }
                        }
                        Column(
                            Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
                        ) {
                            PlayPaddle(state, onEvent)
                            Modes(state, onEvent)
                        }
                    }
                }
            } else {
                val buttonTop = maxHeight * BUTTON_AT
                Column(Modifier.fillMaxWidth().height(buttonTop), horizontalAlignment = Alignment.CenterHorizontally) {
                    TopRow(state, onEvent)
                    Column(
                        Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
                    ) {
                        Embarcation(stringResource(Res.string.app_title))
                        Journey(state)
                    }
                }
                Column(
                    Modifier.align(Alignment.TopCenter).offset(y = buttonTop).padding(horizontal = Spacing.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    PlayPaddle(state, onEvent)
                    Modes(state, onEvent)
                }
            }
        }
    }
}

/** La grande pagaie : le prochain défi (ou la course en cours), qui bat doucement tant qu'on n'a jamais joué. */
@Composable
private fun PlayPaddle(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val beat by pulse(active = state.level == 1 && !state.inProgress)
    AppButton(
        stringResource(if (state.inProgress) Res.string.pause_resume else Res.string.home_play),
        { onEvent(HomeEvent.PlayClicked) },
        Modifier
            .widthIn(min = Dimens.buttonMinWidth, max = Dimens.menuMaxWidth)
            .fillMaxWidth()
            .testTag("jouer")
            .graphicsLayer {
                scaleX = 1f + beat * PLAY_GROW
                scaleY = 1f + beat * PLAY_GROW
            },
        ButtonStyle.PRIMARY,
        caption = stringResource(Res.string.game_challenge, state.level),
    )
}

/** Le fanion des étoiles à gauche ; carnet de route et réglages à droite. */
@Composable
private fun TopRow(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val starsLabel = pluralStringResource(Res.plurals.stars, state.stars, state.stars)
    Row(
        Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Fanion(FleuveIcons.Star, "${state.stars}", Modifier.clearAndSetSemantics { contentDescription = starsLabel })
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
            IconButton(
                FleuveIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.testTag("carnet"),
            )
            IconButton(
                FleuveIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.testTag("reglages"),
            )
        }
    }
}

/** Où en est la campagne : l'étape en cours, la corde à nœuds jusqu'au prochain coffre, la règle qui arrive. */
@Composable
private fun Journey(state: HomeUiState) {
    Column(
        Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().padding(horizontal = Spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        val beyond = state.level > Campaign.LEVELS
        Text(
            stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)),
            style = FleuveTheme.type.heading.copy(color = ProueColors.Frise),
            textAlign = TextAlign.Center,
        )
        if (!beyond) {
            ProgressGauge((Campaign.STAGE - state.toChest) / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth(GAUGE_WIDTH))
            Text(
                pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest),
                style = FleuveTheme.type.label.copy(color = ProueColors.Chaux),
            )
        }
        state.nextRule?.let {
            Text(
                stringResource(Res.string.upcoming, stringResource(it.label), Campaign.introducedAt(it)),
                style = FleuveTheme.type.label,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Les autres façons de jouer, en petites pagaies : la course du jour (fermée au début), la course libre, à deux. */
@Composable
private fun Modes(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        val daily =
            when {
                !state.dailyOpen -> stringResource(Res.string.home_daily_locked, HomeViewModel.DAILY_FROM)
                state.dailyDone -> stringResource(Res.string.home_daily_done)
                state.streak > 0 -> pluralStringResource(Res.plurals.streak, state.streak, state.streak)
                else -> stringResource(Res.string.game_daily)
            }
        Mode(
            if (state.dailyOpen) FleuveIcons.Calendar else FleuveIcons.Lock,
            daily,
            "jour",
            if (state.dailyOpen) Peinture.JAUNE else Peinture.BRUTE,
            enabled = state.dailyOpen && !state.dailyDone,
        ) { onEvent(HomeEvent.DailyClicked) }
        Mode(FleuveIcons.Pirogue, stringResource(Res.string.game_free), "libre", Peinture.BLEUE) { onEvent(HomeEvent.FreeClicked) }
        Mode(FleuveIcons.Duo, stringResource(Res.string.game_duo), "deux", Peinture.ROUGE) { onEvent(HomeEvent.DuoClicked) }
    }
}

/** Une petite pagaie de mode, son nom dessous (jamais l'icône seule). */
@Composable
private fun Mode(
    icon: ImageVector,
    label: String,
    tag: String,
    paint: Peinture,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        Modifier.widthIn(min = Dimens.toolWidth, max = Dimens.toolWidth * 1.4f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        val feedback = LocalUiFeedback.current
        PagaieDebout(
            icon,
            label,
            paint,
            {
                feedback()
                onClick()
            },
            Modifier.testTag(tag),
            enabled = enabled,
        )
        Text(
            label,
            style = FleuveTheme.type.label.copy(color = ProueColors.Chaux),
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val BUTTON_AT = 0.73f
private const val GAUGE_WIDTH = 0.8f
private const val PLAY_GROW = 0.04f
