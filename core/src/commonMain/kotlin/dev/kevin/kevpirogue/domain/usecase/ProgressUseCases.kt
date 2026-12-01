package dev.kevin.kevpirogue.domain.usecase

import dev.kevin.kevpirogue.domain.campaign.Daily
import dev.kevin.kevpirogue.domain.campaign.FreeRace
import dev.kevin.kevpirogue.domain.model.GameSettings
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.model.SavedRace
import dev.kevin.kevpirogue.domain.repository.Calendar
import dev.kevin.kevpirogue.domain.repository.ProgressRepository
import dev.kevin.kevpirogue.domain.repository.WallClock
import dev.kevin.kevpirogue.domain.rules.Dice
import dev.kevin.kevpirogue.domain.session.SavedRun
import kotlinx.coroutines.flow.StateFlow

class ObserveProgressUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(): StateFlow<Progress> = repository.progress
}

/** Une partie qui mérite d'être gardée : au moins un geste ou un indice. */
private fun SavedRun.worthKeeping(): Boolean = actions.isNotEmpty() || hints > 0

/** Garde la partie en cours du défi de la campagne (`null` pour l'effacer). */
class SaveRunUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(run: SavedRun?): Boolean = repository.update { it.copy(run = run?.takeIf { r -> r.worthKeeping() }) }
}

/** Garde la partie en cours de la course du jour. */
class SaveDailyRunUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(
        day: Long,
        run: SavedRun?,
    ): Boolean = repository.update { it.copy(daily = it.daily.copy(runDay = day, run = run?.takeIf { r -> r.worthKeeping() })) }
}

/** Garde la course libre en cours (`null` ou sans geste : effacée). */
class SaveRaceUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(race: SavedRace?): Boolean = repository.update { it.copy(race = race?.takeIf { r -> r.run.worthKeeping() }) }
}

/** Victoire sur le défi [level] de la campagne : étoiles enregistrées, défi suivant ouvert. */
class RecordWinUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(
        level: Int,
        stars: Int,
    ): Boolean =
        repository.update { p ->
            if (level != p.level) p else p.copy(level = p.level + 1, stars = p.stars + stars.coerceIn(1, MAX_STARS), run = null)
        }

    private companion object {
        const val MAX_STARS = 3
    }
}

/** Victoire sur la course du jour : la série avance (une fois par jour). */
class RecordDailyWinUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(day: Long): Boolean =
        repository.update { p ->
            val d = p.daily
            val streak = Daily.nextStreak(day, d.lastWin, d.streak)
            p.copy(daily = d.copy(run = null, runDay = day, lastWin = day, streak = streak, bestStreak = maxOf(d.bestStreak, streak)))
        }
}

/** Fin d'une course libre contre des adversaires : comptée, gagnée ou non ; la course en cours s'efface. */
class RecordRaceUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(won: Boolean): Boolean =
        repository.update {
            it.copy(race = null, racePlayed = it.racePlayed + 1, raceWins = it.raceWins + if (won) 1 else 0)
        }
}

/** Ajoute les dés d'une course terminée aux statistiques du dé (combien de 1, de 2… depuis toujours). */
class RecordDiceUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(faces: List<Int>): Boolean {
        val counts = Dice.counts(faces)
        return repository.update { p -> p.copy(faces = p.faces.mapIndexed { i, n -> n + counts.getOrElse(i) { 0 } }) }
    }
}

/** Retient le réglage de la course libre (seul ou à deux). */
class SaveSetupUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(setup: RaceSetup): Boolean {
        val clean = FreeRace.normalize(setup)
        return repository.update { if (clean.duo) it.copy(duo = clean) else it.copy(solo = clean) }
    }
}

/** Choisit le motif de coque, parmi ceux ouverts par les coffres. */
class ChooseHullUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(hull: Int): Boolean =
        repository.update { p ->
            if (hull in
                0 until FreeRace.hullsOpen(p.won)
            ) {
                p.copy(hull = hull)
            } else {
                p
            }
        }
}

class UpdateSettingsUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(transform: (GameSettings) -> GameSettings): Boolean =
        repository.update { it.copy(settings = transform(it.settings)) }
}

class ResetProgressUseCase(
    private val repository: ProgressRepository,
) {
    /** Efface la progression mais garde les réglages. */
    operator fun invoke() {
        val settings = repository.progress.value.settings
        repository.reset()
        repository.update { it.copy(settings = settings) }
    }
}

class TodayUseCase(
    private val calendar: Calendar,
) {
    operator fun invoke(): Long = calendar.today()
}

/** Graine d'une nouvelle course libre (affichée en fin de partie, elle permet de la rejouer). */
class NewSeedUseCase(
    private val clock: WallClock,
) {
    operator fun invoke(): Long = FreeRace.freshSeed(clock.millis())
}
