package dev.kevin.kevpirogue.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import dev.kevin.kevpirogue.ui.theme.colors

/** Une face de dé de côté [side] centrée en [c] : fond papier, bord [border], points à l'encre. */
fun DrawScope.drawDieFace(
    c: Offset,
    side: Float,
    face: Int,
    border: Color,
) {
    val corner = CornerRadius(side * DIE_CORNER)
    val topLeft = Offset(c.x - side / 2, c.y - side / 2)
    drawRoundRect(FleuveColors.Shadow, topLeft + Offset(0f, side * DIE_SHADOW), Size(side, side), corner)
    drawRoundRect(FleuveColors.Paper, topLeft, Size(side, side), corner)
    drawRoundRect(border, topLeft, Size(side, side), corner, style = Stroke(side * DIE_BORDER))
    pips(face).forEach { (x, y) ->
        drawCircle(FleuveColors.Ink, side * PIP, Offset(c.x + x * side * PIP_SPREAD, c.y + y * side * PIP_SPREAD))
    }
}

/** Position des points d'une face (de -1 à 1 sur chaque axe). */
private fun pips(face: Int): List<Pair<Float, Float>> =
    when (face) {
        1 -> listOf(0f to 0f)
        2 -> listOf(-1f to -1f, 1f to 1f)
        3 -> listOf(-1f to -1f, 0f to 0f, 1f to 1f)
        4 -> listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)
        5 -> listOf(-1f to -1f, 1f to -1f, 0f to 0f, -1f to 1f, 1f to 1f)
        else -> listOf(-1f to -1f, 1f to -1f, -1f to 0f, 1f to 0f, -1f to 1f, 1f to 1f)
    }

/** Les derniers lancers en petites faces, bordées de la couleur du camp qui a lancé ; lus d'un trait au lecteur d'écran. */
@Composable
fun DiceRow(rolls: List<Pair<Int, Camp>>) {
    val spoken = rolls.joinToString(", ") { it.first.toString() }
    Column(
        Modifier.testTag("journal-des").semantics { contentDescription = spoken },
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        rolls.chunked(PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                row.forEach { (face, camp) ->
                    Canvas(Modifier.size(Dimens.journalFace).clearAndSetSemantics {}) {
                        drawDieFace(center, size.minDimension * FIT, face, camp.colors.dark)
                    }
                }
            }
        }
    }
}

private const val DIE_CORNER = 0.2f
private const val DIE_SHADOW = 0.06f
private const val DIE_BORDER = 0.08f
private const val PIP = 0.085f
private const val PIP_SPREAD = 0.26f
private const val PER_ROW = 8
private const val FIT = 0.9f
