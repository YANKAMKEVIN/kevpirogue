package dev.kevin.kevpirogue.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.campaign.FreeRace
import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.presentation.album.AlbumUiState
import dev.kevin.kevpirogue.presentation.album.AlbumViewModel
import dev.kevin.kevpirogue.presentation.album.StageCard
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.album_best_streak
import dev.kevin.kevpirogue.resources.album_beyond
import dev.kevin.kevpirogue.resources.album_dice
import dev.kevin.kevpirogue.resources.album_dice_text
import dev.kevin.kevpirogue.resources.album_hull
import dev.kevin.kevpirogue.resources.album_hull_locked
import dev.kevin.kevpirogue.resources.album_hulls
import dev.kevin.kevpirogue.resources.album_hulls_text
import dev.kevin.kevpirogue.resources.album_locked
import dev.kevin.kevpirogue.resources.album_progress
import dev.kevin.kevpirogue.resources.album_stamp_done
import dev.kevin.kevpirogue.resources.album_stamp_todo
import dev.kevin.kevpirogue.resources.album_title
import dev.kevin.kevpirogue.resources.back
import dev.kevin.kevpirogue.resources.journal_count
import dev.kevin.kevpirogue.resources.setup_score
import dev.kevin.kevpirogue.resources.stars
import dev.kevin.kevpirogue.ui.components.FleuveIcons
import dev.kevin.kevpirogue.ui.components.MenuScaffold
import dev.kevin.kevpirogue.ui.components.Panel
import dev.kevin.kevpirogue.ui.components.ProgressGauge
import dev.kevin.kevpirogue.ui.game.drawDieFace
import dev.kevin.kevpirogue.ui.game.drawEmblem
import dev.kevin.kevpirogue.ui.game.drawPirogue
import dev.kevin.kevpirogue.ui.proue.CoinsCoupes
import dev.kevin.kevpirogue.ui.proue.PetitsCoinsCoupes
import dev.kevin.kevpirogue.ui.text.stageName
import dev.kevin.kevpirogue.ui.theme.Dimens
import dev.kevin.kevpirogue.ui.theme.FleuveColors
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import dev.kevin.kevpirogue.ui.theme.colors
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack, { viewModel.onHullChosen(it) })
}

/**
 * Le carnet : une page par étape, tamponnée quand ses dix défis sont gagnés ; les motifs de coque
 * ouverts par les coffres (on choisit le sien) ; le dé depuis toujours, la meilleure série de défis du
 * jour et les courses libres.
 */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
    onChooseHull: (Int) -> Unit = {},
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = FleuveTheme.type.bodyStrong,
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Text(pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond), style = FleuveTheme.type.body)
            }
            Hulls(state, onChooseHull)
            DiceStats(state.faces)
            if (state.racePlayed > 0) {
                Text(stringResource(Res.string.setup_score, state.raceWins, state.racePlayed), style = FleuveTheme.type.body)
            }
        }
    }
}

@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CoinsCoupes)
            .background(if (reached) ProueColors.Bois else ProueColors.Bois.copy(alpha = LOCKED_PLANK))
            .border(Dimens.border, if (card.current) ProueColors.Frise else ProueColors.BoisJoint, CoinsCoupes)
            .padding(Spacing.m)
            .testTag("etape-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                stringResource(stageName(card.index)),
                style = FleuveTheme.type.heading.copy(color = if (card.current) ProueColors.Frise else ProueColors.Chaux),
            )
            if (reached) {
                ProgressGauge(card.won / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = FleuveTheme.type.label,
                )
            } else {
                Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = FleuveTheme.type.label)
            }
        }
    }
}

/** Le tampon de l'étape : un emblème de camp à l'encre une fois gagnée, un cadenas sinon. */
@Composable
private fun Stamp(card: StageCard) {
    val camp = Camp.entries[card.index % Camp.entries.size]
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(Modifier.size(Dimens.stamp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(ProueColors.Chaux, r * OUTER, c)
                drawCircle(camp.colors.dark, r * OUTER, c, style = Stroke(r * RING))
                drawCircle(camp.colors.dark, r * INNER, c, style = Stroke(r * THIN))
                drawEmblem(camp, c, r * SYMBOL, camp.colors.dark)
            }
        } else {
            Icon(FleuveIcons.Lock, contentDescription = null, tint = ProueColors.ChauxPassee, modifier = Modifier.size(Dimens.icon))
        }
    }
}

/** Les motifs de coque : l'uni de départ, un par coffre ouvert ; les autres restent sous cadenas. */
@Composable
private fun Hulls(
    state: AlbumUiState,
    onChoose: (Int) -> Unit,
) {
    Panel(Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.album_hulls), style = FleuveTheme.type.heading)
        Text(stringResource(Res.string.album_hulls_text), style = FleuveTheme.type.label)
        List(FreeRace.HULLS) { it }.chunked(HULLS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                row.forEach { i -> HullSwatch(i, open = i < state.hullsOpen, chosen = i == state.hull) { onChoose(i) } }
            }
        }
    }
}

@Composable
private fun HullSwatch(
    index: Int,
    open: Boolean,
    chosen: Boolean,
    onClick: () -> Unit,
) {
    val label =
        if (open) stringResource(Res.string.album_hull, index + 1) else stringResource(Res.string.album_hull_locked, index + 1)
    val shape = PetitsCoinsCoupes
    Box(
        Modifier
            .size(Dimens.hullSwatch)
            .clip(shape)
            .background(FleuveColors.Water)
            .border(if (chosen) Dimens.border * 2 else Dimens.border, if (chosen) ProueColors.Frise else ProueColors.BoisJoint, shape)
            .selectable(chosen, enabled = open, role = Role.RadioButton, onClick = onClick)
            .testTag("motif-$index")
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(Dimens.hullSwatch).clearAndSetSemantics {}) {
            val c = Offset(size.width / 2, size.height / 2)
            drawPirogue(Camp.ETOILE, c, -HULL_TILT, size.width * HULL_LENGTH, pattern = index, alpha = if (open) 1f else LOCKED_ALPHA)
        }
        if (!open) Icon(FleuveIcons.Lock, contentDescription = null, tint = FleuveColors.White, modifier = Modifier.size(Dimens.icon))
        if (chosen) {
            Icon(
                FleuveIcons.Check,
                contentDescription = null,
                tint = ProueColors.Bois,
                modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.xxs).size(Dimens.icon * CHECK_SCALE),
            )
        }
    }
}

/** Le dé depuis toujours : chaque face et le nombre de fois qu'elle est sortie dans les courses finies. */
@Composable
private fun DiceStats(faces: List<Long>) {
    val counts = faces.map { it.toInt() }
    val spoken = counts.mapIndexed { i, n -> stringResource(Res.string.journal_count, i + 1, n) }.joinToString(", ")
    Panel(Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.album_dice), style = FleuveTheme.type.heading)
        Text(stringResource(Res.string.album_dice_text), style = FleuveTheme.type.label)
        Row(
            Modifier.fillMaxWidth().testTag("carnet-des").clearAndSetSemantics { contentDescription = spoken },
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            counts.forEachIndexed { i, n ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Canvas(Modifier.size(Dimens.journalFace)) {
                        drawDieFace(Offset(size.width / 2, size.height / 2), size.minDimension * DIE_FILL, i + 1, ProueColors.Bois)
                    }
                    Text(n.toString(), style = FleuveTheme.type.label)
                }
            }
        }
    }
}

private const val STAMP_TILT = -12f
private const val OUTER = 0.9f
private const val INNER = 0.72f
private const val RING = 0.1f
private const val THIN = 0.04f
private const val SYMBOL = 0.42f
private const val HULLS_PER_ROW = 4
private const val HULL_TILT = 20f
private const val HULL_LENGTH = 0.8f
private const val LOCKED_ALPHA = 0.35f
private const val LOCKED_PLANK = 0.55f
private const val CHECK_SCALE = 0.7f
private const val DIE_FILL = 0.86f
