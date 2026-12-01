package dev.kevin.kevpirogue.style

import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Mesures de couleur pour vérifier la palette au lieu de la supposer : contraste des textes (WCAG 2),
 * simulation des trois daltonismes (Machado, 2009) et écart perçu entre deux teintes (ΔE 1976).
 */
object ColorScience {
    enum class Vision(
        val matrix: List<List<Double>>,
    ) {
        NORMAL(listOf(listOf(1.0, 0.0, 0.0), listOf(0.0, 1.0, 0.0), listOf(0.0, 0.0, 1.0))),
        PROTAN(
            listOf(
                listOf(0.152286, 1.052583, -0.204868),
                listOf(0.114503, 0.786281, 0.099216),
                listOf(-0.003882, -0.048116, 1.051998),
            ),
        ),
        DEUTAN(
            listOf(
                listOf(0.367322, 0.860646, -0.227968),
                listOf(0.280085, 0.672501, 0.047413),
                listOf(-0.011820, 0.042940, 0.968881),
            ),
        ),
        TRITAN(
            listOf(
                listOf(1.255528, -0.076749, -0.178779),
                listOf(-0.078411, 0.930809, 0.147602),
                listOf(0.004733, 0.691367, 0.303900),
            ),
        ),
    }

    private fun channel(
        argb: Long,
        shift: Int,
    ): Double {
        val c = ((argb shr shift) and BYTE).toDouble() / BYTE
        return if (c <= SRGB_KNEE) c / SRGB_SLOPE else ((c + SRGB_OFFSET) / (1 + SRGB_OFFSET)).pow(SRGB_GAMMA)
    }

    /** Composantes linéaires (rouge, vert, bleu) d'une couleur ARGB. */
    fun linear(argb: Long): List<Double> = listOf(channel(argb, RED), channel(argb, GREEN), channel(argb, 0))

    fun luminance(argb: Long): Double = linear(argb).let { LUM_R * it[0] + LUM_G * it[1] + LUM_B * it[2] }

    /** Rapport de contraste WCAG entre deux couleurs (1 à 21). */
    fun contrast(
        a: Long,
        b: Long,
    ): Double {
        val hi = maxOf(luminance(a), luminance(b))
        val lo = minOf(luminance(a), luminance(b))
        return (hi + FLARE) / (lo + FLARE)
    }

    /** La couleur telle que la voit une personne de vision [vision], en Lab. */
    fun seen(
        argb: Long,
        vision: Vision,
    ): List<Double> {
        val v = linear(argb)
        val m = vision.matrix
        return lab(List(3) { r -> (m[r][0] * v[0] + m[r][1] * v[1] + m[r][2] * v[2]).coerceIn(0.0, 1.0) })
    }

    /** Écart perçu (ΔE 1976) entre deux couleurs vues par [vision]. */
    fun distance(
        a: Long,
        b: Long,
        vision: Vision = Vision.NORMAL,
    ): Double {
        val x = seen(a, vision)
        val y = seen(b, vision)
        return sqrt((0..2).sumOf { (x[it] - y[it]).pow(2) })
    }

    private fun lab(v: List<Double>): List<Double> {
        fun f(t: Double) = if (t > LAB_KNEE) cbrt(t) else LAB_SLOPE * t + LAB_OFFSET
        val fx = f((0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / WHITE_X)
        val fy = f(LUM_R * v[0] + LUM_G * v[1] + LUM_B * v[2])
        val fz = f((0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / WHITE_Z)
        return listOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private const val BYTE = 0xFFL
    private const val RED = 16
    private const val GREEN = 8
    private const val SRGB_KNEE = 0.04045
    private const val SRGB_SLOPE = 12.92
    private const val SRGB_OFFSET = 0.055
    private const val SRGB_GAMMA = 2.4
    private const val LUM_R = 0.2126
    private const val LUM_G = 0.7152
    private const val LUM_B = 0.0722
    private const val FLARE = 0.05
    private const val LAB_KNEE = 0.008856
    private const val LAB_SLOPE = 7.787
    private const val LAB_OFFSET = 16.0 / 116
    private const val WHITE_X = 0.95047
    private const val WHITE_Z = 1.08883
}
