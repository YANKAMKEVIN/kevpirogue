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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kit.ui.skin.IconSpec

/**
 * Le bouton à icône : une planchette peinte en bleu de coque, clouée aux quatre coins, l'icône tracée
 * à la chaux. Elle s'enfonce sous le doigt ; au clavier, un filet de chaux montre où l'on est.
 */
@Composable
fun Planchette(
    spec: IconSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f)
    Box(
        modifier
            .size(spec.size)
            .graphicsLayer {
                val scale = 1f - sink * PRESS_SHRINK
                scaleX = scale
                scaleY = scale
                alpha = if (spec.enabled) 1f else DISABLED_ALPHA
            }.clickable(interactionSource = interaction, indication = null, enabled = spec.enabled, role = Role.Button, onClick = onClick)
            .drawBehind {
                val lip = LIP.toPx()
                val corner = CornerRadius(CORNER.toPx())
                val face = Size(size.width, size.height - lip)
                drawRoundRect(ProueColors.BoisJoint, Offset(0f, lip), face, corner)
                drawRoundRect(ProueColors.Coque, Offset.Zero, face, corner)
                val nail = NAIL.toPx()
                val inset = nail * NAIL_INSET
                val color = ProueColors.Frise
                drawCircle(color, nail, Offset(inset, inset))
                drawCircle(color, nail, Offset(face.width - inset, inset))
                drawCircle(color, nail, Offset(inset, face.height - inset))
                drawCircle(color, nail, Offset(face.width - inset, face.height - inset))
                if (focused) drawRoundRect(ProueColors.Chaux, Offset.Zero, face, corner, style = Stroke(FOCUS.toPx()))
            }.padding(bottom = LIP),
        contentAlignment = Alignment.Center,
    ) {
        Icon(spec.icon, contentDescription = spec.label, tint = ProueColors.Chaux, modifier = Modifier.size(Dimens.icon))
    }
}

private const val PRESS_SHRINK = 0.08f
private const val DISABLED_ALPHA = 0.4f
private const val NAIL_INSET = 3.2f
private val LIP = 3.dp
private val CORNER = 5.dp
private val NAIL = 1.6.dp
private val FOCUS = 3.dp
