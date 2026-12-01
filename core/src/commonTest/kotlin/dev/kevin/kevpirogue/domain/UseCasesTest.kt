package dev.kevin.kevpirogue.domain

import dev.kevin.kevpirogue.FakeProgressRepository
import dev.kevin.kevpirogue.domain.model.DailyProgress
import dev.kevin.kevpirogue.domain.model.GameSettings
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.model.SavedRace
import dev.kevin.kevpirogue.domain.session.SavedRun
import dev.kevin.kevpirogue.domain.usecase.ChooseHullUseCase
import dev.kevin.kevpirogue.domain.usecase.NewSeedUseCase
import dev.kevin.kevpirogue.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordDiceUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordRaceUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordWinUseCase
import dev.kevin.kevpirogue.domain.usecase.ResetProgressUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveRaceUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveRunUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveSetupUseCase
import dev.kevin.kevpirogue.domain.usecase.TodayUseCase
import dev.kevin.kevpirogue.domain.usecase.UpdateSettingsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseCasesTest {
    private val repo = FakeProgressRepository()
    private val progress get() = ObserveProgressUseCase(repo)().value

    @Test
    fun `une partie gardee doit contenir au moins un geste ou un indice`() {
        SaveRunUseCase(repo)(SavedRun(listOf(0)))
        assertEquals(SavedRun(listOf(0)), progress.run)
        SaveRunUseCase(repo)(SavedRun())
        assertNull(progress.run)
        SaveDailyRunUseCase(repo)(12, SavedRun(hints = 1))
        assertEquals(DailyProgress(runDay = 12, run = SavedRun(hints = 1)), progress.daily)
        val race = SavedRace(RaceSetup(), 4, SavedRun(listOf(0)))
        SaveRaceUseCase(repo)(race)
        assertEquals(race, progress.race)
        SaveRaceUseCase(repo)(race.copy(run = SavedRun()))
        assertNull(progress.race)
    }

    @Test
    fun `une victoire ouvre le defi suivant une seule fois`() {
        SaveRunUseCase(repo)(SavedRun(listOf(0)))
        RecordWinUseCase(repo)(1, 9)
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        assertNull(progress.run)
        RecordWinUseCase(repo)(1, 2)
        assertEquals(2, progress.level)
        RecordWinUseCase(repo)(2, 0)
        assertEquals(listOf(3, 1), progress.stars)
    }

    @Test
    fun `la serie du jour avance une fois par jour et garde son record`() {
        val win = RecordDailyWinUseCase(repo)
        win(100)
        win(100)
        win(101)
        assertEquals(2, progress.daily.streak)
        win(105)
        assertEquals(1, progress.daily.streak)
        assertEquals(2, progress.daily.bestStreak)
        assertEquals(105L, progress.daily.lastWin)
    }

    @Test
    fun `les courses libres et les des s'additionnent`() {
        SaveRaceUseCase(repo)(SavedRace(RaceSetup(), 4, SavedRun(listOf(0))))
        RecordRaceUseCase(repo)(true)
        RecordRaceUseCase(repo)(false)
        assertEquals(2, progress.racePlayed)
        assertEquals(1, progress.raceWins)
        assertNull(progress.race)
        RecordDiceUseCase(repo)(listOf(1, 6, 6, 3))
        RecordDiceUseCase(repo)(listOf(6))
        assertEquals(listOf(1L, 0L, 1L, 0L, 0L, 3L), progress.faces)
    }

    @Test
    fun `reglages de course - motifs et options`() {
        SaveSetupUseCase(repo)(RaceSetup(listOf(Opponent.ADJOA, Opponent.ADJOA), pirogues = 4))
        assertEquals(RaceSetup(listOf(Opponent.ADJOA), pirogues = 4), progress.solo)
        SaveSetupUseCase(repo)(RaceSetup(listOf(Opponent.FATOU), duo = true))
        assertEquals(listOf(Opponent.FATOU), progress.duo.opponents)
        ChooseHullUseCase(repo)(1)
        assertEquals(0, progress.hull)
        repo.update { it.copy(level = 11) }
        ChooseHullUseCase(repo)(1)
        assertEquals(1, progress.hull)
        UpdateSettingsUseCase(repo).invoke { it.copy(haptics = false) }
        assertFalse(progress.settings.haptics)
    }

    @Test
    fun `tout effacer garde les reglages`() {
        repo.update { it.copy(level = 9, settings = GameSettings(music = 0.1)) }
        ResetProgressUseCase(repo)()
        assertEquals(1, progress.level)
        assertEquals(0.1, progress.settings.music)
    }

    @Test
    fun `une ecriture refusee est signalee`() {
        val full = FakeProgressRepository(Progress(), fail = true)
        assertFalse(SaveRunUseCase(full)(SavedRun(listOf(0))))
        assertTrue(SaveRunUseCase(repo)(SavedRun(listOf(0))))
    }

    @Test
    fun `le jour et la graine viennent des horloges`() {
        assertEquals(42L, TodayUseCase { 42 }())
        assertEquals(1_234L, NewSeedUseCase { 5_000_001_234L }())
    }
}
