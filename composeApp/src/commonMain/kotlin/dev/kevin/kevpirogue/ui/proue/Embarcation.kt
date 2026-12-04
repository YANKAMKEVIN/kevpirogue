package dev.kevin.kevpirogue.ui.proue

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevpirogue.ui.components.Mascot
import dev.kevin.kevpirogue.ui.components.Mood
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kit.ui.skin.idlePhase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * L'affiche de l'accueil est une pirogue : la coque bleue vue de côté, sa frise jaune perlée de rouge le
 * long du plat-bord, sa ligne de flottaison rouge, l'étoile du camp à la proue, et le nom du jeu peint
 * à la main sur le bordé. Bouba est assis dedans. La pirogue tangue doucement sur le fleuve (mouvement
 * au repos, coupé si le système demande moins d'animations). À la victoire, la même pirogue porte le titre
 * gagné et Bouba y lève les bras ([mood]).
 */
@Composable
fun Embarcation(
    title: String,
    modifier: Modifier = Modifier,
    mood: Mood = Mood.HAPPY,
) {
    val swell = idlePhase(SWELL_MS, backAndForth = true, rest = 0.5f)
    BoxWithConstraints(
        modifier
            .widthIn(max = MAX_WIDTH)
            .fillMaxWidth()
            .height(HEIGHT)
            .graphicsLayer {
                val wave = sin((swell.value - 0.5f) * PI.toFloat())
                translationY = wave * SWELL.toPx()
                rotationZ = wave * ROLL
            }.semantics(mergeDescendants = true) {
                heading()
                contentDescription = title.replace('\n', ' ')
            },
    ) {
        val width = maxWidth
        Mascot(mood, Modifier.size(MASCOT).offset(x = width * MASCOT_AT, y = 0.dp))
        Coque(Modifier.fillMaxWidth().height(RISE + BODY + WAKE).align(Alignment.BottomCenter))
        val lines = remember(title) { paintedLines(title) }
        val longest = lines.maxOf { it.length }.coerceAtLeast(1)
        val letter =
            minOf(width.value * LETTER, MAX_LETTER, width.value * TEXT_SPAN / (longest * LETTER_WIDTH)).sp
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = width * TEXT_AT, y = -(WAKE + WATERLINE + TEXT_GAP))
                .width(width * TEXT_SPAN)
                .clearAndSetSemantics {},
        ) {
            lines.forEachIndexed { i, line ->
                LettrePeinte(
                    line,
                    FleuveTheme.type.display.copy(
                        fontSize = letter,
                        lineHeight = letter * LEADING,
                        color = if (i == 0) ProueColors.Chaux else ProueColors.Frise,
                    ),
                    shade = ProueColors.CoqueOmbre,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Le titre en une ou deux lignes de peinture : coupé là où il le demande (retour à la ligne), sinon, s'il
 * est long, à l'espace le plus proche du milieu.
 */
internal fun paintedLines(title: String): List<String> {
    if ('\n' in title) return title.split('\n').take(2)
    if (title.length <= ONE_LINE) return listOf(title)
    val middle = title.length / 2
    val cut = title.indices.filter { title[it] == ' ' }.minByOrNull { abs(it - middle) } ?: return listOf(title)
    return listOf(title.substring(0, cut), title.substring(cut + 1))
}

/** La coque peinte. Ses tracés ne sont calculés qu'une fois par taille. */
@Composable
private fun Coque(modifier: Modifier) {
    Box(
        modifier.drawWithCache {
            val g = HullGeometry(size.width, RISE.toPx(), BODY.toPx(), MARGIN.toPx())
            val hull = g.hull()
            val sheer = g.sheer()
            val star = starPath(Offset(size.width * STAR_AT, g.rise + g.body * STAR_DOWN), STAR.toPx())
            val paint = Brush.verticalGradient(listOf(ProueColors.Coque, ProueColors.CoqueOmbre), g.rise, g.keel)
            val band = BAND.toPx()
            val bead = BEAD.toPx()
            val waterline = WATERLINE.toPx()
            val line = LINE.toPx()
            onDrawBehind {
                clipPath(hull) {
                    drawRect(paint)
                    drawPath(sheer, ProueColors.Frise, style = Stroke(band * 2))
                    translate(top = band) { drawPath(sheer, ProueColors.Rouge, style = Stroke(line * 2)) }
                    translate(top = band + line * 3) { drawPath(sheer, ProueColors.Chaux, style = Stroke(line)) }
                    for (i in 1 until BEADS) {
                        val p = g.onSheer(i / BEADS.toFloat())
                        drawCircle(if (i % 2 == 0) ProueColors.Rouge else ProueColors.Coque, bead, Offset(p.x, p.y + band * BEAD_DOWN))
                    }
                    drawRect(ProueColors.Rouge, Offset(0f, g.keel - waterline), Size(size.width, waterline))
                    drawRect(ProueColors.Chaux, Offset(0f, g.keel - waterline - line * 2), Size(size.width, line))
                }
                drawCircle(ProueColors.Chaux, STAR.toPx() * DISC, Offset(size.width * STAR_AT, g.rise + g.body * STAR_DOWN))
                drawPath(star, ProueColors.Rouge)
                drawPath(hull, ProueColors.BoisJoint, style = Stroke(line * 1.5f))
                val wake = g.keel + WAKE.toPx() / 2
                val ripple = ProueColors.Chaux.copy(alpha = RIPPLE)
                drawLine(ripple, Offset(size.width * 0.06f, wake), Offset(size.width * 0.3f, wake), line, StrokeCap.Round)
                drawLine(ripple, Offset(size.width * 0.38f, wake), Offset(size.width * 0.52f, wake), line, StrokeCap.Round)
                drawLine(ripple, Offset(size.width * 0.62f, wake), Offset(size.width * 0.9f, wake), line, StrokeCap.Round)
            }
        },
    )
}

/**
 * La silhouette de la pirogue dans son rectangle : la poupe à gauche, le plat-bord qui se creuse puis
 * remonte jusqu'à la pointe de la proue, en haut à droite, et la quille plate. [rise] est la hauteur dont
 * la proue dépasse le plat-bord, [body] la hauteur du bordé.
 */
internal class HullGeometry(
    val width: Float,
    val rise: Float,
    val body: Float,
    private val margin: Float,
) {
    val keel = rise + body
    private val stern = Offset(margin, rise - body * STERN_LIFT)
    private val dip1 = Offset(width * 0.3f, rise + body * SHEER_DIP)
    private val dip2 = Offset(width * 0.64f, rise + body * SHEER_DIP)
    private val tip = Offset(width - margin, 0f)

    /** Le plat-bord seul, de la poupe à la pointe de la proue. */
    fun sheer(): Path =
        Path().apply {
            moveTo(stern.x, stern.y)
            cubicTo(dip1.x, dip1.y, dip2.x, dip2.y, tip.x, tip.y)
        }

    /** Toute la coque. */
    fun hull(): Path =
        Path().apply {
            moveTo(stern.x, stern.y)
            cubicTo(dip1.x, dip1.y, dip2.x, dip2.y, tip.x, tip.y)
            cubicTo(width * 0.93f, rise + body * 0.5f, width * 0.84f, keel, width * 0.66f, keel)
            lineTo(margin + body * 0.34f, keel)
            cubicTo(margin + body * 0.1f, keel, margin, keel - body * 0.4f, stern.x, stern.y)
            close()
        }

    /** Un point du plat-bord, [t] allant de 0 (poupe) à 1 (pointe de la proue). */
    fun onSheer(t: Float): Offset {
        val u = 1f - t
        val a = u * u * u
        val b = 3f * u * u * t
        val c = 3f * u * t * t
        val d = t * t * t
        return Offset(a * stern.x + b * dip1.x + c * dip2.x + d * tip.x, a * stern.y + b * dip1.y + c * dip2.y + d * tip.y)
    }
}

/** Une étoile à cinq branches de rayon [radius], pointe en haut. */
internal fun starPath(
    center: Offset,
    radius: Float,
): Path =
    Path().apply {
        for (i in 0 until STAR_POINTS * 2) {
            val r = if (i % 2 == 0) radius else radius * STAR_INNER
            val angle = (i * PI / STAR_POINTS - PI / 2).toFloat()
            val x = center.x + r * cos(angle)
            val y = center.y + r * sin(angle)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

private const val SWELL_MS = 2_600
private const val ROLL = 0.7f
private const val MASCOT_AT = 0.13f
private const val TEXT_AT = 0.1f
private const val TEXT_SPAN = 0.6f
private const val LETTER = 0.082f
private const val MAX_LETTER = 34f

/** Chasse moyenne d'une capitale Bungee, en part de la taille du corps. */
private const val LETTER_WIDTH = 0.74f
private const val ONE_LINE = 12
private const val LEADING = 1.08f
private const val STERN_LIFT = 0.06f
private const val SHEER_DIP = 0.12f
private const val STAR_AT = 0.79f
private const val STAR_DOWN = 0.44f
private const val STAR_POINTS = 5
private const val STAR_INNER = 0.42f
private const val DISC = 1.35f
private const val BEADS = 22
private const val BEAD_DOWN = 0.52f
private const val RIPPLE = 0.4f
private val MAX_WIDTH = 460.dp
private val MASCOT = 140.dp
private val RISE = 44.dp
private val BODY = 132.dp
private val WAKE = 12.dp
private val HEIGHT = 224.dp
private val MARGIN = 8.dp
private val BAND = 16.dp
private val BEAD = 3.dp
private val WATERLINE = 12.dp
private val LINE = 2.dp
private val STAR = 11.dp
private val SWELL = 3.dp
private val TEXT_GAP = 10.dp
