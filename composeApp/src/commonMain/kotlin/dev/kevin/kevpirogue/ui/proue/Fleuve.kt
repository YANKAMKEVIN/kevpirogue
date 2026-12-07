package dev.kevin.kevpirogue.ui.proue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kit.ui.skin.idlePhase

/**
 * Le fond de tous les écrans : le fleuve brun, plus sombre vers le bas, et son courant qui passe
 * lentement de droite à gauche. C'est le mouvement signature du jeu ; il s'arrête quand le système
 * demande moins d'animations. Le contenu reste dans la zone sûre.
 */
@Composable
fun Fleuve(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ProueColors.Fleuve, ProueColors.FleuveProfond))),
    ) {
        Courant(Modifier.matchParentSize().clipToBounds())
        Box(Modifier.fillMaxSize().safeDrawingPadding(), content = content)
    }
}

/**
 * Les traînées du courant, dessinées une seule fois sur une bande deux fois plus large que l'écran
 * (le même motif, deux fois), puis seulement glissées : pendant le mouvement, rien n'est redessiné ni
 * alloué, la carte graphique déplace un calque.
 */
@Composable
private fun Courant(modifier: Modifier) {
    val phase = idlePhase(DRIFT_MS)
    Box(modifier) {
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val twice = Constraints.fixed(constraints.maxWidth * 2, constraints.maxHeight)
                    val placeable = measurable.measure(twice)
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                }.graphicsLayer { translationX = -phase.value * size.width / 2 }
                .drawBehind {
                    val tile = size.width / 2
                    drawStreaks(0f, tile)
                    drawStreaks(tile, tile)
                },
        )
    }
}

/** Un pavé de traînées : positions et longueurs fixes (pas de hasard à l'écran), coupées net au bord du pavé. */
private fun DrawScope.drawStreaks(
    left: Float,
    tile: Float,
) {
    for (i in 0 until STREAKS) {
        val x = left + tile * frac(i * STEP_X + SEED_X)
        val y = size.height * frac(i * STEP_Y + SEED_Y)
        val length = tile * (MIN_LENGTH + LENGTH_SPAN * frac(i * STEP_L))
        val end = minOf(x + length, left + tile)
        val width = (1.5f + 2f * frac(i * STEP_W)).dp.toPx()
        val color = ProueColors.Courant.copy(alpha = MIN_ALPHA + ALPHA_SPAN * frac(i * STEP_A))
        drawLine(color, Offset(x, y), Offset(end, y), width, StrokeCap.Round)
    }
}

private fun frac(v: Float): Float = v - v.toInt()

private const val DRIFT_MS = 46_000
private const val STREAKS = 26
private const val STEP_X = 0.618f
private const val STEP_Y = 0.377f
private const val STEP_L = 0.271f
private const val STEP_W = 0.433f
private const val STEP_A = 0.739f
private const val SEED_X = 0.13f
private const val SEED_Y = 0.05f
private const val MIN_LENGTH = 0.06f
private const val LENGTH_SPAN = 0.2f
private const val MIN_ALPHA = 0.12f
private const val ALPHA_SPAN = 0.26f
