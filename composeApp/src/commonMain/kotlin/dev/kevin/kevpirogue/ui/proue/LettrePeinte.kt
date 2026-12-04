package dev.kevin.kevpirogue.ui.proue

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevpirogue.ui.theme.ProueColors

/**
 * Lettres peintes à la main comme sur une proue : la couleur franche, et dessous une ombre portée nette
 * (sans flou), décalée vers le bas à droite. Sert au nom du jeu et aux titres d'émotion.
 */
@Composable
fun LettrePeinte(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    shade: Color = ProueColors.BoisJoint,
    drop: Dp = 2.5.dp,
    textAlign: TextAlign = TextAlign.Center,
    maxLines: Int = Int.MAX_VALUE,
) {
    val offset = with(LocalDensity.current) { drop.toPx() }
    Text(
        text,
        style = style.copy(shadow = Shadow(shade, Offset(offset, offset), 0f)),
        textAlign = textAlign,
        maxLines = maxLines,
        modifier = modifier,
    )
}
