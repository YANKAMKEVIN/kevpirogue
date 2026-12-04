package dev.kevin.kevpirogue.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.model.Seat
import dev.kevin.kevpirogue.domain.model.Status
import dev.kevin.kevpirogue.domain.rules.Track
import dev.kevin.kevpirogue.game.GameEvent
import dev.kevin.kevpirogue.game.GameMode
import dev.kevin.kevpirogue.game.GameUiState
import dev.kevin.kevpirogue.game.Overlay
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.game_beyond
import dev.kevin.kevpirogue.resources.game_challenge
import dev.kevin.kevpirogue.resources.game_daily
import dev.kevin.kevpirogue.resources.game_duo
import dev.kevin.kevpirogue.resources.game_free
import dev.kevin.kevpirogue.resources.game_hard
import dev.kevin.kevpirogue.resources.game_pause
import dev.kevin.kevpirogue.resources.game_pirogues
import dev.kevin.kevpirogue.resources.seat_label
import dev.kevin.kevpirogue.resources.seat_turn
import dev.kevin.kevpirogue.resources.tool_hint
import dev.kevin.kevpirogue.resources.tool_journal
import dev.kevin.kevpirogue.resources.tool_restart
import dev.kevin.kevpirogue.resources.you
import dev.kevin.kevpirogue.ui.components.FleuveIcons
import dev.kevin.kevpirogue.ui.components.IconButton
import dev.kevin.kevpirogue.ui.components.LocalUiFeedback
import dev.kevin.kevpirogue.ui.components.Portrait
import dev.kevin.kevpirogue.ui.proue.CoqueDeCamp
import dev.kevin.kevpirogue.ui.proue.Frise
import dev.kevin.kevpirogue.ui.proue.Objet
import dev.kevin.kevpirogue.ui.proue.ObjetDeBord
import dev.kevin.kevpirogue.ui.text.label
import dev.kevin.kevpirogue.ui.text.seatName
import dev.kevin.kevpirogue.ui.text.stageName
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveColors
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import dev.kevin.kevpirogue.ui.theme.colors
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Barre du haut : pause à gauche, la course au centre, recommencer à droite ; la frise des coques la souligne. */
@Composable
fun GameTopBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    Column {
        TopBarRow(state, onEvent)
        Frise()
    }
}

@Composable
private fun TopBarRow(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m)) {
        IconButton(
            FleuveIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.CenterStart).testTag("pause"),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            val (title, subtitle) = titles(state)
            Text(
                title,
                style = FleuveTheme.type.number.copy(color = ProueColors.Frise),
                maxLines = 1,
                modifier = Modifier.semantics { heading() },
            )
            Text(subtitle, style = FleuveTheme.type.label.copy(color = ProueColors.Chaux), maxLines = 1)
        }
        IconButton(
            FleuveIcons.Restart,
            stringResource(Res.string.tool_restart),
            { onEvent(GameEvent.RestartClicked) },
            Modifier.align(Alignment.CenterEnd).testTag("recommencer"),
            enabled = state.overlay == Overlay.None,
        )
    }
}

/** Titre et sous-titre de la course selon le mode. */
@Composable
private fun titles(state: GameUiState): Pair<String, String> {
    val pirogues = state.race.config.pirogues
    val size = pluralStringResource(Res.plurals.game_pirogues, pirogues, pirogues)
    return when (val mode = state.mode) {
        is GameMode.Challenge -> {
            val n = mode.number
            stringResource(Res.string.game_challenge, n) to
                when {
                    n > Campaign.LEVELS -> stringResource(Res.string.game_beyond)
                    Campaign.isHard(n) -> stringResource(Res.string.game_hard)
                    else -> stringResource(stageName(Campaign.stage(n)))
                }
        }
        is GameMode.Daily -> stringResource(Res.string.game_daily) to size
        is GameMode.Free -> stringResource(if (mode.setup.duo) Res.string.game_duo else Res.string.game_free) to size
    }
}

/**
 * Les camps en course, de gauche à droite dans l'ordre du jeu, chacun sur sa petite coque : portrait,
 * emblème, nom et pirogues arrivées. La coque de celui dont c'est le tour est peinte en bleu et cerclée
 * de jaune (et le lecteur d'écran le dit).
 */
@Composable
fun SeatsRow(state: GameUiState) {
    val race = state.race
    // À quatre camps, les coques se serrent : portrait plus petit, poupe plus courte, le nom garde sa place.
    val compact = race.config.seats.size > COMPACT_FROM
    val portrait = if (compact) Dimens.seatPortraitSmall else Dimens.seatPortrait
    Row(
        Modifier
            .fillMaxWidth()
            .height(Dimens.seatsRow)
            .padding(horizontal = Spacing.s)
            .padding(top = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        race.config.seats.forEachIndexed { seat, who ->
            val camp = race.camp(seat)
            val mine = race.positionsOf(seat)
            val home = mine.count { it == Track.HOME }
            val arrived = mine.count { it == Track.FINISH }
            val current = race.turn == seat && race.status == Status.PLAYING
            val alone = race.config.seats.count { it is Seat.Human } == 1
            val name = if (who is Seat.Human && alone) stringResource(Res.string.you) else seatName(who)
            val spoken =
                stringResource(Res.string.seat_label, name, stringResource(camp.label), home, arrived) +
                    if (current) ", " + stringResource(Res.string.seat_turn) else ""
            Row(
                Modifier
                    .weight(1f, fill = false)
                    .clip(CoqueDeCamp)
                    .background(if (current) ProueColors.Coque else ProueColors.Bois)
                    .border(Dimens.border, if (current) ProueColors.Frise else ProueColors.BoisJoint, CoqueDeCamp)
                    .padding(start = Spacing.xs, end = if (compact) Spacing.s else Spacing.l, top = Spacing.xxs, bottom = Spacing.xxs)
                    .testTag("camp-$seat")
                    .clearAndSetSemantics {
                        contentDescription = spoken
                        selected = current
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) Spacing.xxs else Spacing.xs),
            ) {
                Box(Modifier.size(portrait)) {
                    Portrait((who as? Seat.Bot)?.opponent, Modifier.size(portrait))
                    Canvas(Modifier.size(Dimens.seatEmblem).align(Alignment.BottomEnd)) {
                        val r = size.minDimension / 2
                        val c = Offset(r, r)
                        drawCircle(FleuveColors.Paper, r, c)
                        drawCircle(camp.colors.dark, r, c, style = Stroke(r * EMBLEM_RING))
                        drawEmblem(camp, c, r * EMBLEM_FILL, camp.colors.dark)
                    }
                }
                Column(Modifier.widthIn(max = Dimens.seatName)) {
                    Text(
                        name,
                        style = FleuveTheme.type.label.copy(color = ProueColors.Chaux),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("$arrived/${race.config.pirogues}", style = FleuveTheme.type.caption.copy(color = ProueColors.Chaux))
                }
            }
        }
    }
}

/**
 * Les outils sous le pouce sont des objets de la pirogue : le fanal éclaire le bon coup (l'indice,
 * gratuit, sans limite, il explique sans jouer) et la calebasse garde les dés (le journal des dés).
 */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val free = state.overlay == Overlay.None
    Row(
        Modifier.fillMaxWidth().heightIn(min = Dimens.toolBar).padding(horizontal = Spacing.l, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tool(Objet.FANAL, stringResource(Res.string.tool_hint), "indice", enabled = free && state.myTurn) {
            onEvent(GameEvent.HintClicked)
        }
        Tool(Objet.CALEBASSE, stringResource(Res.string.tool_journal), "journal", enabled = free) {
            onEvent(GameEvent.JournalClicked)
        }
    }
}

/** Un outil : l'objet de bord et son nom dessous. */
@Composable
private fun Tool(
    objet: Objet,
    label: String,
    tag: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(
        Modifier.widthIn(min = Dimens.toolWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        val feedback = LocalUiFeedback.current
        ObjetDeBord(
            objet,
            label,
            {
                feedback()
                onClick()
            },
            Modifier.testTag(tag),
            enabled = enabled,
        )
        Text(
            label,
            style = FleuveTheme.type.label.copy(color = if (enabled) ProueColors.Chaux else ProueColors.ChauxPassee),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val COMPACT_FROM = 3
private const val EMBLEM_RING = 0.14f
private const val EMBLEM_FILL = 0.62f
