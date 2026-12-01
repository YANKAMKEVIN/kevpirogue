package dev.kevin.kevpirogue.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import dev.kevin.kevpirogue.game.GameEvent
import dev.kevin.kevpirogue.game.GameUiState
import dev.kevin.kevpirogue.game.Overlay
import dev.kevin.kevpirogue.game.Pointer
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.bubble_again
import dev.kevin.kevpirogue.resources.bubble_no_move
import dev.kevin.kevpirogue.resources.bubble_third_six
import dev.kevin.kevpirogue.resources.die_face
import dev.kevin.kevpirogue.resources.die_label
import dev.kevin.kevpirogue.resources.die_roll
import dev.kevin.kevpirogue.resources.move_to
import dev.kevin.kevpirogue.resources.pirogue_label
import dev.kevin.kevpirogue.scene.Area
import dev.kevin.kevpirogue.scene.BoardGeometry
import dev.kevin.kevpirogue.scene.FlashKind
import dev.kevin.kevpirogue.scene.Pt
import dev.kevin.kevpirogue.scene.RaceScene
import dev.kevin.kevpirogue.ui.components.GhostHand
import dev.kevin.kevpirogue.ui.components.LocalAnimated
import dev.kevin.kevpirogue.ui.text.label
import dev.kevin.kevpirogue.ui.text.whereText
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveColors
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Le fleuve : dessiné d'après la scène à l'instant présent, il ne redessine en continu que pendant
 * qu'une animation court ; au repos, il ne coûte rien. Le dé et les pirogues du joueur dont c'est le
 * tour sont aussi des cibles tactiles (44 dp au moins) lisibles par un lecteur d'écran.
 */
@Composable
fun RaceView(
    state: GameUiState,
    scene: RaceScene,
    now: () -> Long,
    pattern: Int,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animated = LocalAnimated.current
    var frame by remember { mutableLongStateOf(now()) }
    LaunchedEffect(state.race, state.refused?.stamp, state.overlay, state.hint) {
        do {
            withFrameNanos { }
            frame = now()
        } while (animated && scene.animating(frame))
    }
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE)
    val bubbles =
        mapOf(
            FlashKind.AGAIN to stringResource(Res.string.bubble_again),
            FlashKind.NO_MOVE to stringResource(Res.string.bubble_no_move),
            FlashKind.THIRD_SIX to stringResource(Res.string.bubble_third_six),
        )
    val paint = RacePaint(pattern, measurer, FleuveTheme.type.number.copy(color = FleuveColors.White, fontSize = BUBBLE_SP.sp), bubbles)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val minTarget = with(density) { Dimens.minTarget.toPx() }
        val g =
            remember(constraints.maxWidth, constraints.maxHeight) {
                BoardGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), minTarget)
            }
        Canvas(Modifier.fillMaxSize().testTag("fleuve")) { drawRace(g, state, scene, frame, paint) }
        if (state.overlay == Overlay.None) {
            val targets = touchTargets(g, state)
            targets.forEach { Target(it, targets, onEvent) }
            pointerArea(g, state)?.let { area ->
                val hand = with(density) { Dimens.hand.toPx() }
                GhostHand(
                    Modifier.offset {
                        IntOffset((area.center.x - hand * HAND_TIP_X).roundToInt(), (area.center.y - hand * HAND_TIP_Y).roundToInt())
                    },
                )
            }
        }
    }
}

/** Où la main fantôme du tutoriel pointe : le dé, ou la pirogue à jouer. */
private fun pointerArea(
    g: BoardGeometry,
    state: GameUiState,
): Area? =
    when (val p = state.pointer) {
        Pointer.AtDie -> g.dieArea
        is Pointer.AtPirogue -> g.target(restBearing(g, state.race, p.seat, p.pirogue).at)
        null -> null
    }

/** Une cible tactile du fleuve : sa zone, son nom pour les tests et le lecteur d'écran, et le geste qu'elle déclenche. */
private class TouchTarget(
    val area: Area,
    val tag: String,
    val label: String,
    val event: GameEvent,
)

/**
 * Le dé, puis les pirogues du joueur dont c'est le tour, une cible par case occupée (deux pirogues sur la
 * même case jouent pareil). Toucher une pirogue qui ne peut pas avancer fait dire pourquoi.
 */
@Composable
private fun touchTargets(
    g: BoardGeometry,
    state: GameUiState,
): List<TouchTarget> {
    val race = state.race
    val roll = race.roll
    val dieLabel =
        when {
            state.canRoll -> stringResource(Res.string.die_roll)
            roll != null -> stringResource(Res.string.die_face, roll)
            else -> stringResource(Res.string.die_label)
        }
    val targets = mutableListOf(TouchTarget(g.dieArea, "de", dieLabel, GameEvent.DieTapped))
    if (!state.myTurn) return targets
    val seat = race.turn
    val camp = stringResource(race.camp(seat).label)
    val mine = race.positionsOf(seat)
    mine.indices.distinctBy { mine[it] }.forEach { i ->
        val pos = mine[i]
        val move = state.choices.firstOrNull { mine[it.pirogue] == pos }
        val label =
            stringResource(Res.string.pirogue_label, i + 1, camp) + ", " + whereText(pos) +
                (move?.let { ", " + stringResource(Res.string.move_to, whereText(it.to)) } ?: "")
        targets += TouchTarget(g.target(restBearing(g, race, seat, i).at), "pirogue-$seat-$i", label, GameEvent.PirogueTapped(seat, i))
    }
    return targets
}

/**
 * Une cible d'au moins 44 dp. Deux pirogues sur des cases voisines ont des cibles qui se chevauchent : un
 * toucher va alors à la cible dont le centre est le plus proche, quelle que soit celle qui le reçoit. Le
 * lecteur d'écran, lui, active toujours la cible elle-même.
 */
@Composable
private fun Target(
    target: TouchTarget,
    all: List<TouchTarget>,
    onEvent: (GameEvent) -> Unit,
) {
    val density = LocalDensity.current
    val targets by rememberUpdatedState(all)
    val send by rememberUpdatedState(onEvent)
    val area = target.area
    Box(
        Modifier
            .offset { IntOffset(area.x.roundToInt(), area.y.roundToInt()) }
            .size(with(density) { area.w.toDp() }, with(density) { area.h.toDp() })
            .testTag(target.tag)
            .semantics {
                contentDescription = target.label
                role = Role.Button
                onClick {
                    send(target.event)
                    true
                }
            }.pointerInput(area) {
                detectTapGestures { local ->
                    val at = Pt(area.x.roundToInt() + local.x, area.y.roundToInt() + local.y)
                    send(Area.nearest(at, targets.map { it.event to it.area }) ?: target.event)
                }
            },
    )
}

private const val TEXT_CACHE = 16
private const val BUBBLE_SP = 18
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
