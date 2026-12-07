package dev.kevin.kevpirogue.ui.proue

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.ProueColors

/** Les peintures d'une petite pagaie : la pale, sa pointe trempée, et l'encre de l'icône. */
enum class Peinture(
    val pale: Color,
    val pointe: Color,
    val encre: Color,
) {
    JAUNE(ProueColors.Frise, ProueColors.Rouge, ProueColors.Bois),
    BLEUE(ProueColors.Coque, ProueColors.Frise, ProueColors.Chaux),
    ROUGE(ProueColors.Rouge, ProueColors.Chaux, ProueColors.Blanc),

    /** Pas encore peinte : la pagaie d'un mode fermé. */
    BRUTE(ProueColors.BoisBrut, ProueColors.BoisBrutOmbre, ProueColors.Bois),
}

/**
 * Une petite pagaie plantée debout, la pale en l'air : c'est le bouton d'une autre façon de jouer.
 * L'icône est peinte sur la pale ; le nom du mode s'écrit dessous, par l'écran qui la pose.
 */
@Composable
fun PagaieDebout(
    icon: ImageVector,
    label: String,
    paint: Peinture,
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
            .size(WIDTH, HEIGHT)
            .graphicsLayer {
                translationY = sink * size.height * PRESS_DIP
                alpha = if (enabled) 1f else DISABLED_ALPHA
            }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .drawWithCache {
                val lip = LIP.toPx()
                val bladeHeight = BLADE.toPx()
                val shaft = SHAFT.toPx()
                val blade = uprightBlade(size.width, bladeHeight, shaft)
                val grip = Size(GRIP.toPx(), shaft)
                val ring = FOCUS.toPx()
                onDrawBehind {
                    val x = size.width / 2
                    translate(top = lip) { drawPath(blade, ProueColors.BoisJoint) }
                    drawRect(ProueColors.BoisBrut, Offset(x - shaft / 2, bladeHeight - shaft), Size(shaft, size.height - bladeHeight))
                    drawRoundRect(
                        ProueColors.BoisBrutOmbre,
                        Offset(x - grip.width / 2, size.height - grip.height),
                        grip,
                        CornerRadius(shaft / 2),
                    )
                    drawPath(blade, paint.pale)
                    clipPath(blade) {
                        drawRect(paint.pointe, Offset.Zero, Size(size.width, bladeHeight * TIP))
                    }
                    if (focused) drawPath(blade, ProueColors.Chaux, style = Stroke(ring))
                }
            }.padding(top = BLADE * TIP, bottom = HEIGHT - BLADE),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = paint.encre, modifier = Modifier.size(Dimens.icon))
    }
}

/** La pale d'une pagaie debout : arrondie en haut, épaules qui se resserrent en bas vers le manche. */
private fun uprightBlade(
    width: Float,
    height: Float,
    shaft: Float,
): Path {
    val middle = width / 2
    val round = width * ROUND
    val shoulder = height * SHOULDER
    return Path().apply {
        moveTo(middle - shaft / 2, height)
        cubicTo(middle - shaft / 2, height - shoulder * 0.5f, 0f, height - shoulder * 0.6f, 0f, height - shoulder)
        lineTo(0f, round)
        cubicTo(0f, round * 0.3f, middle * 0.6f, 0f, middle, 0f)
        cubicTo(middle * 1.4f, 0f, width, round * 0.3f, width, round)
        lineTo(width, height - shoulder)
        cubicTo(width, height - shoulder * 0.6f, middle + shaft / 2, height - shoulder * 0.5f, middle + shaft / 2, height)
        close()
    }
}

private const val PRESS_DIP = 0.06f
private const val DISABLED_ALPHA = 0.55f
private const val ROUND = 0.5f
private const val SHOULDER = 0.36f
private const val TIP = 0.2f
private val WIDTH = 60.dp
private val HEIGHT = 82.dp
private val BLADE = 62.dp
private val SHAFT = 8.dp
private val GRIP = 24.dp
private val LIP = 3.dp
private val FOCUS = 3.dp
