package dev.kevin.kevpirogue.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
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
import dev.kevin.kevpirogue.ui.theme.FleuveColors
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val border: Color,
) {
    INFO(FleuveColors.SandLine),
    ADVICE(FleuveColors.Sun),
    WARNING(FleuveColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (pourquoi le geste est refusé, l'indice demandé, la consigne du tutoriel, qui réfléchit, ce qu'il faut
 * faire, la règle qui arrive). Le ton se lit aussi à l'icône, jamais à la seule couleur du cadre.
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
            Row(
                Modifier
                    .clip(RoundedCornerShape(Dimens.cardRadius))
                    .background(FleuveColors.Paper)
                    .border(Dimens.border, message.tone.border, RoundedCornerShape(Dimens.cardRadius))
                    .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = FleuveColors.Ink, modifier = Modifier.size(Dimens.star))
                }
                Text(message.text, style = FleuveTheme.type.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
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
        refused != null -> Message(stringResource(refused.reason.text), Tone.WARNING, FleuveIcons.Lock)
        hint != null -> Message(adviceText(hint), Tone.ADVICE, FleuveIcons.Hint)
        lesson != null && state.pointer != null -> Message(stringResource(lesson.text), Tone.ADVICE, FleuveIcons.Hand)
        thinking != null ->
            Message(stringResource(Res.string.status_thinking, seatName(race.config.seats[thinking])), Tone.INFO, null)
        state.canRoll && duo ->
            Message(stringResource(Res.string.status_roll_player, seatName(race.config.seats[race.turn])), Tone.INFO, FleuveIcons.Die)
        state.canRoll -> Message(stringResource(Res.string.status_roll), Tone.INFO, FleuveIcons.Die)
        state.myTurn && roll != null && state.choices.isNotEmpty() ->
            Message(stringResource(Res.string.status_choose, roll), Tone.INFO, FleuveIcons.Pirogue)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, FleuveIcons.Hand)
        upcoming != null ->
            Message(
                stringResource(Res.string.upcoming, stringResource(upcoming.label), Campaign.introducedAt(upcoming)),
                Tone.INFO,
                FleuveIcons.Lock,
            )
        else -> null
    }
}
