package dev.kevin.kevpirogue.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.game.GameEvent
import dev.kevin.kevpirogue.game.GameMode
import dev.kevin.kevpirogue.game.GameUiState
import dev.kevin.kevpirogue.game.Overlay
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.chest_in
import dev.kevin.kevpirogue.resources.game_challenge
import dev.kevin.kevpirogue.resources.pause_home
import dev.kevin.kevpirogue.resources.stars
import dev.kevin.kevpirogue.resources.streak
import dev.kevin.kevpirogue.resources.win_chest_open
import dev.kevin.kevpirogue.resources.win_continue
import dev.kevin.kevpirogue.resources.win_duo
import dev.kevin.kevpirogue.resources.win_new_race
import dev.kevin.kevpirogue.resources.win_praise_3
import dev.kevin.kevpirogue.resources.win_praise_hints
import dev.kevin.kevpirogue.resources.win_praise_lost
import dev.kevin.kevpirogue.resources.win_taken
import dev.kevin.kevpirogue.resources.win_unlock
import dev.kevin.kevpirogue.ui.components.AppButton
import dev.kevin.kevpirogue.ui.components.ButtonStyle
import dev.kevin.kevpirogue.ui.components.FleuveIcons
import dev.kevin.kevpirogue.ui.components.LocalAnimated
import dev.kevin.kevpirogue.ui.components.MAX_STARS
import dev.kevin.kevpirogue.ui.components.Mood
import dev.kevin.kevpirogue.ui.components.Panel
import dev.kevin.kevpirogue.ui.components.ProgressGauge
import dev.kevin.kevpirogue.ui.components.isLowLandscape
import dev.kevin.kevpirogue.ui.proue.Embarcation
import dev.kevin.kevpirogue.ui.text.label
import dev.kevin.kevpirogue.ui.text.stageName
import dev.kevin.kevpirogue.ui.text.victoryTitle
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Victoire. La pagaie du « défi suivant » est là tout de suite, sous le pouce : la fête (la pirogue de
 * l'accueil revient, le titre gagné peint sur sa coque et Bouba bras levés dedans ; étoiles qui tombent
 * une à une, confettis aux couleurs des camps) se joue autour sans faire attendre. Téléphone couché :
 * la pirogue à gauche, le bilan et les pagaies à droite.
 */
@Composable
fun WinOverlay(
    overlay: Overlay.Won,
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit,
    onChest: () -> Unit,
) {
    val mode = state.mode
    val duo = mode is GameMode.Free && mode.setup.duo
    val animated = LocalAnimated.current
    var shown by remember { mutableIntStateOf(if (animated) 0 else overlay.stars) }
    LaunchedEffect(Unit) {
        if (animated) {
            repeat(overlay.stars) { i ->
                delay(STAGGER_MS)
                shown = i + 1
                onStar(i)
            }
            delay(STAGGER_MS)
        }
        if (overlay.chest >= 0) onChest()
    }
    Scrim(Modifier.testTag("victoire")) {
        if (animated) Confetti(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val title = stringResource(victoryTitle(overlay.title))
            if (isLowLandscape(maxWidth, maxHeight)) {
                Row(
                    Modifier.fillMaxSize().padding(Spacing.l),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Embarcation(title, Modifier.weight(1f), Mood.CHEER)
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        if (!duo) Stars(overlay.stars, shown)
                        Summary(overlay, duo)
                        WinButtons(mode, onEvent, Modifier)
                    }
                }
            } else {
                val buttonTop = maxHeight * BUTTON_AT
                Column(
                    Modifier
                        .fillMaxWidth()
                        .height(buttonTop)
                        .padding(horizontal = Spacing.l)
                        .padding(top = Spacing.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
                ) {
                    Embarcation(title, mood = Mood.CHEER)
                    if (!duo) Stars(overlay.stars, shown)
                    Summary(overlay, duo)
                }
                WinButtons(mode, onEvent, Modifier.align(Alignment.TopCenter).offset(y = buttonTop))
            }
        }
    }
}

/** Le bilan sur une planche : qui a gagné à deux, sinon ce que la victoire rapporte ; puis la graine. */
@Composable
private fun Summary(
    overlay: Overlay.Won,
    duo: Boolean,
) {
    Panel(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) {
        if (duo) {
            Text(
                stringResource(Res.string.win_duo, overlay.human + 1),
                style = FleuveTheme.type.bodyStrong,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Rewards(overlay)
        }
        SeedLine(overlay.seed, overlay.fingerprint)
    }
}

/** Sous le pouce : la suite (défi suivant, nouvelle course ou retour de la course du jour), et l'accueil. */
@Composable
private fun WinButtons(
    mode: GameMode,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        AppButton(
            when (mode) {
                is GameMode.Challenge -> stringResource(Res.string.game_challenge, mode.number + 1)
                is GameMode.Daily -> stringResource(Res.string.win_continue)
                is GameMode.Free -> stringResource(Res.string.win_new_race)
            },
            { onEvent(GameEvent.NextClicked) },
            Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("suivant"),
            ButtonStyle.PRIMARY,
        )
        if (mode !is GameMode.Daily) {
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.testTag("victoire-accueil"),
                ButtonStyle.GHOST,
                small = true,
            )
        }
    }
}

/** Les étoiles gagnées tombent une à une, avec un rebond ; les autres restent creuses. */
@Composable
private fun Stars(
    earned: Int,
    shown: Int,
) {
    val label = pluralStringResource(Res.plurals.stars, earned, earned)
    Row(Modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        repeat(MAX_STARS) { i ->
            val lit = i < shown
            val scale = remember { Animatable(1f) }
            LaunchedEffect(lit) {
                if (lit) {
                    scale.snapTo(POP_FROM)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
            }
            Icon(
                FleuveIcons.Star,
                contentDescription = null,
                tint = if (lit) ProueColors.Frise else ProueColors.Chaux.copy(alpha = EMPTY_STAR),
                modifier =
                    Modifier.size(starSize(i)).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
            )
        }
    }
}

private fun starSize(index: Int): Dp = if (index == 1) Dimens.starBig else Dimens.starBig * SIDE_STAR

/** Ce que la victoire rapporte : la phrase sur la performance, puis la prochaine récompense, toujours visible. */
@Composable
private fun Rewards(overlay: Overlay.Won) {
    Text(
        when {
            overlay.stars == MAX_STARS -> stringResource(Res.string.win_praise_3, overlay.rolls)
            overlay.hints > 0 -> stringResource(Res.string.win_praise_hints, overlay.rolls)
            else -> stringResource(Res.string.win_praise_lost, overlay.rolls)
        },
        style = FleuveTheme.type.bodyStrong,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    if (overlay.taken > 0) {
        Text(
            pluralStringResource(Res.plurals.win_taken, overlay.taken, overlay.taken),
            style = FleuveTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    when {
        overlay.chest >= 0 ->
            Text(
                stringResource(Res.string.win_chest_open, stringResource(stageName(overlay.chest))),
                style = FleuveTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("coffre"),
            )
        overlay.toChest > 0 -> {
            ProgressGauge((Campaign.STAGE - overlay.toChest) / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
            Text(
                pluralStringResource(Res.plurals.chest_in, overlay.toChest, overlay.toChest),
                style = FleuveTheme.type.label,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    overlay.unlocks?.let {
        Text(
            stringResource(Res.string.win_unlock, stringResource(it.label)),
            style = FleuveTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (overlay.streak > 0) {
        Text(
            pluralStringResource(Res.plurals.streak, overlay.streak, overlay.streak),
            style = FleuveTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val STAGGER_MS = 300L
private const val BUTTON_AT = 0.73f
private const val POP_FROM = 0.2f
private const val EMPTY_STAR = 0.35f
private const val SIDE_STAR = 0.8f
