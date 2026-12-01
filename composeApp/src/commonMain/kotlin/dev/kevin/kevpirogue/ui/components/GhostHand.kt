package dev.kevin.kevpirogue.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveColors

/** La main fantôme des tutoriels : elle montre où toucher en tapotant doucement. */
@Composable
fun GhostHand(modifier: Modifier = Modifier) {
    val beat by pulse(active = true)
    Icon(
        FleuveIcons.Hand,
        contentDescription = null,
        tint = FleuveColors.Ink,
        modifier =
            modifier
                .size(Dimens.hand)
                .clearAndSetSemantics {}
                .graphicsLayer {
                    translationY = beat * size.height * TAP
                    alpha = GHOST
                },
    )
}

private const val TAP = 0.14f
private const val GHOST = 0.92f
