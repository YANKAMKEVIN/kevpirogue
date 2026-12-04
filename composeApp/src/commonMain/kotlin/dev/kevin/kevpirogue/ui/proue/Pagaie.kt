package dev.kevin.kevpirogue.ui.proue

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import dev.kevin.kit.ui.skin.ButtonRank
import dev.kevin.kit.ui.skin.ButtonSpec

/**
 * Le bouton du jeu : une pagaie couchée. La pale porte le texte, le manche et sa poignée dépassent à
 * droite. L'action principale est une pagaie peinte (bleu de coque, bout jaune cerclé de rouge) ; les
 * autres sont en bois brut au bout trempé de bleu. Sous le doigt, la pagaie plonge d'un petit coup.
 * Le bouton discret n'est qu'un mot souligné, peint à la chaux.
 */
@Composable
fun Pagaie(
    spec: ButtonSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val stroke by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    val base =
        modifier
            .graphicsLayer {
                val scale = 1f - stroke * PRESS_SHRINK
                scaleX = scale
                scaleY = scale
                rotationZ = -stroke * PRESS_TILT
                alpha = if (spec.enabled) 1f else DISABLED_ALPHA
            }.clickable(interactionSource = interaction, indication = null, enabled = spec.enabled, role = Role.Button, onClick = onClick)
    if (spec.rank == ButtonRank.GHOST) {
        Box(base.defaultMinSize(minHeight = Dimens.buttonHeightSmall).padding(horizontal = Spacing.l), Alignment.Center) {
            Text(
                spec.text,
                style =
                    FleuveTheme.type.heading.copy(
                        color = if (focused) ProueColors.Frise else ProueColors.Chaux,
                        textDecoration = TextDecoration.Underline,
                    ),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
        return
    }
    val primary = spec.rank == ButtonRank.PRIMARY
    val height =
        when {
            primary -> Dimens.buttonHeight
            spec.small -> Dimens.buttonHeightSmall
            else -> Dimens.buttonHeightMedium
        }
    Box(
        base
            .height(height)
            .drawWithCache {
                val lip = LIP.toPx()
                val shape = PaddleGeometry(size.width, size.height - lip, HANDLE.toPx(), GRIP.toPx(), SHAFT.toPx())
                val blade = shape.blade()
                val ring = FOCUS.toPx()
                onDrawBehind {
                    translate(top = lip) { drawPaddle(shape, blade, primary, shade = true) }
                    drawPaddle(shape, blade, primary, shade = false)
                    if (focused) drawPath(blade, ProueColors.Chaux, style = Stroke(ring))
                }
            }.padding(start = height * TIP + Spacing.m, end = HANDLE + height * SHOULDER_PAD, bottom = LIP),
        contentAlignment = Alignment.Center,
    ) {
        val ink = if (primary) ProueColors.Chaux else ProueColors.Bois
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            BasicText(
                spec.text,
                style = FleuveTheme.type.button.copy(color = ink, textAlign = TextAlign.Center),
                maxLines = if (' ' in spec.text.trim() && spec.caption == null) 2 else 1,
                autoSize = TextAutoSize.StepBased(MIN_TEXT, if (primary) FleuveTheme.type.button.fontSize else SMALL_TEXT, 1.sp),
            )
            spec.caption?.let {
                Text(it, style = FleuveTheme.type.label.copy(color = ink), maxLines = 1)
            }
        }
    }
}

/** Les mesures d'une pagaie couchée dans un rectangle : la pale à gauche, le manche puis la poignée à droite. */
internal class PaddleGeometry(
    val width: Float,
    val height: Float,
    val handle: Float,
    val grip: Float,
    val shaft: Float,
) {
    val bladeEnd = width - handle
    val middle = height / 2

    /** La pale : bout arrondi à gauche, épaules qui se resserrent vers le manche. */
    fun blade(): Path {
        val shoulder = height * SHOULDER
        val tip = height * ROUND
        return Path().apply {
            moveTo(bladeEnd, middle - shaft / 2)
            cubicTo(bladeEnd - shoulder * 0.5f, middle - shaft / 2, bladeEnd - shoulder * 0.6f, 0f, bladeEnd - shoulder, 0f)
            lineTo(tip, 0f)
            cubicTo(tip * 0.3f, 0f, 0f, middle * 0.6f, 0f, middle)
            cubicTo(0f, middle * 1.4f, tip * 0.3f, height, tip, height)
            lineTo(bladeEnd - shoulder, height)
            cubicTo(bladeEnd - shoulder * 0.6f, height, bladeEnd - shoulder * 0.5f, middle + shaft / 2, bladeEnd, middle + shaft / 2)
            close()
        }
    }
}

/** Peint la pagaie ; [shade] la peint d'un seul ton sombre, pour l'ombre qui donne le relief. */
private fun DrawScope.drawPaddle(
    g: PaddleGeometry,
    blade: Path,
    primary: Boolean,
    shade: Boolean,
) {
    val wood = if (shade) ProueColors.BoisJoint else ProueColors.BoisBrut
    val overlap = g.shaft
    drawRoundRect(
        wood,
        Offset(g.bladeEnd - overlap, g.middle - g.shaft / 2),
        Size(g.handle - g.grip + overlap, g.shaft),
        CornerRadius(g.shaft / 2),
    )
    val gripHeight = g.shaft * GRIP_SPAN
    drawRoundRect(
        if (shade) ProueColors.BoisJoint else ProueColors.BoisBrutOmbre,
        Offset(g.width - g.grip, g.middle - gripHeight / 2),
        Size(g.grip, gripHeight),
        CornerRadius(g.grip / 2),
    )
    if (shade) {
        drawPath(blade, ProueColors.BoisJoint)
        return
    }
    drawPath(blade, if (primary) ProueColors.Coque else ProueColors.BoisBrut)
    clipPath(blade) {
        val tip = g.height * TIP
        val band = g.height * BAND
        drawRect(if (primary) ProueColors.Frise else ProueColors.Coque, Offset.Zero, Size(tip, g.height))
        drawRect(if (primary) ProueColors.Rouge else ProueColors.Chaux, Offset(tip, 0f), Size(band, g.height))
        if (primary) drawRect(ProueColors.Chaux, Offset(tip + band * 2, 0f), Size(band / 2, g.height))
    }
}

private const val PRESS_SHRINK = 0.04f
private const val PRESS_TILT = 1.6f
private const val DISABLED_ALPHA = 0.45f
private const val SHOULDER = 0.7f
private const val SHOULDER_PAD = 0.45f
private const val ROUND = 0.55f
private const val TIP = 0.4f
private const val BAND = 0.09f
private const val GRIP_SPAN = 2.6f
private val HANDLE = 44.dp
private val GRIP = 12.dp
private val SHAFT = 10.dp
private val LIP = 4.dp
private val FOCUS = 3.dp
private val MIN_TEXT = 11.sp
private val SMALL_TEXT = 16.sp
