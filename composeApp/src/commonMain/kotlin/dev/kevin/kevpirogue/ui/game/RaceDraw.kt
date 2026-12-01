package dev.kevin.kevpirogue.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.model.Seat
import dev.kevin.kevpirogue.domain.rules.Track
import dev.kevin.kevpirogue.game.GameUiState
import dev.kevin.kevpirogue.game.Overlay
import dev.kevin.kevpirogue.game.Pointer
import dev.kevin.kevpirogue.scene.Bearing
import dev.kevin.kevpirogue.scene.BoardGeometry
import dev.kevin.kevpirogue.scene.DieView
import dev.kevin.kevpirogue.scene.FlashKind
import dev.kevin.kevpirogue.scene.Pose
import dev.kevin.kevpirogue.scene.Pt
import dev.kevin.kevpirogue.scene.RaceScene
import dev.kevin.kevpirogue.ui.theme.FleuveColors
import dev.kevin.kevpirogue.ui.theme.colors
import kotlin.math.PI
import kotlin.math.sin

/** Ce que le dessin d'une image doit savoir en plus de l'état et de la scène : motif de coque, textes des bulles. */
class RacePaint(
    val pattern: Int,
    val measurer: TextMeasurer,
    val bubbleStyle: TextStyle,
    val bubbles: Map<FlashKind, String>,
)

/**
 * Où repose la pirogue [pirogue] de la place [seat] : au village, sur le fleuve (écartée de celles qui
 * partagent sa case), dans la remontée ou au débarcadère.
 */
fun restBearing(
    g: BoardGeometry,
    race: RaceState,
    seat: Int,
    pirogue: Int,
): Bearing {
    val camp = race.camp(seat)
    val pos = race.positions[seat][pirogue]
    val count = race.config.pirogues
    return when (pos) {
        Track.HOME -> g.villageSlot(camp, pirogue, count)
        Track.FINISH -> g.path(camp, Track.FINISH.toFloat(), pirogue, count)
        else -> {
            val mates = sharing(race, seat, pos)
            g.spread(g.path(camp, pos.toFloat()), mates.indexOf(seat to pirogue), mates.size)
        }
    }
}

/** Les pirogues (de tous les camps) posées au même endroit que celle-ci, dans un ordre stable. */
private fun sharing(
    race: RaceState,
    seat: Int,
    pos: Int,
): List<Pair<Int, Int>> {
    val square = Track.square(race.camp(seat), pos)
    val list = ArrayList<Pair<Int, Int>>()
    race.positions.forEachIndexed { s, pirogues ->
        pirogues.forEachIndexed { i, p ->
            val same = if (square != null) Track.square(race.camp(s), p) == square else s == seat && p == pos
            if (same) list += s to i
        }
    }
    return list
}

/** Toute la course à l'instant [t] : le décor, les aperçus des coups, les pirogues, le dé et sa bulle. */
fun DrawScope.drawRace(
    g: BoardGeometry,
    state: GameUiState,
    scene: RaceScene,
    t: Long,
    paint: RacePaint,
) {
    val race = state.race
    drawRiver(g, race.config)
    drawPreviews(g, state)
    // Les pirogues au repos d'abord, celles qui bougent par-dessus.
    val poses =
        race.positions.flatMapIndexed { seat, list ->
            list.indices.map { i -> Triple(seat, i, scene.pose(seat, i, list[i], t)) }
        }
    poses.sortedBy { (_, _, pose) -> if (pose is Pose.At) 0 else 1 }.forEach { (seat, i, pose) ->
        drawPose(g, state, seat, i, pose, paint)
    }
    drawDie(g, state, scene.die(t))
    scene.flash(t)?.let { flash ->
        val text = paint.bubbles[flash.kind] ?: return@let
        drawBubble(g, text, paint, (sin(PI * flash.t).toFloat() * BUBBLE_POP).coerceAtMost(1f))
    }
}

/** Aperçu de chaque coup possible : une pirogue estompée là où elle arriverait (celle de l'indice brille). */
private fun DrawScope.drawPreviews(
    g: BoardGeometry,
    state: GameUiState,
) {
    if (state.overlay != Overlay.None) return
    val race = state.race
    val camp = race.camp(race.turn)
    state.choices.forEach { move ->
        val b = g.path(camp, move.to.toFloat(), move.pirogue, race.config.pirogues)
        val c = b.at.offset()
        val hinted = state.hint?.pirogue == move.pirogue
        val ring = if (hinted) FleuveColors.Sun else FleuveColors.Paper
        drawCircle(ring, g.pirogue * PREVIEW_RING, c, style = Stroke(g.step * PREVIEW_LINE))
        drawPirogue(camp, c, b.heading, g.pirogue, alpha = PREVIEW_ALPHA)
    }
}

private fun DrawScope.drawPose(
    g: BoardGeometry,
    state: GameUiState,
    seat: Int,
    pirogue: Int,
    pose: Pose,
    paint: RacePaint,
) {
    val race = state.race
    val camp = race.camp(seat)
    val count = race.config.pirogues
    var scale = 1f
    val b: Bearing =
        when (pose) {
            is Pose.At ->
                when (pose.pos) {
                    race.positions[seat][pirogue] -> restBearing(g, race, seat, pirogue)
                    Track.HOME -> g.villageSlot(camp, pirogue, count)
                    else -> g.path(camp, pose.pos.toFloat(), pirogue, count)
                }
            is Pose.Gliding ->
                if (pose.from == Track.HOME) {
                    val a = g.villageSlot(camp, pirogue, count)
                    val e = g.path(camp, 0f)
                    Bearing(Pt.lerp(a.at, e.at, BoardGeometry.easeOut(pose.t)), e.heading)
                } else {
                    g.path(camp, pose.from + (pose.to - pose.from) * BoardGeometry.easeInOut(pose.t), pirogue, count)
                }
            is Pose.Sinking -> {
                scale = 1f - SINK * sin(PI * pose.t).toFloat()
                val a = if (pose.from == Track.HOME) g.villageSlot(camp, pirogue, count) else g.path(camp, pose.from.toFloat())
                val e = g.villageSlot(camp, pirogue, count)
                Bearing(Pt.lerp(a.at, e.at, BoardGeometry.easeInOut(pose.t)), a.heading)
            }
        }
    val pointed = (state.pointer as? Pointer.AtPirogue)?.let { it.seat == seat && it.pirogue == pirogue } ?: false
    val hinted = state.hint?.pirogue == pirogue && seat == race.turn
    val pattern = if (race.config.seats[seat] is Seat.Human) paint.pattern else 0
    drawPirogue(camp, b.at.offset(), b.heading, g.pirogue * scale, pattern, glow = pointed || hinted)
}

/** Le dé, au centre de l'île : bordé de la couleur du camp qui l'a lancé ; cerclé de la couleur d'action quand c'est à toi. */
private fun DrawScope.drawDie(
    g: BoardGeometry,
    state: GameUiState,
    view: DieView?,
) {
    val c = g.center.offset()
    val side = g.die
    if (state.canRoll && state.overlay == Overlay.None) {
        drawCircle(FleuveColors.Action, side * READY_RING, c, style = Stroke(side * READY_WIDTH))
    }
    val face = view?.face ?: state.race.roll ?: READY_FACE
    val border =
        view?.let {
            state.race
                .camp(it.seat)
                .colors.dark
        } ?: FleuveColors.InkSoft
    val tilt = if (view?.rolling == true) (view.t * TUMBLE_TURNS * FULL_TURN) % FULL_TURN else 0f
    rotate(tilt, c) { drawDieFace(c, side, face, border) }
}

/** La bulle au-dessus du dé (« Encore ! », « Pas de coup »), qui gonfle puis se dégonfle. */
private fun DrawScope.drawBubble(
    g: BoardGeometry,
    text: String,
    paint: RacePaint,
    grow: Float,
) {
    if (grow <= 0f) return
    val layout = paint.measurer.measure(text, paint.bubbleStyle)
    val w = layout.size.width + g.step * BUBBLE_PAD * 2
    val h = layout.size.height + g.step * BUBBLE_PAD
    val c = Offset(g.center.x, g.center.y - g.island - h)
    val s = BUBBLE_MIN + (1f - BUBBLE_MIN) * grow
    val left = Offset(c.x - w * s / 2, c.y - h * s / 2)
    drawRoundRect(FleuveColors.Ink, left, Size(w * s, h * s), CornerRadius(h * s / 2))
    if (s > BUBBLE_TEXT_FROM) {
        drawText(layout, topLeft = Offset(c.x - layout.size.width / 2f, c.y - layout.size.height / 2f))
    }
}

private const val PREVIEW_ALPHA = 0.4f
private const val PREVIEW_RING = 0.62f
private const val PREVIEW_LINE = 0.08f
private const val SINK = 0.35f
private const val READY_RING = 0.85f
private const val READY_WIDTH = 0.09f
private const val READY_FACE = 6
private const val TUMBLE_TURNS = 2f
private const val FULL_TURN = 360f
private const val BUBBLE_PAD = 0.5f
private const val BUBBLE_MIN = 0.6f
private const val BUBBLE_POP = 3f
private const val BUBBLE_TEXT_FROM = 0.85f
