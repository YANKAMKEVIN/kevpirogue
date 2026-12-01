package dev.kevin.kevpirogue.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.presentation.setup.SetupEvent
import dev.kevin.kevpirogue.presentation.setup.SetupUiState
import dev.kevin.kevpirogue.presentation.setup.SetupViewModel
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.back
import dev.kevin.kevpirogue.resources.game_duo
import dev.kevin.kevpirogue.resources.game_free
import dev.kevin.kevpirogue.resources.setup_duo_text
import dev.kevin.kevpirogue.resources.setup_length
import dev.kevin.kevpirogue.resources.setup_long
import dev.kevin.kevpirogue.resources.setup_opponents
import dev.kevin.kevpirogue.resources.setup_play
import dev.kevin.kevpirogue.resources.setup_resume
import dev.kevin.kevpirogue.resources.setup_rules
import dev.kevin.kevpirogue.resources.setup_score
import dev.kevin.kevpirogue.resources.setup_short
import dev.kevin.kevpirogue.ui.components.AppButton
import dev.kevin.kevpirogue.ui.components.ButtonStyle
import dev.kevin.kevpirogue.ui.components.FleuveIcons
import dev.kevin.kevpirogue.ui.components.MenuScaffold
import dev.kevin.kevpirogue.ui.components.Panel
import dev.kevin.kevpirogue.ui.components.Portrait
import dev.kevin.kevpirogue.ui.text.blurb
import dev.kevin.kevpirogue.ui.text.label
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveColors
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SetupScreen(
    duo: Boolean,
    viewModel: SetupViewModel = koinViewModel { parametersOf(duo) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SetupScreenContent(state, viewModel::onEvent)
}

/**
 * La course libre : qui pagaie contre toi (du plus tendre au plus redoutable) et la longueur de la
 * course. Toutes les règles sont en jeu. « Au départ ! » lance une nouvelle course, graine neuve.
 */
@Composable
fun SetupScreenContent(
    state: SetupUiState,
    onEvent: (SetupEvent) -> Unit,
) {
    val setup = state.setup
    val title = stringResource(if (setup.duo) Res.string.game_duo else Res.string.game_free)
    MenuScaffold(title, stringResource(Res.string.back), { onEvent(SetupEvent.BackClicked) }, "ecran-course") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            if (setup.duo) Text(stringResource(Res.string.setup_duo_text), style = FleuveTheme.type.body)
            Panel(Modifier.fillMaxWidth()) {
                Heading(stringResource(Res.string.setup_opponents))
                Opponent.entries.forEach { opponent ->
                    val seated = opponent in setup.opponents
                    OpponentRow(opponent, seated, enabled = seated || state.canAdd) { onEvent(SetupEvent.OpponentToggled(opponent)) }
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Heading(stringResource(Res.string.setup_length))
                LengthRow(stringResource(Res.string.setup_short), setup.pirogues == RaceSetup.SHORT, RaceSetup.SHORT, onEvent)
                LengthRow(stringResource(Res.string.setup_long), setup.pirogues == RaceSetup.LONG, RaceSetup.LONG, onEvent)
            }
            Text(stringResource(Res.string.setup_rules), style = FleuveTheme.type.label)
            if (!setup.duo && state.played > 0) {
                Text(
                    stringResource(Res.string.setup_score, state.wins, state.played),
                    style = FleuveTheme.type.label,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AppButton(
                stringResource(Res.string.setup_play),
                { onEvent(SetupEvent.PlayClicked) },
                Modifier.fillMaxWidth().testTag("depart"),
                ButtonStyle.PRIMARY,
            )
            if (state.canResume) {
                AppButton(
                    stringResource(Res.string.setup_resume),
                    { onEvent(SetupEvent.ResumeClicked) },
                    Modifier.fillMaxWidth().testTag("reprendre-course"),
                    small = true,
                )
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, style = FleuveTheme.type.heading, modifier = Modifier.semantics { heading() })
}

/** Un adversaire : portrait, nom, façon de jouer ; assis ou non (case cochée, pas seulement colorée). */
@Composable
private fun OpponentRow(
    opponent: Opponent,
    seated: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (seated) FleuveColors.SandDeep else FleuveColors.Paper)
            .border(Dimens.border, if (seated) FleuveColors.Action else FleuveColors.SandLine, shape)
            .toggleable(seated, enabled = enabled, role = Role.Checkbox) { onToggle() }
            .padding(Spacing.s)
            .testTag("adversaire-${opponent.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Portrait(opponent, Modifier.size(Dimens.portraitSmall))
        Column(Modifier.weight(1f)) {
            Text(stringResource(opponent.label), style = FleuveTheme.type.bodyStrong)
            Text(stringResource(opponent.blurb), style = FleuveTheme.type.label)
        }
        if (seated) Icon(FleuveIcons.Check, contentDescription = null, tint = FleuveColors.Action, modifier = Modifier.size(Dimens.icon))
    }
}

/** Une longueur de course : bouton radio (rond plein si choisi, pas seulement coloré). */
@Composable
private fun LengthRow(
    label: String,
    chosen: Boolean,
    pirogues: Int,
    onEvent: (SetupEvent) -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.minTarget)
            .clip(shape)
            .background(if (chosen) FleuveColors.SandDeep else FleuveColors.Paper)
            .border(Dimens.border, if (chosen) FleuveColors.Action else FleuveColors.SandLine, shape)
            .selectable(chosen, role = Role.RadioButton) { onEvent(SetupEvent.PiroguesChosen(pirogues)) }
            .padding(horizontal = Spacing.s)
            .testTag("pirogues-$pirogues"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(label, style = FleuveTheme.type.bodyStrong, modifier = Modifier.weight(1f))
        if (chosen) Icon(FleuveIcons.Check, contentDescription = null, tint = FleuveColors.Action, modifier = Modifier.size(Dimens.icon))
    }
}
