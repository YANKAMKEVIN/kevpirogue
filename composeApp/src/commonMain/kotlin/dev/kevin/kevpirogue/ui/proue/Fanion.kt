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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing

/**
 * Le fanion rouge hissé à la poupe : il porte un compte (les étoiles gagnées). Sa pointe est fendue en
 * queue d'aronde ; l'icône est peinte en jaune, le chiffre en blanc.
 */
@Composable
fun Fanion(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .clip(FanionShape)
            .background(ProueColors.Rouge)
            .padding(start = Spacing.m, end = Spacing.m + TAIL, top = Spacing.xs, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(icon, contentDescription = null, tint = ProueColors.Frise, modifier = Modifier.size(Dimens.star))
        Text(text, style = FleuveTheme.type.number.copy(color = ProueColors.Blanc))
    }
}

/** Rectangle fendu d'un V à droite. */
private val FanionShape =
    GenericShape { size, _ ->
        val notch = size.height * NOTCH
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width - notch, size.height / 2)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }

/**
 * La plaque d'un camp dans la barre de course : une petite coque, poupe carrée à gauche (où se tient le
 * portrait), proue en pointe à droite.
 */
val CoqueDeCamp =
    GenericShape { size, _ ->
        val bow = size.height * BOW
        val corner = size.height * CORNER
        moveTo(corner, 0f)
        lineTo(size.width - bow, 0f)
        cubicTo(size.width - bow * 0.4f, 0f, size.width, size.height * 0.3f, size.width, size.height / 2)
        cubicTo(size.width, size.height * 0.7f, size.width - bow * 0.4f, size.height, size.width - bow, size.height)
        lineTo(corner, size.height)
        cubicTo(0f, size.height, 0f, size.height, 0f, size.height - corner)
        lineTo(0f, corner)
        cubicTo(0f, 0f, 0f, 0f, corner, 0f)
        close()
    }

private const val NOTCH = 0.4f
private const val BOW = 0.6f
private const val CORNER = 0.2f
private val TAIL = 8.dp
