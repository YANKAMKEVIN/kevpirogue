package dev.kevin.kevpirogue.ui.proue

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevpirogue.ui.theme.ProueColors
import kotlin.math.roundToInt

/**
 * La frise des coques : une rangée de dents jaunes sur fond bleu, soulignée de rouge. Elle borde les
 * panneaux et sépare les barres ; c'est le motif qui signe l'habillage.
 */
@Composable
fun Frise(
    modifier: Modifier = Modifier,
    height: Dp = FRISE,
) {
    Spacer(modifier.fillMaxWidth().height(height).frise())
}

/** Dessine la frise sur toute la surface (les dents sont calculées une fois par taille). */
fun Modifier.frise(): Modifier =
    drawWithCache {
        val teeth = friseTeeth(size.width, 0f, size.height)
        onDrawBehind { drawFrise(teeth, 0f, size.height) }
    }

/** Les dents d'une frise de [width] de large, entre [top] et [top] + [height] : des triangles côte à côte. */
fun friseTeeth(
    width: Float,
    top: Float,
    height: Float,
): Path {
    val rise = height * TEETH
    val count = (width / (rise * PITCH)).roundToInt().coerceAtLeast(1)
    val step = width / count
    return Path().apply {
        for (i in 0 until count) {
            val x = i * step
            moveTo(x, top + rise)
            lineTo(x + step / 2, top + height * MARGIN)
            lineTo(x + step, top + rise)
            close()
        }
    }
}

/** Peint la frise : le bandeau bleu, ses dents jaunes, le filet rouge dessous. */
fun DrawScope.drawFrise(
    teeth: Path,
    top: Float,
    height: Float,
) {
    drawRect(ProueColors.Coque, Offset(0f, top), Size(size.width, height))
    drawPath(teeth, ProueColors.Frise)
    drawRect(ProueColors.Rouge, Offset(0f, top + height * TEETH), Size(size.width, height * (1f - TEETH)))
}

/** Hauteur de la frise qui coiffe un panneau ou souligne une barre. */
val FRISE = 12.dp
private const val TEETH = 0.76f
private const val MARGIN = 0.12f
private const val PITCH = 1.5f
