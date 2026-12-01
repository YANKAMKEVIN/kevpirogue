package dev.kevin.kevpirogue.scene

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Pt(
    val x: Float,
    val y: Float,
) {
    operator fun plus(o: Pt) = Pt(x + o.x, y + o.y)

    operator fun minus(o: Pt) = Pt(x - o.x, y - o.y)

    operator fun times(k: Float) = Pt(x * k, y * k)

    val length: Float get() = sqrt(x * x + y * y)

    /** Le même vecteur, de longueur 1 (ou nul). */
    fun unit(): Pt = if (length == 0f) this else this * (1f / length)

    /** Le vecteur tourné d'un quart de tour (vers la droite de la marche, l'axe y allant vers le bas). */
    fun normal(): Pt = Pt(-y, x)

    companion object {
        fun lerp(
            a: Pt,
            b: Pt,
            t: Float,
        ): Pt = Pt(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

        /** Cap en degrés d'un déplacement (0 = vers la droite, 90 = vers le bas : sens de rotation de l'écran). */
        fun heading(d: Pt): Float = (atan2(d.y, d.x) * DEGREES).toFloat()
    }
}

/** Un point d'un tracé et le cap de la marche à cet endroit. */
data class Bearing(
    val at: Pt,
    val heading: Float,
)

/** Un morceau du tracé du fleuve : un arc de virage ou une ligne droite. */
sealed interface Segment {
    val length: Float

    fun at(distance: Float): Bearing

    /** Arc de centre [center] et de rayon [radius], parcouru de l'angle [from] à l'angle [to] (radians, y vers le bas). */
    data class Arc(
        val center: Pt,
        val radius: Float,
        val from: Double,
        val to: Double,
    ) : Segment {
        override val length: Float get() = (abs(to - from) * radius).toFloat()

        override fun at(distance: Float): Bearing {
            val t = if (length == 0f) 0.0 else (distance / length).toDouble().coerceIn(0.0, 1.0)
            val theta = from + (to - from) * t
            val p = Pt(center.x + radius * cos(theta).toFloat(), center.y + radius * sin(theta).toFloat())
            // Vitesse sur l'arc : dérivée de la position quand l'angle varie de from vers to.
            val sign = if (to < from) -1f else 1f
            val v = Pt(-sin(theta).toFloat() * sign, cos(theta).toFloat() * sign)
            return Bearing(p, Pt.heading(v))
        }
    }

    data class Line(
        val from: Pt,
        val to: Pt,
    ) : Segment {
        override val length: Float get() = (to - from).length

        override fun at(distance: Float): Bearing {
            val t = if (length == 0f) 0f else (distance / length).coerceIn(0f, 1f)
            return Bearing(Pt.lerp(from, to, t), Pt.heading(to - from))
        }
    }
}

/** Un tracé fait de morceaux bout à bout, parcouru à la distance voulue. */
class Polyline(
    private val segments: List<Segment>,
) {
    val length: Float = segments.sumOf { it.length.toDouble() }.toFloat()

    fun at(distance: Float): Bearing {
        var left = distance.coerceIn(0f, length)
        for (s in segments) {
            if (left <= s.length) return s.at(left)
            left -= s.length
        }
        return segments.last().at(segments.last().length)
    }
}

private const val DEGREES = 180.0 / PI
