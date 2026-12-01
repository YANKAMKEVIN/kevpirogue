package dev.kevin.kevpirogue.scene

import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.domain.rules.Track
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.min

/** Où et comment dessiner une pirogue : centre, cap (degrés, 0 = proue vers la droite), échelle et opacité. */
data class Placement(
    val at: Pt,
    val heading: Float,
    val scale: Float = 1f,
    val alpha: Float = 1f,
)

/** Une zone rectangulaire de l'écran (cibles tactiles). */
data class Area(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    val center: Pt get() = Pt(x + w / 2, y + h / 2)

    fun contains(p: Pt): Boolean = p.x in x..(x + w) && p.y in y..(y + h)

    companion object {
        /**
         * La cible que vise un toucher en [p] quand des cibles se chevauchent (deux pirogues sur des cases
         * voisines ont des cibles plus larges que l'écart entre elles) : parmi celles qui contiennent le
         * point, celle dont le centre est le plus proche. `null` si aucune ne le contient.
         */
        fun <K> nearest(
            p: Pt,
            targets: List<Pair<K, Area>>,
        ): K? =
            targets
                .filter { it.second.contains(p) }
                .minByOrNull { (it.second.center - p).length }
                ?.first

        fun around(
            c: Pt,
            side: Float,
        ) = Area(c.x - side / 2, c.y - side / 2, side, side)
    }
}

/**
 * Géométrie du plateau pour une surface de [width] x [height] pixels, toujours la même disposition : le
 * fleuve fait une boucle aux coins arrondis le long des bords ; chaque camp entre à l'eau à un coin (le
 * joueur en bas à gauche), et remonte son bras de rivière en diagonale jusqu'à l'île du débarcadère, au
 * centre, où l'on lance le dé. Les villages sont au milieu des bords, côté terre.
 */
class BoardGeometry(
    val width: Float,
    val height: Float,
    /** Cible tactile minimale, en pixels. */
    private val minTarget: Float = 0f,
) {
    private val short = min(width, height)
    private val margin = short * MARGIN

    /** Largeur du fleuve. */
    val river: Float = short * RIVER
    private val radius = river * CORNER

    val left: Float = margin + river / 2
    val right: Float = width - margin - river / 2
    val top: Float = margin + river / 2
    val bottom: Float = height - margin - river / 2
    val center: Pt = Pt(width / 2, height / 2)

    /** Rayon de l'île du débarcadère. */
    val island: Float = min(right - left, bottom - top) * ISLAND

    private val corners =
        listOf(
            Pt(left + radius, bottom - radius),
            Pt(right - radius, bottom - radius),
            Pt(right - radius, top + radius),
            Pt(left + radius, top + radius),
        )

    /** Les quatre quarts de la boucle, de coin de départ en coin de départ (dans le sens de la course). */
    private val quarters: List<Polyline> =
        listOf(
            Polyline(
                listOf(
                    Segment.Arc(corners[0], radius, APEX_BL, DOWN),
                    Segment.Line(Pt(left + radius, bottom), Pt(right - radius, bottom)),
                    Segment.Arc(corners[1], radius, DOWN, APEX_BR),
                ),
            ),
            Polyline(
                listOf(
                    Segment.Arc(corners[1], radius, APEX_BR, 0.0),
                    Segment.Line(Pt(right, bottom - radius), Pt(right, top + radius)),
                    Segment.Arc(corners[2], radius, 0.0, APEX_TR),
                ),
            ),
            Polyline(
                listOf(
                    Segment.Arc(corners[2], radius, APEX_TR, UP),
                    Segment.Line(Pt(right - radius, top), Pt(left + radius, top)),
                    Segment.Arc(corners[3], radius, UP, APEX_TL),
                ),
            ),
            Polyline(
                listOf(
                    Segment.Arc(corners[3], radius, APEX_TL, -PI),
                    Segment.Line(Pt(left, top + radius), Pt(left, bottom - radius)),
                    Segment.Arc(corners[0], radius, PI, APEX_BL),
                ),
            ),
        )

    /** Écart le plus court entre deux cases de la boucle (sur les bords courts). */
    val step: Float = quarters.minOf { it.length } / Track.CAMP_SPACING

    /** Longueur d'une pirogue dessinée. */
    val pirogue: Float = min(step * PIROGUE_FILL, river * PIROGUE_MAX)

    /** Taille du dé, au centre de l'île. */
    val die: Float = island * DIE

    /** Point (fractionnaire) de la boucle : la case [square] de 0 à 40, interpolée entre deux cases. */
    fun loop(square: Float): Bearing {
        val s = ((square % Track.LOOP) + Track.LOOP) % Track.LOOP
        val q = floor(s / Track.CAMP_SPACING).toInt().coerceIn(0, 3)
        val f = (s - q * Track.CAMP_SPACING) / Track.CAMP_SPACING
        return quarters[q].at(f * quarters[q].length)
    }

    /** Le coin où le camp [camp] entre à l'eau (sa case de départ). */
    fun startCorner(camp: Camp): Pt = loop(Track.startSquare(camp).toFloat()).at

    /** Case [k] (1 à 5) du bras de rivière du camp [camp], du coin vers l'île. */
    fun channel(
        camp: Camp,
        k: Int,
    ): Bearing {
        val from = startCorner(camp)
        val way = center - from
        val inset = river * CHANNEL_INSET / way.length
        val end = 1f - (island + pirogue * CHANNEL_END) / way.length
        val t = inset + (end - inset) * (k - 1) / (Track.CHANNEL - 1).toFloat()
        return Bearing(Pt.lerp(from, center, t), Pt.heading(way))
    }

    /** Milieu du bord de la terre d'un camp (son village est entre ce bord et l'île). */
    private fun edgeMiddle(camp: Camp): Pt =
        when (camp) {
            Camp.ETOILE -> Pt(center.x, bottom)
            Camp.LUNE -> Pt(right, center.y)
            Camp.POISSON -> Pt(center.x, top)
            Camp.LOSANGE -> Pt(left, center.y)
        }

    /** Cap des pirogues au village : dans le sens de la course sur le bord du camp. */
    private fun villageHeading(camp: Camp): Float = HEADINGS[camp.ordinal]

    /** Centre du village du camp [camp]. */
    fun village(camp: Camp): Pt = Pt.lerp(edgeMiddle(camp), center, VILLAGE_AT)

    /** Place [slot] (0 à 3) au village du camp [camp]. */
    fun villageSlot(
        camp: Camp,
        slot: Int,
        count: Int,
    ): Bearing {
        val heading = villageHeading(camp)
        val along = headingVector(heading)
        val spacing = pirogue * VILLAGE_SPACING
        val offset = along.normal() * ((slot - (count - 1) / 2f) * spacing)
        return Bearing(village(camp) + offset, heading)
    }

    /** Place [slot] des pirogues arrivées du camp [camp], au bord de l'île, du côté de son bras. */
    fun finishSlot(
        camp: Camp,
        slot: Int,
        count: Int,
    ): Bearing {
        val toCorner = (startCorner(camp) - center).unit()
        val base = center + toCorner * (island * FINISH_RING)
        val side = toCorner.normal() * ((slot - (count - 1) / 2f) * pirogue * FINISH_SPACING)
        return Bearing(base + side, Pt.heading(toCorner * -1f))
    }

    /**
     * Où se trouve, au repos ou en route, une pirogue du camp [camp] à la position fractionnaire [pos] de son
     * parcours (de 0, sa case de départ, au débarcadère). [slot] et [count] placent les pirogues arrivées.
     */
    fun path(
        camp: Camp,
        pos: Float,
        slot: Int = 0,
        count: Int = 1,
    ): Bearing {
        val start = Track.startSquare(camp).toFloat()
        val lastLoop = Track.LAST_LOOP.toFloat()
        return when {
            pos <= lastLoop -> loop(start + pos.coerceAtLeast(0f))
            pos >= Track.FINISH -> finishSlot(camp, slot, count)
            else -> {
                val i = floor(pos).toInt()
                val a = fixed(camp, i, slot, count)
                val b = fixed(camp, i + 1, slot, count)
                val t = pos - i
                Bearing(Pt.lerp(a.at, b.at, t), if (t < HALF) a.heading else b.heading)
            }
        }
    }

    /** Une position entière du parcours (hors village). */
    private fun fixed(
        camp: Camp,
        pos: Int,
        slot: Int,
        count: Int,
    ): Bearing =
        when {
            pos <= Track.LAST_LOOP -> loop((Track.startSquare(camp) + pos).toFloat())
            pos >= Track.FINISH -> finishSlot(camp, slot, count)
            else -> channel(camp, pos - Track.LAST_LOOP)
        }

    /** Décale la [index]-ième de [count] pirogues posées au même endroit, en travers du courant. */
    fun spread(
        b: Bearing,
        index: Int,
        count: Int,
    ): Bearing {
        if (count <= 1) return b
        val across = headingVector(b.heading).normal() * ((index - (count - 1) / 2f) * pirogue * SPREAD)
        return b.copy(at = b.at + across)
    }

    /** Cible tactile d'une pirogue posée en [at] : jamais moins que la cible minimale. */
    fun target(at: Pt): Area = Area.around(at, maxOf(minTarget, pirogue * TARGET))

    /** Cible tactile du dé. */
    val dieArea: Area get() = Area.around(center, maxOf(minTarget, die * DIE_TARGET))

    companion object {
        private const val MARGIN = 0.035f
        private const val RIVER = 0.1f
        private const val CORNER = 1.7f
        private const val ISLAND = 0.2f
        private const val DIE = 0.8f
        private const val DIE_TARGET = 1.15f
        private const val PIROGUE_FILL = 0.92f
        private const val PIROGUE_MAX = 0.95f
        private const val CHANNEL_INSET = 0.85f
        private const val CHANNEL_END = 0.9f
        private const val VILLAGE_AT = 0.42f
        private const val VILLAGE_SPACING = 0.55f
        private const val FINISH_RING = 0.95f
        private const val FINISH_SPACING = 0.45f
        private const val TARGET = 1.25f
        private const val SPREAD = 0.3f
        private const val HALF = 0.5f
        private const val DOWN = PI / 2
        private const val UP = -PI / 2
        private const val APEX_BL = 3 * PI / 4
        private const val APEX_BR = PI / 4
        private const val APEX_TR = -PI / 4
        private const val APEX_TL = -3 * PI / 4

        /** Caps des pirogues au village, camp par camp (vers la droite, le haut, la gauche, le bas). */
        private val HEADINGS = listOf(0f, -90f, 180f, 90f)

        fun headingVector(degrees: Float): Pt {
            val r = degrees / 180.0 * PI
            return Pt(kotlin.math.cos(r).toFloat(), kotlin.math.sin(r).toFloat())
        }

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)

        fun easeInOut(t: Float): Float = if (t < HALF) 2 * t * t else 1 - (-2 * t + 2) * (-2 * t + 2) / 2
    }
}
