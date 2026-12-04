package dev.kevin.kevpirogue.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.model.Seat
import dev.kevin.kevpirogue.game.GameUiState
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.status_choose
import dev.kevin.kevpirogue.resources.status_roll
import dev.kevin.kevpirogue.resources.status_roll_player
import dev.kevin.kevpirogue.resources.status_thinking
import dev.kevin.kevpirogue.resources.upcoming
import dev.kevin.kevpirogue.ui.components.FleuveIcons
import dev.kevin.kevpirogue.ui.text.adviceText
import dev.kevin.kevpirogue.ui.text.label
import dev.kevin.kevpirogue.ui.text.seatName
import dev.kevin.kevpirogue.ui.text.text
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.Spacing
import dev.kevin.kit.ui.skin.LocalGameSkin
import dev.kevin.kit.ui.skin.NoticeTone
import org.jetbrains.compose.resources.stringResource

private class Message(
    val text: String,
    val tone: NoticeTone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (pourquoi le geste est refusé, l'indice demandé, la consigne du tutoriel, qui réfléchit, ce qu'il faut
 * faire, la règle qui arrive). C'est la consigne de l'habillage (une banderole) ; le ton se lit aussi à
 * l'icône, jamais à la seule couleur.
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            LocalGameSkin.current.Notice(
                message.text,
                message.tone,
                message.icon,
                Modifier.testTag("conseil").semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val race = state.race
    val refused = state.refused
    val hint = state.hint
    val lesson = state.lesson
    val thinking = state.thinking
    val upcoming = state.upcoming
    val roll = race.roll
    val duo = race.config.seats.count { it is Seat.Human } > 1
    return when {
        refused != null -> Message(stringResource(refused.reason.text), NoticeTone.WARNING, FleuveIcons.Lock)
        hint != null -> Message(adviceText(hint), NoticeTone.ADVICE, FleuveIcons.Hint)
        lesson != null && state.pointer != null -> Message(stringResource(lesson.text), NoticeTone.ADVICE, FleuveIcons.Hand)
        thinking != null ->
            Message(stringResource(Res.string.status_thinking, seatName(race.config.seats[thinking])), NoticeTone.INFO, null)
        state.canRoll && duo ->
            Message(stringResource(Res.string.status_roll_player, seatName(race.config.seats[race.turn])), NoticeTone.INFO, FleuveIcons.Die)
        state.canRoll -> Message(stringResource(Res.string.status_roll), NoticeTone.INFO, FleuveIcons.Die)
        state.myTurn && roll != null && state.choices.isNotEmpty() ->
            Message(stringResource(Res.string.status_choose, roll), NoticeTone.INFO, FleuveIcons.Pirogue)
        lesson != null -> Message(stringResource(lesson.text), NoticeTone.ADVICE, FleuveIcons.Hand)
        upcoming != null ->
            Message(
                stringResource(Res.string.upcoming, stringResource(upcoming.label), Campaign.introducedAt(upcoming)),
                NoticeTone.INFO,
                FleuveIcons.Lock,
            )
        else -> null
    }
}
