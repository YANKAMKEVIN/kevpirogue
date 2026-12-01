package dev.kevin.kevpirogue.presentation.feedback

import dev.kevin.kevpirogue.domain.model.GameSettings
import dev.kevin.kevpirogue.game.RaceFeedback
import dev.kevin.kevpirogue.scene.CueKind
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    /** Coups de pagaie d'une même glissade : chacun une note plus haute que le précédent. */
    const val PADDLE_STEPS = 6
    const val MUSIC = "musique"
    const val ROLL = "de"
    const val LAUNCH = "sortie"
    const val CAPTURE = "prise"
    const val ARRIVE = "arrivee"
    const val AGAIN = "relance"
    const val NO_MOVE = "rate"
    const val THIRD_SIX = "troisieme_six"
    const val REFUSED = "refus"
    const val TURN = "tour"
    const val HINT = "indice"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val DEFEAT = "echec"
    const val CHEST = "coffre"

    fun paddle(step: Int) = "pagaie_$step"

    fun star(i: Int) = "etoile_$i"

    /** Le son de chaque temps fort de la course. */
    fun of(
        kind: CueKind,
        step: Int = 0,
    ): String =
        when (kind) {
            CueKind.ROLL -> ROLL
            CueKind.STEP -> paddle(step.coerceIn(0, PADDLE_STEPS - 1))
            CueKind.LAUNCH -> LAUNCH
            CueKind.CAPTURE -> CAPTURE
            CueKind.ARRIVE -> ARRIVE
            CueKind.AGAIN -> AGAIN
            CueKind.NO_MOVE -> NO_MOVE
            CueKind.THIRD_SIX -> THIRD_SIX
        }

    val ALL: List<String> =
        (0 until PADDLE_STEPS).map(::paddle) +
            listOf(MUSIC, ROLL, LAUNCH, CAPTURE, ARRIVE, AGAIN, NO_MOVE, THIRD_SIX, REFUSED, TURN, HINT, UI, VICTORY, DEFEAT, CHEST) +
            (0..2).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) : RaceFeedback {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    override fun cue(
        kind: CueKind,
        step: Int,
    ) {
        val volume = if (kind == CueKind.STEP) sfx * PADDLE_VOLUME else sfx
        sounds.play(Sounds.of(kind, step), volume)
        if (!hapticsOn) return
        when (kind) {
            CueKind.ROLL, CueKind.STEP -> haptics.tick()
            CueKind.CAPTURE -> haptics.thud(CAPTURE_THUD)
            CueKind.NO_MOVE, CueKind.THIRD_SIX -> haptics.thud(MISS_THUD)
            else -> haptics.click()
        }
    }

    override fun refused() {
        sounds.play(Sounds.REFUSED, sfx)
        if (hapticsOn) haptics.thud(REFUSED_THUD)
    }

    override fun hint() {
        sounds.play(Sounds.HINT, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun turn() {
        sounds.play(Sounds.TURN, sfx * TURN_VOLUME)
    }

    override fun win() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    override fun lose() {
        sounds.play(Sounds.DEFEAT, sfx)
        if (hapticsOn) haptics.failure()
    }

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    fun chest() {
        sounds.play(Sounds.CHEST, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val CAPTURE_THUD = 0.7f
        const val MISS_THUD = 0.4f
        const val REFUSED_THUD = 0.8f
        const val TURN_VOLUME = 0.6f
        const val PADDLE_VOLUME = 0.7f
    }
}
