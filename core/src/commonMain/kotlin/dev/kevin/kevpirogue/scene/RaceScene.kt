package dev.kevin.kevpirogue.scene

import dev.kevin.kevpirogue.domain.model.RaceEvent
import dev.kevin.kevpirogue.domain.rules.Track

/** Durées des animations et des attentes, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val rollMs: Long = 520,
    val stepMs: Long = 125,
    val launchMs: Long = 340,
    val backMs: Long = 460,
    /** Un adversaire réfléchit avant de lancer, puis avant de jouer son dé. */
    val thinkMs: Long = 420,
    val choiceMs: Long = 360,
    /** Un coup sans choix part tout seul après ce délai (on a le temps de voir le dé). */
    val autoMs: Long = 280,
    /** Durée d'une bulle (« Encore ! », « Pas de coup »). */
    val flashMs: Long = 950,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0, 0, 0)
    }
}

/** Les temps forts sonores de la course. */
enum class CueKind { ROLL, STEP, LAUNCH, CAPTURE, ARRIVE, AGAIN, NO_MOVE, THIRD_SIX }

/** Un son à jouer à l'instant [at] ; [step] monte d'un cran à chaque case d'une même glissade. */
data class Cue(
    val at: Long,
    val kind: CueKind,
    val step: Int = 0,
)

/** Ce que fait une pirogue à un instant donné. */
sealed interface Pose {
    /** Au repos à la position [pos]. */
    data class At(
        val pos: Int,
    ) : Pose

    /** En route de [from] vers [to] ; [t] de 0 à 1 (une sortie du village part de [Track.HOME]). */
    data class Gliding(
        val from: Int,
        val to: Int,
        val t: Float,
    ) : Pose

    /** Prise : elle est ramenée de [from] à son village ; [t] de 0 à 1. */
    data class Sinking(
        val from: Int,
        val t: Float,
    ) : Pose
}

/** Le dé tel qu'il se montre : sa face, qui l'a lancé, et s'il roule encore. */
data class DieView(
    val face: Int,
    val seat: Int,
    val rolling: Boolean,
    /** Avancement du roulé (0..1), 1 une fois posé. */
    val t: Float,
)

/** Une bulle au-dessus du dé. */
enum class FlashKind { AGAIN, NO_MOVE, THIRD_SIX }

data class Flash(
    val kind: FlashKind,
    val seat: Int,
    val t: Float,
)

/**
 * La scène animée du plateau, en Kotlin pur : elle transforme les événements des règles en une chronologie
 * (le dé qui roule, la pirogue qui glisse case après case, la prise qui renvoie au village, l'arrivée) que
 * l'écran lit à chaque image. Les gestes s'enchaînent à la file : rien ne saute.
 */
class RaceScene(
    private val timing: Timing = Timing(),
) {
    private sealed interface Anim {
        val start: Long
        val end: Long

        data class Glide(
            val from: Int,
            val to: Int,
            override val start: Long,
            override val end: Long,
        ) : Anim

        data class Back(
            val from: Int,
            override val start: Long,
            override val end: Long,
        ) : Anim
    }

    private val anims = HashMap<Pair<Int, Int>, MutableList<Anim>>()
    private var die: Triple<Int, Int, Long>? = null
    private var flash: Triple<FlashKind, Int, Long>? = null

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Remet la scène au repos (reprise, recommencer). */
    fun reset() {
        anims.clear()
        die = null
        flash = null
        settleAt = PAST
    }

    fun animating(now: Long): Boolean = now < settleAt

    /** Programme les animations d'un geste fait à l'instant [now] ; renvoie les sons à jouer, dans l'ordre. */
    fun apply(
        events: List<RaceEvent>,
        now: Long,
    ): List<Cue> {
        val cues = ArrayList<Cue>()
        var t = maxOf(now, settleAt)
        for (e in events) {
            when (e) {
                is RaceEvent.Rolled -> {
                    die = Triple(e.face, e.seat, t)
                    cues += Cue(t, CueKind.ROLL)
                    t += timing.rollMs
                }
                is RaceEvent.Moved -> t = glide(e, t, cues)
                is RaceEvent.Captured -> {
                    add(e.seat to e.pirogue, Anim.Back(e.from, t, t + timing.backMs))
                    cues += Cue(t, CueKind.CAPTURE)
                    t += timing.backMs / 2
                }
                is RaceEvent.Arrived -> cues += Cue(t, CueKind.ARRIVE)
                is RaceEvent.Again -> t = flash(FlashKind.AGAIN, e.seat, t, CueKind.AGAIN, cues)
                is RaceEvent.NoMove -> t = flash(FlashKind.NO_MOVE, e.seat, t, CueKind.NO_MOVE, cues)
                is RaceEvent.ThirdSix -> t = flash(FlashKind.THIRD_SIX, e.seat, t, CueKind.THIRD_SIX, cues)
                is RaceEvent.Won -> Unit
            }
            settleAt = maxOf(settleAt, t)
        }
        return cues
    }

    private fun glide(
        e: RaceEvent.Moved,
        start: Long,
        cues: MutableList<Cue>,
    ): Long {
        val launch = e.from == Track.HOME
        val steps = if (launch) 1 else e.to - e.from
        val duration = if (launch) timing.launchMs else steps * timing.stepMs
        add(e.seat to e.pirogue, Anim.Glide(e.from, e.to, start, start + duration))
        if (launch) {
            cues += Cue(start, CueKind.LAUNCH)
        } else {
            repeat(steps) { k -> cues += Cue(start + k * timing.stepMs, CueKind.STEP, k) }
        }
        return start + duration
    }

    private fun flash(
        kind: FlashKind,
        seat: Int,
        at: Long,
        cue: CueKind,
        cues: MutableList<Cue>,
    ): Long {
        flash = Triple(kind, seat, at)
        cues += Cue(at, cue)
        return at + timing.flashMs / 2
    }

    private fun add(
        key: Pair<Int, Int>,
        anim: Anim,
    ) {
        anims.getOrPut(key) { ArrayList() } += anim
        settleAt = maxOf(settleAt, anim.end)
    }

    /** Ce que fait la pirogue [pirogue] de la place [seat] à l'instant [now], sachant sa position au repos [rest]. */
    fun pose(
        seat: Int,
        pirogue: Int,
        rest: Int,
        now: Long,
    ): Pose {
        val list = anims[seat to pirogue] ?: return Pose.At(rest)
        // L'animation en cours, ou à défaut la première encore à venir (la pirogue attend à son point de départ).
        val current = list.firstOrNull { now < it.end } ?: return Pose.At(rest)
        if (now < current.start) return Pose.At(startOf(current))
        val t = ratio(now, current.start, current.end - current.start)
        return when (current) {
            is Anim.Glide -> Pose.Gliding(current.from, current.to, t)
            is Anim.Back -> Pose.Sinking(current.from, t)
        }
    }

    private fun startOf(anim: Anim): Int =
        when (anim) {
            is Anim.Glide -> anim.from
            is Anim.Back -> anim.from
        }

    /** Le dé à l'instant [now], ou `null` avant le premier lancer. */
    fun die(now: Long): DieView? {
        val (face, seat, at) = die ?: return null
        if (now < at) return null
        val t = ratio(now, at, timing.rollMs)
        return DieView(if (t < 1f) tumble(at, now) else face, seat, t < 1f, t)
    }

    /** La bulle en cours à l'instant [now], s'il y en a une. */
    fun flash(now: Long): Flash? {
        val (kind, seat, at) = flash ?: return null
        if (now < at || now >= at + timing.flashMs) return null
        return Flash(kind, seat, ratio(now, at, timing.flashMs))
    }

    /** Face montrée pendant que le dé roule : elle change toutes les [TUMBLE_MS] millisecondes. */
    private fun tumble(
        at: Long,
        now: Long,
    ): Int = (((now - at) / TUMBLE_MS + at) % FACES).toInt().let { if (it < 0) it + FACES else it } + 1

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    private companion object {
        const val PAST = Long.MIN_VALUE / 4
        const val TUMBLE_MS = 70L
        const val FACES = 6
    }
}
