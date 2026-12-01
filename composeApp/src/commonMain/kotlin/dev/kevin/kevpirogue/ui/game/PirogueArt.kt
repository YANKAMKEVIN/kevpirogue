package dev.kevin.kevpirogue.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.ui.theme.FleuveColors
import dev.kevin.kevpirogue.ui.theme.colors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * L'emblème d'un camp, de rayon [r] centré en [c] : étoile, croissant de lune, poisson ou losange. Chaque
 * camp a le sien, pour qu'on ne le reconnaisse jamais à la seule couleur.
 */
fun DrawScope.drawEmblem(
    camp: Camp,
    c: Offset,
    r: Float,
    color: Color,
) {
    val p = Path()
    when (camp) {
        Camp.ETOILE -> {
            for (i in 0 until STAR_POINTS * 2) {
                val radius = if (i % 2 == 0) r else r * STAR_INNER
                val a = PI * (i / STAR_POINTS.toDouble()) - PI / 2
                val x = c.x + radius * cos(a).toFloat()
                val y = c.y + radius * sin(a).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
        }
        Camp.LUNE -> {
            p.moveTo(c.x + r * 0.3f, c.y - r * 0.95f)
            p.cubicTo(c.x - r * 1.25f, c.y - r * 0.9f, c.x - r * 1.25f, c.y + r * 0.9f, c.x + r * 0.3f, c.y + r * 0.95f)
            p.cubicTo(c.x - r * 0.5f, c.y + r * 0.55f, c.x - r * 0.5f, c.y - r * 0.55f, c.x + r * 0.3f, c.y - r * 0.95f)
        }
        Camp.POISSON -> {
            p.moveTo(c.x + r, c.y)
            p.quadraticTo(c.x + r * 0.1f, c.y - r * 0.8f, c.x - r * 0.45f, c.y)
            p.quadraticTo(c.x + r * 0.1f, c.y + r * 0.8f, c.x + r, c.y)
            p.close()
            p.moveTo(c.x - r * 0.35f, c.y)
            p.lineTo(c.x - r, c.y - r * 0.6f)
            p.lineTo(c.x - r, c.y + r * 0.6f)
        }
        Camp.LOSANGE -> {
            p.moveTo(c.x, c.y - r)
            p.lineTo(c.x + r * DIAMOND_W, c.y)
            p.lineTo(c.x, c.y + r)
            p.lineTo(c.x - r * DIAMOND_W, c.y)
        }
    }
    p.close()
    drawPath(p, color)
}

/** Forme d'une coque de pirogue de longueur [length], proue vers la droite, centrée en [c]. */
private fun hullPath(
    c: Offset,
    length: Float,
    width: Float,
): Path {
    val half = length / 2
    val p = Path()
    p.moveTo(c.x + half, c.y)
    p.cubicTo(c.x + half * BELLY, c.y - width * SIDE, c.x - half * BELLY, c.y - width * SIDE, c.x - half, c.y - width * STERN)
    p.lineTo(c.x - half, c.y + width * STERN)
    p.cubicTo(c.x - half * BELLY, c.y + width * SIDE, c.x + half * BELLY, c.y + width * SIDE, c.x + half, c.y)
    p.close()
    return p
}

/**
 * Une pirogue du camp [camp], centrée en [c], cap [heading] en degrés, longueur [length] : coque à la
 * couleur du camp (motif [pattern] pour le joueur), intérieur en bois et emblème du camp au milieu.
 * [glow] l'entoure de soleil (indice, tutoriel) ; [alpha] l'estompe (aperçu de destination).
 */
fun DrawScope.drawPirogue(
    camp: Camp,
    c: Offset,
    heading: Float,
    length: Float,
    pattern: Int = 0,
    glow: Boolean = false,
    alpha: Float = 1f,
) {
    val width = length * WIDTH
    val colors = camp.colors
    rotate(heading, c) {
        if (glow) {
            val halo = FleuveColors.Sun.copy(alpha = GLOW_ALPHA * alpha)
            drawOval(halo, Offset(c.x - length * HALO, c.y - width), Size(length * HALO * 2, width * 2))
        }
        val shadow = FleuveColors.Shadow
        drawOval(shadow.copy(alpha = shadow.alpha * alpha), Offset(c.x - length / 2, c.y - width * SHADOW_DROP), Size(length, width))
        val hull = hullPath(c, length, width)
        drawPath(hull, colors.main.copy(alpha = alpha))
        if (pattern > 0) clipPath(hull) { drawHullPattern(pattern, c, length, width, alpha) }
        drawPath(hullPath(c, length * INNER, width * INNER), FleuveColors.Wood.copy(alpha = alpha))
        drawPath(hull, colors.dark.copy(alpha = alpha), style = Stroke(width * OUTLINE))
        drawCircle(FleuveColors.Paper.copy(alpha = alpha), width * BADGE, c)
        drawEmblem(camp, c, width * BADGE * EMBLEM, colors.dark.copy(alpha = alpha))
    }
}

/** Les motifs de coque ouverts par les coffres : rayures, pois, zigzag, triangles, vagues, damier. */
private fun DrawScope.drawHullPattern(
    pattern: Int,
    c: Offset,
    length: Float,
    width: Float,
    alpha: Float,
) {
    val ink = FleuveColors.Paper.copy(alpha = PATTERN_ALPHA * alpha)
    val left = c.x - length / 2
    val step = length / PATTERN_STEPS
    val line = width * PATTERN_LINE
    when (pattern) {
        1 ->
            for (i in 1 until PATTERN_STEPS step 2) {
                drawLine(ink, Offset(left + i * step, c.y - width), Offset(left + i * step, c.y + width), line)
            }
        2 ->
            for (i in 1 until PATTERN_STEPS) {
                drawCircle(ink, line, Offset(left + i * step, c.y + if (i % 2 == 0) -width * 0.3f else width * 0.3f))
            }
        3 -> {
            val z = Path()
            z.moveTo(left, c.y)
            for (i in 1..PATTERN_STEPS) z.lineTo(left + i * step, c.y + if (i % 2 == 0) -width * 0.35f else width * 0.35f)
            drawPath(z, ink, style = Stroke(line, cap = StrokeCap.Round))
        }
        4 ->
            for (i in 0 until PATTERN_STEPS) {
                val t = Path()
                t.moveTo(left + i * step, c.y - width)
                t.lineTo(left + (i + 0.5f) * step, c.y - width * 0.2f)
                t.lineTo(left + (i + 1) * step, c.y - width)
                t.close()
                drawPath(t, ink)
            }
        5 -> {
            val w = Path()
            w.moveTo(left, c.y + width * 0.25f)
            for (i in 0 until PATTERN_STEPS) {
                val crest = c.y + width * if (i % 2 == 0) -0.2f else 0.7f
                w.quadraticTo(left + (i + 0.5f) * step, crest, left + (i + 1) * step, c.y + width * 0.25f)
            }
            drawPath(w, ink, style = Stroke(line, cap = StrokeCap.Round))
        }
        else ->
            for (i in 0 until PATTERN_STEPS) {
                val y = if (i % 2 == 0) c.y - width else c.y
                drawRect(ink, Offset(left + i * step, y), Size(step, width))
            }
    }
}

private const val STAR_POINTS = 5
private const val STAR_INNER = 0.45f
private const val DIAMOND_W = 0.7f
private const val WIDTH = 0.34f
private const val BELLY = 0.55f
private const val SIDE = 0.62f
private const val STERN = 0.06f
private const val INNER = 0.72f
private const val OUTLINE = 0.09f
private const val BADGE = 0.36f
private const val EMBLEM = 0.72f
private const val GLOW_ALPHA = 0.85f
private const val HALO = 0.62f
private const val SHADOW_DROP = 0.3f
private const val PATTERN_ALPHA = 0.6f
private const val PATTERN_STEPS = 8
private const val PATTERN_LINE = 0.12f
