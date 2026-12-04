package dev.kevin.kevpirogue.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.rules.Dice
import dev.kevin.kevpirogue.game.GameEvent
import dev.kevin.kevpirogue.game.GameUiState
import dev.kevin.kevpirogue.game.Overlay
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.journal_close
import dev.kevin.kevpirogue.resources.journal_count
import dev.kevin.kevpirogue.resources.journal_counts
import dev.kevin.kevpirogue.resources.journal_empty
import dev.kevin.kevpirogue.resources.journal_rolls
import dev.kevin.kevpirogue.resources.journal_text
import dev.kevin.kevpirogue.resources.journal_title
import dev.kevin.kevpirogue.resources.lost_replay
import dev.kevin.kevpirogue.resources.lost_title
import dev.kevin.kevpirogue.resources.pause_base_rule
import dev.kevin.kevpirogue.resources.pause_home
import dev.kevin.kevpirogue.resources.pause_restart
import dev.kevin.kevpirogue.resources.pause_resume
import dev.kevin.kevpirogue.resources.pause_rules
import dev.kevin.kevpirogue.resources.pause_saved
import dev.kevin.kevpirogue.resources.pause_title
import dev.kevin.kevpirogue.resources.seed_line
import dev.kevin.kevpirogue.ui.components.AppButton
import dev.kevin.kevpirogue.ui.components.ButtonStyle
import dev.kevin.kevpirogue.ui.components.Panel
import dev.kevin.kevpirogue.ui.components.Portrait
import dev.kevin.kevpirogue.ui.text.label
import dev.kevin.kevpirogue.ui.text.text
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Voile sombre qui arrête les touchers : le fleuve reste visible dessous, à sa place. */
@Composable
fun Scrim(
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(ProueColors.Voile)
            .pointerInput(onDismiss) { detectTapGestures { onDismiss?.invoke() } },
        content = content,
    )
}

/** Fenêtre centrée sur le voile, de largeur bornée ; elle défile si l'écran est trop bas (téléphone couché). */
@Composable
private fun CenterPanel(
    tag: String,
    onDismiss: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scrim(Modifier.testTag(tag), onDismiss = onDismiss) {
        Box(
            Modifier
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.xl),
        ) {
            Panel(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) { content() }
        }
    }
}

@Composable
private fun Title(text: String) {
    Text(text, style = FleuveTheme.type.title, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().semantics { heading() })
}

@Composable
private fun Body(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = FleuveTheme.type.body, textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth())
}

/**
 * Pause : reprendre est le geste évident, en premier (toucher à côté reprend aussi) ; les règles en jeu
 * sont rappelées dessous.
 */
@Composable
fun PauseSheet(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    CenterPanel("pause-fenetre", onDismiss = { onEvent(GameEvent.ResumeClicked) }) {
        Title(stringResource(Res.string.pause_title))
        Body(stringResource(Res.string.pause_saved))
        AppButton(
            stringResource(Res.string.pause_resume),
            { onEvent(GameEvent.ResumeClicked) },
            Modifier.fillMaxWidth().testTag("reprendre"),
            ButtonStyle.PRIMARY,
        )
        AppButton(stringResource(Res.string.pause_restart), { onEvent(GameEvent.RestartClicked) }, Modifier.fillMaxWidth(), small = true)
        AppButton(
            stringResource(Res.string.pause_home),
            { onEvent(GameEvent.HomeClicked) },
            Modifier.fillMaxWidth().testTag("accueil"),
            small = true,
        )
        Text(stringResource(Res.string.pause_rules), style = FleuveTheme.type.bodyStrong)
        Text("• " + stringResource(Res.string.pause_base_rule), style = FleuveTheme.type.label)
        Rule.entries.filter { it in state.race.config.rules }.forEach {
            Text("• " + stringResource(it.label) + " : " + stringResource(it.text), style = FleuveTheme.type.label)
        }
        SeedLine(state.seed, state.fingerprint)
    }
}

/**
 * Le journal des dés : tous les lancers de la course dans l'ordre (qui, quelle face), combien de fois
 * chaque face est sortie, et la graine qui permet de rejouer exactement les mêmes dés.
 */
@Composable
fun JournalSheet(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    CenterPanel("journal-fenetre", onDismiss = { onEvent(GameEvent.JournalClosed) }) {
        Title(stringResource(Res.string.journal_title))
        Body(stringResource(Res.string.journal_text))
        Text(stringResource(Res.string.journal_rolls), style = FleuveTheme.type.bodyStrong)
        if (state.rolls.isEmpty()) {
            Text(stringResource(Res.string.journal_empty), style = FleuveTheme.type.label)
        } else {
            DiceRow(state.rolls.takeLast(JOURNAL_LAST).map { it.face to state.race.camp(it.seat) })
        }
        Text(stringResource(Res.string.journal_counts), style = FleuveTheme.type.bodyStrong)
        val counts = Dice.counts(state.rolls.map { it.face })
        Text(
            counts.mapIndexed { i, n -> stringResource(Res.string.journal_count, i + 1, n) }.joinToString(" · "),
            style = FleuveTheme.type.label,
            modifier = Modifier.testTag("journal-comptes"),
        )
        AppButton(
            stringResource(Res.string.journal_close),
            { onEvent(GameEvent.JournalClosed) },
            Modifier.fillMaxWidth().testTag("journal-fermer"),
            ButtonStyle.PRIMARY,
        )
        SeedLine(state.seed, state.fingerprint)
    }
}

/**
 * Échec : court, expliqué, sans punition. Qui a gagné, la leçon à retenir, et la même course se rejoue
 * en un toucher (la graine est affichée : on peut aussi la noter).
 */
@Composable
fun LostOverlay(
    overlay: Overlay.Lost,
    onEvent: (GameEvent) -> Unit,
) {
    Scrim(Modifier.testTag("echec")) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(Spacing.l)
                .padding(bottom = Spacing.xxl)
                .widthIn(max = Dimens.contentMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Portrait(overlay.winner, Modifier.size(Dimens.portrait))
            Panel(Modifier.fillMaxWidth()) {
                Title(stringResource(Res.string.lost_title, stringResource(overlay.winner.label)))
                Body(stringResource(overlay.tip.text), Modifier.padding(bottom = Spacing.s))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    AppButton(
                        stringResource(Res.string.lost_replay),
                        { onEvent(GameEvent.RestartClicked) },
                        Modifier.fillMaxWidth().testTag("rejouer"),
                        ButtonStyle.PRIMARY,
                    )
                    AppButton(
                        stringResource(Res.string.pause_home),
                        { onEvent(GameEvent.HomeClicked) },
                        Modifier.fillMaxWidth().testTag("echec-accueil"),
                        ButtonStyle.GHOST,
                        small = true,
                    )
                }
                SeedLine(overlay.seed, overlay.fingerprint)
            }
        }
    }
}

/** La graine et l'empreinte des dés de la course : de quoi la rejouer et vérifier qu'elle n'a pas été arrangée. */
@Composable
fun SeedLine(
    seed: Long,
    fingerprint: String,
) {
    Text(
        stringResource(Res.string.seed_line, seed.toString(), fingerprint),
        style = FleuveTheme.type.caption,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().testTag("graine"),
    )
}

private const val JOURNAL_LAST = 30
