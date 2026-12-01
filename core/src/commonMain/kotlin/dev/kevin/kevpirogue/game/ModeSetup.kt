package dev.kevin.kevpirogue.game

import dev.kevin.kevpirogue.domain.ai.Advisor
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.campaign.Daily
import dev.kevin.kevpirogue.domain.campaign.FreeRace
import dev.kevin.kevpirogue.domain.campaign.Lesson
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.SavedRace
import dev.kevin.kevpirogue.domain.session.Match
import dev.kevin.kevpirogue.domain.session.SavedRun

/** Ce qu'il faut pour lancer une course : sa configuration, la partie gardée et la leçon éventuelle. */
data class ModeSetup(
    val config: RaceConfig,
    val saved: SavedRun?,
    val lesson: Lesson? = null,
) {
    companion object {
        fun of(
            mode: GameMode,
            progress: Progress,
        ): ModeSetup =
            when (mode) {
                is GameMode.Challenge -> {
                    val challenge = Campaign.challenge(mode.number)
                    ModeSetup(challenge.config, progress.run.takeIf { mode.number == progress.level }, challenge.lesson)
                }
                is GameMode.Daily -> ModeSetup(Daily.config(mode.day), progress.daily.run.takeIf { progress.daily.runDay == mode.day })
                is GameMode.Free -> {
                    val saved = progress.race?.takeIf { it.setup == FreeRace.normalize(mode.setup) && it.seed == mode.seed }
                    ModeSetup(FreeRace.config(mode.setup, mode.seed), saved?.run)
                }
            }

        /** Ce qu'il faut garder d'une course libre en cours. */
        fun race(
            mode: GameMode.Free,
            run: SavedRun?,
        ): SavedRace? = run?.let { SavedRace(FreeRace.normalize(mode.setup), mode.seed, it) }
    }
}

/**
 * La main fantôme des tutoriels : pendant les premiers gestes arrangés, elle montre le dé à lancer, puis la
 * pirogue que le conseiller jouerait. Ensuite, le joueur est seul (l'indice reste là s'il le veut).
 */
object Tutor {
    fun pointer(
        lesson: Lesson?,
        match: Match,
    ): Pointer? {
        if (lesson == null || !match.isHumanTurn) return null
        if (match.snapshot().actions.size >= lesson.firstRolls.size * 2) return null
        val state = match.state
        val advice = Advisor.advise(state) ?: return null
        val pirogue = advice.pirogue ?: return Pointer.AtDie
        return Pointer.AtPirogue(state.turn, pirogue)
    }
}
