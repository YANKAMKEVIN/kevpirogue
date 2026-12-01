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
import dev.kevin.kevpirogue.ui.theme.FleuveColors

/** Humeurs de Bouba, le lamantin mascotte. */
enum class Mood { HAPPY, CHEER, SAD, THINK }

/**
 * Bouba, le lamantin du fleuve : tout rond, gris-bleu, museau moustachu, bob en wax sur la tête et sifflet
 * au cou, c'est lui qui donne le départ des courses. Il suit l'humeur du moment. Dessiné en code.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawMascot(mood) }
}

/** Dessine Bouba dans tout l'espace disponible. */
fun DrawScope.drawMascot(mood: Mood) = drawMascot(mood, center, size.minDimension)

/** Dessine Bouba dans le carré de côté [side] centré en [middle] (sert aussi aux portraits). */
@Suppress("LongMethod")
fun DrawScope.drawMascot(
    mood: Mood,
    middle: Offset,
    side: Float,
) {
    val u = side / UNITS
    val left = middle.x - side / 2
    val top = middle.y - side / 2

    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun oval(
        color: Color,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
    ) = drawOval(color, at(x, y), Size(w * u, h * u))

    // Ombre et queue en pagaie, posée à droite.
    oval(FleuveColors.Shadow, 16f, 90f, 68f, 8f)
    val tail = Path()
    tail.moveTo(left + 70 * u, top + 80 * u)
    tail.quadraticTo(left + 96 * u, top + 70 * u, left + 95 * u, top + 86 * u)
    tail.quadraticTo(left + 92 * u, top + 96 * u, left + 70 * u, top + 90 * u)
    tail.close()
    drawPath(tail, MascotColors.BodyDark)
    // Corps rond, ventre clair.
    oval(MascotColors.BodyDark, 16f, 42f, 68f, 52f)
    oval(MascotColors.Body, 18f, 43.5f, 64f, 48f)
    oval(MascotColors.Belly, 32f, 58f, 36f, 32f)
    // Nageoires : levées pour la fête, l'une sous le menton pour réfléchir, tombantes quand c'est raté.
    val flipY =
        when (mood) {
            Mood.CHEER -> 42f
            Mood.SAD -> 76f
            else -> 66f
        }
    drawLine(MascotColors.BodyDark, at(24f, 62f), at(12f, flipY), 10 * u, StrokeCap.Round)
    val right = if (mood == Mood.THINK) at(58f, 52f) else at(88f, flipY)
    drawLine(MascotColors.BodyDark, at(76f, 62f), right, 10 * u, StrokeCap.Round)
    // Le sifflet du départ, au bout de son cordon.
    val cord = Path()
    cord.moveTo(left + 36 * u, top + 50 * u)
    cord.quadraticTo(left + 50 * u, top + 70 * u, left + 64 * u, top + 50 * u)
    drawPath(cord, MascotColors.Cord, style = Stroke(1.8f * u))
    drawRoundRect(MascotColors.WhistleDark, at(45f, 63f), Size(12 * u, 8 * u), CornerRadius(3 * u))
    drawRoundRect(MascotColors.Whistle, at(46f, 64f), Size(10 * u, 6 * u), CornerRadius(2.5f * u))
    drawCircle(MascotColors.WhistleDark, 1.4f * u, at(53f, 67f))
    // Tête, joues et museau moustachu.
    oval(MascotColors.BodyDark, 20f, 14f, 60f, 44f)
    oval(MascotColors.Body, 22f, 15.5f, 56f, 40f)
    oval(MascotColors.Cheek, 22f, 36f, 10f, 6f)
    oval(MascotColors.Cheek, 68f, 36f, 10f, 6f)
    oval(MascotColors.Muzzle, 33f, 33f, 34f, 20f)
    for (x in listOf(40f, 46f, 54f, 60f)) drawCircle(MascotColors.BodyDark, 0.9f * u, at(x, 43f))
    drawCircle(MascotColors.BodyDark, 1.5f * u, at(45f, 37f))
    drawCircle(MascotColors.BodyDark, 1.5f * u, at(55f, 37f))
    drawEyes(mood, left, top, u)
    drawMouth(mood, left, top, u)
    // Le bob en wax.
    oval(MascotColors.HatDark, 22f, 12f, 56f, 12f)
    val crown = Path()
    crown.moveTo(left + 30 * u, top + 18 * u)
    crown.quadraticTo(left + 50 * u, top + (if (mood == Mood.CHEER) -8f else -4f) * u, left + 70 * u, top + 18 * u)
    crown.close()
    drawPath(crown, MascotColors.Hat)
    for (i in 0 until HAT_DOTS) drawCircle(MascotColors.HatDot, 1.8f * u, at(37f + i * 8.5f, 12f + if (i % 2 == 0) 2f else 0f))
}

private fun DrawScope.drawEyes(
    mood: Mood,
    left: Float,
    top: Float,
    u: Float,
) {
    val gaze =
        when (mood) {
            Mood.HAPPY -> Offset.Zero
            Mood.CHEER -> Offset(0f, -1.2f * u)
            Mood.SAD -> Offset(0f, 1.4f * u)
            Mood.THINK -> Offset(1.6f * u, -1.6f * u)
        }
    for (x in listOf(37f, 63f)) {
        val eye = Offset(left + x * u, top + 28 * u)
        if (mood == Mood.CHEER) {
            val arc = Path()
            arc.moveTo(eye.x - 5 * u, eye.y + 1 * u)
            arc.quadraticTo(eye.x, eye.y - 6 * u, eye.x + 5 * u, eye.y + 1 * u)
            drawPath(arc, FleuveColors.Ink, style = Stroke(2.6f * u, cap = StrokeCap.Round))
        } else {
            drawCircle(FleuveColors.White, 6.5f * u, eye)
            drawCircle(FleuveColors.Ink, 4f * u, eye + gaze)
            drawCircle(FleuveColors.White, 1.3f * u, eye + gaze + Offset(-1.4f * u, -1.4f * u))
        }
    }
    if (mood == Mood.SAD) {
        drawLine(FleuveColors.Ink, Offset(left + 30 * u, top + 19 * u), Offset(left + 42 * u, top + 21.5f * u), 2.4f * u, StrokeCap.Round)
        drawLine(FleuveColors.Ink, Offset(left + 70 * u, top + 19 * u), Offset(left + 58 * u, top + 21.5f * u), 2.4f * u, StrokeCap.Round)
    }
}

private fun DrawScope.drawMouth(
    mood: Mood,
    left: Float,
    top: Float,
    u: Float,
) {
    val mouth = Path()
    when (mood) {
        Mood.HAPPY -> {
            mouth.moveTo(left + 43 * u, top + 47 * u)
            mouth.quadraticTo(left + 50 * u, top + 52 * u, left + 57 * u, top + 47 * u)
            drawPath(mouth, FleuveColors.Ink, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        }
        Mood.CHEER -> {
            mouth.moveTo(left + 42 * u, top + 46 * u)
            mouth.quadraticTo(left + 50 * u, top + 58 * u, left + 58 * u, top + 46 * u)
            mouth.close()
            drawPath(mouth, FleuveColors.Ink)
            drawOval(MascotColors.Tongue, Offset(left + 46.5f * u, top + 50 * u), Size(7 * u, 3.5f * u))
        }
        Mood.SAD -> {
            mouth.moveTo(left + 44 * u, top + 51 * u)
            mouth.quadraticTo(left + 50 * u, top + 46 * u, left + 56 * u, top + 51 * u)
            drawPath(mouth, FleuveColors.Ink, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        }
        Mood.THINK -> {
            val from = Offset(left + 44 * u, top + 49 * u)
            drawLine(FleuveColors.Ink, from, Offset(left + 55 * u, top + 47.5f * u), 2.4f * u, StrokeCap.Round)
        }
    }
}

private object MascotColors {
    val Body = Color(0xFF93A9BA)
    val BodyDark = Color(0xFF5E7487)
    val Belly = Color(0xFFD3DEE5)
    val Muzzle = Color(0xFFB9C8D3)
    val Cheek = Color(0x66E0705B)
    val Tongue = Color(0xFFFF7A6B)
    val Hat = Color(0xFFF28A2E)
    val HatDark = Color(0xFFC0611A)
    val HatDot = Color(0xFFFFF1D6)
    val Whistle = Color(0xFFFFC53D)
    val WhistleDark = Color(0xFFB57A00)
    val Cord = Color(0xFFD2452C)
}

private const val UNITS = 100f
private const val HAT_DOTS = 4
