package dev.kevin.kevpirogue.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.ui.theme.FleuveColors

/** Portrait d'un adversaire (ou de Bouba pour le second joueur à deux, si [opponent] est nul). */
@Composable
fun Portrait(
    opponent: Opponent?,
    modifier: Modifier = Modifier,
    mood: Mood = Mood.HAPPY,
) {
    Canvas(modifier.clearAndSetSemantics {}) {
        drawPortrait(opponent, Offset(size.width / 2, size.height / 2), size.minDimension / 2, mood)
    }
}

/** Couleur de fond du médaillon de chaque adversaire (jamais seule : le visage et le nom suivent). */
val Opponent.tone: Color
    get() =
        when (this) {
            Opponent.YAYA -> Color(0xFFFFD873)
            Opponent.FATOU -> Color(0xFFF7B7A3)
            Opponent.SEKOU -> Color(0xFF9FD9B4)
            Opponent.ADJOA -> Color(0xFFD1B3E6)
        }

/**
 * Médaillon rond de rayon [r] centré en [c] : le petit Yaya et sa casquette à l'envers, Fatou la pressée
 * et ses deux macarons, Tonton Sékou, son bonnet brodé et sa moustache, Mami Adjoa, son grand foulard
 * noué et ses lunettes rondes.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
fun DrawScope.drawPortrait(
    opponent: Opponent?,
    c: Offset,
    r: Float,
    mood: Mood = Mood.HAPPY,
) {
    drawCircle(FleuveColors.Paper, r, c)
    if (opponent == null) {
        drawCircle(Color(0xFFCDE9EC), r * INNER, c)
        drawMascot(mood, c, 2 * r * INNER * MASCOT_FIT)
        drawCircle(FleuveColors.SandLine, r, c, style = Stroke(r * RING))
        return
    }
    drawCircle(opponent.tone, r * INNER, c)
    val u = r / UNITS

    fun at(
        x: Float,
        y: Float,
    ) = Offset(c.x + x * u, c.y + y * u)
    val skin =
        when (opponent) {
            Opponent.YAYA -> Color(0xFF8A5A3B)
            Opponent.FATOU -> Color(0xFF7A4A2C)
            Opponent.SEKOU -> Color(0xFF6B4026)
            Opponent.ADJOA -> Color(0xFF5A3420)
        }
    // Épaules et habit.
    val cloth =
        when (opponent) {
            Opponent.YAYA -> Color(0xFF2F5BC4)
            Opponent.FATOU -> Color(0xFFE0482B)
            Opponent.SEKOU -> Color(0xFFFFFBF3)
            Opponent.ADJOA -> Color(0xFFF2A81D)
        }
    drawOval(cloth, at(-56f, 48f), Size(112 * u, 70 * u))
    // Coiffures derrière la tête.
    when (opponent) {
        Opponent.FATOU -> {
            drawCircle(Color(0xFF2B1C12), 17 * u, at(-34f, -40f))
            drawCircle(Color(0xFF2B1C12), 17 * u, at(34f, -40f))
        }
        Opponent.ADJOA -> drawOval(Color(0xFF1E8050), at(-48f, -78f), Size(96 * u, 62 * u))
        else -> Unit
    }
    // Visage.
    drawOval(skin, at(-32f, -42f), Size(64 * u, 80 * u))
    drawCircle(skin, 8 * u, at(-32f, 0f))
    drawCircle(skin, 8 * u, at(32f, 0f))
    when (opponent) {
        Opponent.YAYA -> {
            drawRoundRect(Color(0xFFE8A317), at(-33f, -52f), Size(66 * u, 26 * u), CornerRadius(12 * u))
            drawRoundRect(Color(0xFF8A5A00), at(-40f, -36f), Size(30 * u, 8 * u), CornerRadius(4 * u))
        }
        Opponent.FATOU -> drawOval(Color(0xFF2B1C12), at(-31f, -46f), Size(62 * u, 26 * u))
        Opponent.SEKOU -> {
            drawRoundRect(Color(0xFF1D3B85), at(-28f, -58f), Size(56 * u, 24 * u), CornerRadius(6 * u))
            drawLine(Color(0xFFFFC53D), at(-24f, -47f), at(24f, -47f), 3 * u, StrokeCap.Round)
            drawLine(Color(0xFF2B1C12), at(-12f, 11f), at(-2f, 9f), 4.5f * u, StrokeCap.Round)
            drawLine(Color(0xFF2B1C12), at(12f, 11f), at(2f, 9f), 4.5f * u, StrokeCap.Round)
        }
        Opponent.ADJOA -> {
            drawOval(Color(0xFF1E8050), at(-38f, -60f), Size(76 * u, 34 * u))
            drawCircle(Color(0xFFFFC53D), 5 * u, at(-16f, -46f))
            drawCircle(Color(0xFFFFC53D), 5 * u, at(8f, -50f))
            drawCircle(Color(0xFFFFC53D), 4 * u, at(26f, -40f))
        }
    }
    // Yeux, sourire.
    val eyeY = -6f
    val sad = mood == Mood.SAD
    for (x in listOf(-12f, 12f)) {
        drawCircle(FleuveColors.Ink, 4.2f * u, at(x, eyeY))
        drawCircle(FleuveColors.White, 1.3f * u, at(x - 1.2f, eyeY - 1.4f))
    }
    if (opponent == Opponent.ADJOA) {
        for (x in listOf(-12f, 12f)) drawCircle(FleuveColors.Ink, 9 * u, at(x, eyeY), style = Stroke(2.2f * u))
        drawLine(FleuveColors.Ink, at(-3f, eyeY), at(3f, eyeY), 2.2f * u)
    }
    if (opponent == Opponent.FATOU) {
        // Pressée : les sourcils déjà partis devant.
        drawLine(FleuveColors.Ink, at(-18f, -16f), at(-6f, -19f), 2.4f * u, StrokeCap.Round)
        drawLine(FleuveColors.Ink, at(18f, -16f), at(6f, -19f), 2.4f * u, StrokeCap.Round)
    }
    val mouth = Path()
    val mouthY = if (opponent == Opponent.SEKOU) 20f else 18f
    mouth.moveTo(c.x - 10 * u, c.y + mouthY * u)
    mouth.quadraticTo(c.x, c.y + (mouthY + if (sad) -6f else 9f) * u, c.x + 10 * u, c.y + mouthY * u)
    drawPath(mouth, FleuveColors.Ink, style = Stroke(3f * u, cap = StrokeCap.Round))
    drawCircle(FleuveColors.SandLine, r, c, style = Stroke(r * RING))
}

private const val UNITS = 70f
private const val INNER = 0.9f
private const val RING = 0.08f
private const val MASCOT_FIT = 0.9f
