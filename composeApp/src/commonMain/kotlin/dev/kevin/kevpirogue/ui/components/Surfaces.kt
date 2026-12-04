package dev.kevin.kevpirogue.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.kevin.kevpirogue.ui.proue.Frise
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import dev.kevin.kit.ui.skin.LocalGameSkin

/** Fond de tous les écrans : celui de l'habillage, contenu dans la zone sûre. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    LocalGameSkin.current.Backdrop(modifier, content)
}

/** Le support des textes hors du plateau : le panneau de l'habillage. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    LocalGameSkin.current.Panel(modifier, content)
}

/** Écran secondaire (réglages, carnet) : bouton retour, titre souligné de la frise, contenu centré de largeur bornée. */
@Composable
fun MenuScaffold(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(Modifier.testTag(tag)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(FleuveIcons.Back, backLabel, onBack, Modifier.testTag("retour"))
                Text(
                    title,
                    style = FleuveTheme.type.title,
                    maxLines = 1,
                    modifier = Modifier.padding(start = Spacing.m).semantics { heading() },
                )
            }
            Frise()
            Column(
                Modifier
                    .widthIn(max = Dimens.contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.l)
                    .padding(top = Spacing.m)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

/** Rangée d'étoiles : [count] pleines sur [of]. La couleur n'est pas seule à parler : les vides sont creuses. */
@Composable
fun StarRow(
    count: Int,
    modifier: Modifier = Modifier,
    of: Int = MAX_STARS,
    size: Dp = Dimens.star,
) {
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        repeat(of) { i ->
            Icon(
                FleuveIcons.Star,
                contentDescription = null,
                tint = if (i < count) ProueColors.Frise else ProueColors.ChauxPassee.copy(alpha = EMPTY_STAR),
                modifier = Modifier.size(size),
            )
        }
    }
}

/** Jauge de progression (vers le prochain coffre) : celle de l'habillage. */
@Composable
fun ProgressGauge(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    LocalGameSkin.current.Gauge(fraction, modifier)
}

const val MAX_STARS = 3
private const val EMPTY_STAR = 0.4f
