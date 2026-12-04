package dev.kevin.kevpirogue.ui.proue

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.kevin.kevpirogue.ui.theme.ProueColors
import kotlin.math.roundToInt

/**
 * La jauge : une corde à nœuds. Chaque nœud est un pas vers le but ; les nœuds faits sont serrés et
 * peints en jaune, les autres ne sont encore que des boucles. [fraction] entre 0 et 1.
 */
@Composable
fun Corde(
    fraction: Float,
    modifier: Modifier = Modifier,
    knots: Int = KNOTS,
) {
    val tied = (fraction.coerceIn(0f, 1f) * knots).roundToInt()
    Spacer(
        modifier.height(HEIGHT).drawWithCache {
            val rope = ROPE.toPx()
            val twist = PathEffect.dashPathEffect(floatArrayOf(rope, rope))
            val knot = KNOT.toPx()
            val loop = LOOP.toPx()
            val line = LINE.toPx()
            onDrawBehind {
                val y = size.height / 2
                val from = Offset(knot, y)
                val to = Offset(size.width - knot, y)
                drawLine(ProueColors.BoisBrutOmbre, from, to, rope, StrokeCap.Round)
                drawLine(ProueColors.BoisBrut, from, to, rope * STRAND, pathEffect = twist)
                val span = size.width - 2 * knot
                for (i in 0 until knots) {
                    val c = Offset(knot + span * (i + 1) / knots, y)
                    if (i < tied) {
                        drawCircle(ProueColors.Bois, knot, c)
                        drawCircle(ProueColors.Frise, knot - line, c)
                    } else {
                        drawCircle(ProueColors.Bois, loop, c)
                        drawCircle(ProueColors.BoisBrut, loop, c, style = Stroke(line))
                    }
                }
            }
        },
    )
}

private const val KNOTS = 10
private const val STRAND = 0.5f
private val HEIGHT = 18.dp
private val ROPE = 4.dp
private val KNOT = 7.dp
private val LOOP = 4.dp
private val LINE = 2.dp
