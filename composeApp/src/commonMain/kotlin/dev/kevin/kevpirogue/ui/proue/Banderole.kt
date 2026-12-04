package dev.kevin.kevpirogue.ui.proue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import dev.kevin.kit.ui.skin.NoticeTone

/**
 * La consigne : une banderole de toile aux bouts en queue d'aronde, cousue d'un point de chaque côté,
 * comme celles qu'on hisse sur les pirogues de course. Jaune pour dire, bleue pour conseiller, rouge
 * pour refuser ; l'icône porte le même sens que la couleur.
 */
@Composable
fun Banderole(
    text: String,
    tone: NoticeTone,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
) {
    val cloth =
        when (tone) {
            NoticeTone.INFO -> ProueColors.Frise
            NoticeTone.ADVICE -> ProueColors.Coque
            NoticeTone.WARNING -> ProueColors.Rouge
        }
    val ink =
        when (tone) {
            NoticeTone.INFO -> ProueColors.Bois
            NoticeTone.ADVICE -> ProueColors.Chaux
            NoticeTone.WARNING -> ProueColors.Blanc
        }
    Row(
        modifier
            .clip(QueueDAronde)
            .background(cloth)
            .drawWithCache {
                val stitch = PathEffect.dashPathEffect(floatArrayOf(STITCH.toPx(), STITCH.toPx()))
                val inset = HEM.toPx()
                val width = THREAD.toPx()
                val notch = size.height * NOTCH
                onDrawBehind {
                    val color = ink.copy(alpha = THREAD_ALPHA)
                    drawLine(color, Offset(notch, inset), Offset(size.width - notch, inset), width, pathEffect = stitch)
                    val low = size.height - inset
                    drawLine(color, Offset(notch, low), Offset(size.width - notch, low), width, pathEffect = stitch)
                }
            }.padding(horizontal = Spacing.l, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(ICON))
        Text(
            text,
            style = FleuveTheme.type.bodyStrong.copy(color = ink, fontSize = SIZE, lineHeight = LINE),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Rectangle entaillé d'un V à chaque bout. */
private val QueueDAronde =
    GenericShape { size, _ ->
        val notch = size.height * NOTCH
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width - notch, size.height / 2)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        lineTo(notch, size.height / 2)
        close()
    }

private const val NOTCH = 0.26f
private const val THREAD_ALPHA = 0.45f
private val STITCH = 4.dp
private val HEM = 3.dp
private val THREAD = 1.dp
private val ICON = 22.dp
private val SIZE = 15.sp
private val LINE = 17.sp
