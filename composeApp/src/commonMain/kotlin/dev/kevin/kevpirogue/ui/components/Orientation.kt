package dev.kevin.kevpirogue.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Téléphone couché : plus large que haut et trop bas pour empiler l'écran. Les écrans passent alors sur
 * deux colonnes (l'ordinateur, assez haut, garde la mise en page du téléphone debout).
 */
fun isLowLandscape(
    width: Dp,
    height: Dp,
): Boolean = width > height && height < LOW_HEIGHT

private val LOW_HEIGHT = 560.dp
