package dev.kevin.kevpirogue.ui.proue

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing

/** Coins coupés à la scie : la forme des panneaux et des rangées, à la place des cartes arrondies. */
val CoinsCoupes = CutCornerShape(10.dp)
val PetitsCoinsCoupes = CutCornerShape(6.dp)

/**
 * Le support des textes hors du plateau : un bordé de bois sombre, ses joints de planches, coiffé de la
 * frise des coques. Les textes y sont écrits à la chaux.
 */
@Composable
fun Bordage(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(CoinsCoupes)
            .drawWithCache {
                val band = FRISE.toPx()
                val teeth = friseTeeth(size.width, 0f, band)
                val plank = PLANK.toPx()
                val seam = SEAM.toPx()
                onDrawBehind {
                    drawRect(ProueColors.Bois)
                    var y = band + plank
                    while (y < size.height) {
                        drawLine(ProueColors.BoisJoint, Offset(0f, y), Offset(size.width, y), seam)
                        y += plank
                    }
                    drawFrise(teeth, 0f, band)
                }
            }.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.l, top = Spacing.l + FRISE),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}

/**
 * Une rangée à choisir (adversaire, longueur, étape) : une planche posée sur le bordé. Choisie, elle
 * est peinte en bleu de coque et cerclée de jaune ; la coche ou le rond dit la même chose sans couleur.
 */
fun Modifier.rangee(chosen: Boolean): Modifier =
    clip(PetitsCoinsCoupes)
        .background(if (chosen) ProueColors.Coque else ProueColors.Planche)
        .border(Dimens.border, if (chosen) ProueColors.Frise else ProueColors.BoisJoint, PetitsCoinsCoupes)

private val PLANK = 44.dp
private val SEAM = 1.5.dp
