package dev.kevin.kevpirogue.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.rules.Track
import dev.kevin.kevpirogue.scene.BoardGeometry
import dev.kevin.kevpirogue.scene.Pt
import dev.kevin.kevpirogue.ui.theme.FleuveColors
import dev.kevin.kevpirogue.ui.theme.colors

/** Un point du plateau en coordonnées de dessin. */
fun Pt.offset(): Offset = Offset(x, y)

/**
 * Le décor de la course : la rive, le fleuve en boucle et ses cases, les pontons (quand la règle est en
 * jeu), les bras de rivière des camps en course, leurs villages et l'île du débarcadère au centre.
 */
fun DrawScope.drawRiver(
    g: BoardGeometry,
    config: RaceConfig,
) {
    drawRoundRect(FleuveColors.Bank, Offset.Zero, size, CornerRadius(g.river * CORNER))
    drawLoop(g)
    config.camps.forEach { drawChannel(g, it) }
    drawIsland(g)
    drawSquares(g, config)
    config.camps.forEach { drawVillage(g, it) }
}

private fun DrawScope.drawLoop(g: BoardGeometry) {
    val path = Path()
    for (k in 0..LOOP_SAMPLES) {
        val p = g.loop(k * Track.LOOP / LOOP_SAMPLES.toFloat()).at
        if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, FleuveColors.BankDeep, style = Stroke(g.river * BANK_EDGE))
    drawPath(path, FleuveColors.WaterDeep, style = Stroke(g.river))
    drawPath(path, FleuveColors.Water, style = Stroke(g.river * WATER))
    val dash = PathEffect.dashPathEffect(floatArrayOf(g.step * CURRENT_DASH, g.step * CURRENT_GAP))
    drawPath(path, FleuveColors.WaterLight, style = Stroke(g.river * CURRENT_LINE, cap = StrokeCap.Round, pathEffect = dash))
}

/** Le bras de rivière d'un camp, du coin où il entre à l'eau jusqu'à l'île, et ses cinq cases. */
private fun DrawScope.drawChannel(
    g: BoardGeometry,
    camp: Camp,
) {
    val from = g.startCorner(camp).offset()
    val to = g.center.offset()
    drawLine(FleuveColors.BankDeep, from, to, g.river * CHANNEL * BANK_EDGE, StrokeCap.Round)
    drawLine(FleuveColors.Water, from, to, g.river * CHANNEL, StrokeCap.Round)
    for (k in 1..Track.CHANNEL) {
        val c = g.channel(camp, k).at.offset()
        drawCircle(camp.colors.main.copy(alpha = CHANNEL_DOT), g.step * SQUARE, c)
        drawCircle(camp.colors.dark, g.step * SQUARE, c, style = Stroke(g.step * SQUARE_RING))
    }
}

/** L'île du débarcadère : sable, rive, et l'anneau de planches où accostent les pirogues arrivées. */
private fun DrawScope.drawIsland(g: BoardGeometry) {
    val c = g.center.offset()
    drawCircle(FleuveColors.BankDeep, g.island * ISLAND_EDGE, c)
    drawCircle(FleuveColors.Island, g.island, c)
    val planks = PathEffect.dashPathEffect(floatArrayOf(g.step * PLANK, g.step * PLANK_GAP))
    drawCircle(FleuveColors.Wood, g.island * DOCK, c, style = Stroke(g.step * DOCK_WIDTH, pathEffect = planks))
}

/** Les quarante cases du fleuve : un rond clair ; aux départs, l'emblème du camp ; aux pontons, des planches. */
private fun DrawScope.drawSquares(
    g: BoardGeometry,
    config: RaceConfig,
) {
    val pontons = Rule.PONTONS in config.rules
    for (k in 0 until Track.LOOP) {
        val b = g.loop(k.toFloat())
        val c = b.at.offset()
        val camp = config.camps.firstOrNull { Track.startSquare(it) == k }
        if (pontons && k in Track.PONTONS) {
            rotate(b.heading + QUARTER, c) {
                val half = g.river * PONTON_LENGTH / 2
                drawRoundRect(
                    FleuveColors.WoodDeep,
                    Offset(c.x - half, c.y - g.step * PONTON_WIDTH / 2),
                    Size(half * 2, g.step * PONTON_WIDTH),
                    CornerRadius(g.step * PONTON_WIDTH / 3),
                )
                drawLine(FleuveColors.Wood, Offset(c.x - half, c.y), Offset(c.x + half, c.y), g.step * PONTON_WIDTH * PLANK_LINE)
            }
        }
        if (camp != null) {
            drawCircle(FleuveColors.Paper, g.step * START, c)
            drawCircle(camp.colors.dark, g.step * START, c, style = Stroke(g.step * SQUARE_RING * 2))
            drawEmblem(camp, c, g.step * START * START_EMBLEM, camp.colors.dark)
        } else {
            drawCircle(FleuveColors.WaterLight, g.step * SQUARE, c)
        }
    }
}

/** Le village d'un camp : une plage, une case au toit de paille et le fanion à l'emblème du camp. */
private fun DrawScope.drawVillage(
    g: BoardGeometry,
    camp: Camp,
) {
    val c = g.village(camp).offset()
    val p = g.pirogue
    drawOval(FleuveColors.Island, Offset(c.x - p * BEACH_W / 2, c.y - p * BEACH_H / 2), Size(p * BEACH_W, p * BEACH_H))
    val toCenter = (g.center - g.village(camp)).unit()
    val hut = Offset(c.x - toCenter.x * p * HUT_BACK, c.y - toCenter.y * p * HUT_BACK)
    drawCircle(FleuveColors.WoodDeep, p * HUT, hut)
    drawCircle(FleuveColors.SunDeep, p * HUT * ROOF, hut)
    val pole = Offset(hut.x + p * HUT, hut.y)
    drawLine(FleuveColors.WoodDeep, pole, Offset(pole.x, pole.y - p * FLAG_POLE), p * POLE_WIDTH, StrokeCap.Round)
    val flag = Offset(pole.x + p * FLAG / 2, pole.y - p * FLAG_POLE + p * FLAG / 2)
    drawRoundRect(camp.colors.main, Offset(pole.x, pole.y - p * FLAG_POLE), Size(p * FLAG, p * FLAG), CornerRadius(p * FLAG / 5))
    drawEmblem(camp, flag, p * FLAG * FLAG_EMBLEM, FleuveColors.Paper)
}

private const val CORNER = 0.6f
private const val LOOP_SAMPLES = 400
private const val BANK_EDGE = 1.12f
private const val WATER = 0.82f
private const val CURRENT_LINE = 0.05f
private const val CURRENT_DASH = 0.35f
private const val CURRENT_GAP = 0.65f
private const val CHANNEL = 0.72f
private const val CHANNEL_DOT = 0.35f
private const val ISLAND_EDGE = 1.08f
private const val DOCK = 0.95f
private const val DOCK_WIDTH = 0.28f
private const val PLANK = 0.18f
private const val PLANK_GAP = 0.06f
private const val SQUARE = 0.16f
private const val SQUARE_RING = 0.05f
private const val START = 0.3f
private const val START_EMBLEM = 0.62f
private const val PONTON_LENGTH = 1.05f
private const val PONTON_WIDTH = 0.42f
private const val PLANK_LINE = 0.25f
private const val QUARTER = 90f
private const val BEACH_W = 2.4f
private const val BEACH_H = 2.1f
private const val HUT = 0.32f
private const val ROOF = 0.78f
private const val HUT_BACK = 1.35f
private const val FLAG_POLE = 0.85f
private const val POLE_WIDTH = 0.06f
private const val FLAG = 0.4f
private const val FLAG_EMBLEM = 0.36f
