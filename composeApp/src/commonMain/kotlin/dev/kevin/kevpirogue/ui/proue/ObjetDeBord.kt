package dev.kevin.kevpirogue.ui.proue

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kevin.kevpirogue.ui.theme.ProueColors

/** Les objets qu'on garde à bord, et qui servent d'outils pendant la course. */
enum class Objet {
    /** Le fanal de proue éclaire le bon coup : c'est l'indice. Il est allumé quand on peut s'en servir. */
    FANAL,

    /** La calebasse où l'on secoue les dés : c'est le journal des dés. */
    CALEBASSE,
}

/**
 * Un outil de la course, dessiné comme un objet de la pirogue et non comme un rond : on touche l'objet
 * lui-même. Son nom s'écrit dessous, par la barre qui le pose ; [label] est lu par le lecteur d'écran.
 */
@Composable
fun ObjetDeBord(
    objet: Objet,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f)
    Box(
        modifier
            .size(SIZE)
            .graphicsLayer {
                val scale = 1f - sink * PRESS_SHRINK
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else DISABLED_ALPHA
            }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .drawBehind {
                when (objet) {
                    Objet.FANAL -> drawFanal(lit = enabled)
                    Objet.CALEBASSE -> drawCalebasse()
                }
                if (focused) {
                    drawRoundRect(ProueColors.Chaux, style = Stroke(FOCUS.toPx()), cornerRadius = CornerRadius(FOCUS.toPx() * 2))
                }
            },
    )
}

/** Le fanal : anse de fer, chapeau rouge, verre où brûle la flamme (éteint, le verre est terne), socle bleu. */
private fun DrawScope.drawFanal(lit: Boolean) {
    val s = size.minDimension
    val x = size.width / 2
    val line = s * 0.045f
    if (lit) drawCircle(ProueColors.Frise.copy(alpha = GLOW), s * 0.5f, Offset(x, s * 0.56f))
    drawArc(
        ProueColors.ChauxPassee,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(x - s * 0.2f, s * 0.05f),
        size = Size(s * 0.4f, s * 0.36f),
        style = Stroke(line, cap = StrokeCap.Round),
    )
    val cap =
        Path().apply {
            moveTo(x - s * 0.13f, s * 0.2f)
            lineTo(x + s * 0.13f, s * 0.2f)
            lineTo(x + s * 0.25f, s * 0.34f)
            lineTo(x - s * 0.25f, s * 0.34f)
            close()
        }
    drawPath(cap, ProueColors.Rouge)
    val glass = Size(s * 0.4f, s * 0.42f)
    val glassTop = Offset(x - glass.width / 2, s * 0.34f)
    drawRect(if (lit) ProueColors.Frise else ProueColors.BoisBrutOmbre, glassTop, glass)
    if (lit) {
        val flame =
            Path().apply {
                moveTo(x, s * 0.42f)
                cubicTo(x + s * 0.1f, s * 0.54f, x + s * 0.07f, s * 0.68f, x, s * 0.68f)
                cubicTo(x - s * 0.07f, s * 0.68f, x - s * 0.1f, s * 0.54f, x, s * 0.42f)
                close()
            }
        drawPath(flame, ProueColors.Blanc)
    }
    drawRect(ProueColors.Bois, glassTop, glass, style = Stroke(line))
    drawLine(ProueColors.Bois, Offset(x - s * 0.1f, s * 0.34f), Offset(x - s * 0.1f, s * 0.76f), line * 0.7f)
    drawLine(ProueColors.Bois, Offset(x + s * 0.1f, s * 0.34f), Offset(x + s * 0.1f, s * 0.76f), line * 0.7f)
    drawRoundRect(ProueColors.Coque, Offset(x - s * 0.27f, s * 0.76f), Size(s * 0.54f, s * 0.16f), CornerRadius(s * 0.04f))
    drawLine(ProueColors.Chaux, Offset(x - s * 0.19f, s * 0.84f), Offset(x + s * 0.19f, s * 0.84f), line * 0.7f, StrokeCap.Round)
}

/** La calebasse : un bol de gourde ocre gravé d'une frise, et deux dés qui en dépassent. */
private fun DrawScope.drawCalebasse() {
    val s = size.minDimension
    val line = s * 0.04f
    drawOval(ProueColors.CalebasseCreux, Offset(s * 0.05f, s * 0.34f), Size(s * 0.9f, s * 0.2f))
    drawDie(Offset(s * 0.36f, s * 0.3f), s * 0.3f, -14f, intArrayOf(0, 2, 4))
    drawDie(Offset(s * 0.66f, s * 0.26f), s * 0.28f, 12f, intArrayOf(1, 3))
    val bowl =
        Path().apply {
            moveTo(s * 0.05f, s * 0.44f)
            cubicTo(s * 0.05f, s * 0.57f, s * 0.95f, s * 0.57f, s * 0.95f, s * 0.44f)
            cubicTo(s * 0.95f, s * 1.02f, s * 0.05f, s * 1.02f, s * 0.05f, s * 0.44f)
            close()
        }
    drawPath(bowl, ProueColors.Calebasse)
    val zigzag =
        Path().apply {
            val teeth = 6
            val from = s * 0.2f
            val step = s * 0.6f / teeth
            moveTo(from, s * 0.7f)
            for (i in 0 until teeth) {
                lineTo(from + step * (i + 0.5f), s * 0.62f)
                lineTo(from + step * (i + 1), s * 0.7f)
            }
        }
    drawPath(zigzag, ProueColors.Bois, style = Stroke(line, cap = StrokeCap.Round))
    drawLine(ProueColors.Bois, Offset(s * 0.24f, s * 0.77f), Offset(s * 0.76f, s * 0.77f), line, StrokeCap.Round)
}

/** Un dé blanc penché, centré en [center] ; [pips] choisit ses points parmi cinq places (coins et centre). */
private fun DrawScope.drawDie(
    center: Offset,
    side: Float,
    tilt: Float,
    pips: IntArray,
) {
    rotate(tilt, center) {
        val topLeft = Offset(center.x - side / 2, center.y - side / 2)
        drawRoundRect(ProueColors.Chaux, topLeft, Size(side, side), CornerRadius(side * 0.18f))
        drawRoundRect(ProueColors.Bois, topLeft, Size(side, side), CornerRadius(side * 0.18f), style = Stroke(side * 0.07f))
        val d = side * 0.24f
        for (p in pips) {
            val at =
                when (p) {
                    0 -> Offset(center.x - d, center.y - d)
                    1 -> Offset(center.x + d, center.y - d)
                    2 -> center
                    3 -> Offset(center.x - d, center.y + d)
                    else -> Offset(center.x + d, center.y + d)
                }
            drawCircle(ProueColors.Bois, side * 0.09f, at)
        }
    }
}

private const val PRESS_SHRINK = 0.08f
private const val DISABLED_ALPHA = 0.55f
private const val GLOW = 0.2f
private val SIZE = 60.dp
private val FOCUS = 3.dp
