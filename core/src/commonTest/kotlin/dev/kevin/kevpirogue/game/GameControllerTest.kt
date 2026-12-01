package dev.kevin.kevpirogue.game

import dev.kevin.kevpirogue.FakeProgressRepository
import dev.kevin.kevpirogue.domain.ai.Advisor
import dev.kevin.kevpirogue.domain.ai.Reason
import dev.kevin.kevpirogue.domain.ai.Tactics
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.campaign.FreeRace
import dev.kevin.kevpirogue.domain.campaign.Lesson
import dev.kevin.kevpirogue.domain.campaign.Verifier
import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.model.Refusal
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.rules.Rules
import dev.kevin.kevpirogue.domain.rules.Track
import dev.kevin.kevpirogue.domain.session.SavedRun
import dev.kevin.kevpirogue.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordDiceUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordRaceUseCase
import dev.kevin.kevpirogue.domain.usecase.RecordWinUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveRaceUseCase
import dev.kevin.kevpirogue.domain.usecase.SaveRunUseCase
import dev.kevin.kevpirogue.scene.CueKind
import dev.kevin.kevpirogue.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : RaceFeedback {
    val log = ArrayList<String>()

    override fun cue(
        kind: CueKind,
        step: Int,
    ) {
        log += "cue:$kind"
    }

    override fun refused() {
        log += "refused"
    }

    override fun hint() {
        log += "hint"
    }

    override fun turn() {
        log += "turn"
    }

    override fun win() {
        log += "win"
    }

    override fun lose() {
        log += "lose"
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val store =
            GameStore(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                SaveRaceUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                RecordRaceUseCase(repo),
                RecordDiceUseCase(repo),
            )
        return GameController(mode, GameDeps(store, feedback, timing, clock = { currentTime }), backgroundScope).also { settle() }
    }

    /** Laisse passer assez de temps pour toutes les animations, réflexions et coups joués tout seuls. */
    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.send(
        c: GameController,
        vararg events: GameEvent,
    ) {
        events.forEach { c.onEvent(it) }
        settle()
    }

    /** Joue jusqu'à la fin : chaque humain lance le dé et joue le coup que [pick] choisit (le conseil par défaut). */
    private fun TestScope.play(
        c: GameController,
        pick: (GameUiState) -> Int = { s -> Advisor.advise(s.race)?.pirogue ?: s.choices.first().pirogue },
    ) {
        var guard = 0
        while (c.state.value.overlay == Overlay.None && guard++ < MAX_GESTURES) {
            val s = c.state.value
            when {
                s.canRoll -> send(c, GameEvent.DieTapped)
                s.choices.isNotEmpty() -> send(c, GameEvent.PirogueTapped(s.race.turn, pick(s)))
                else -> settle()
            }
        }
    }

    @Test
    fun `le premier defi montre le de et se gagne en un seul geste`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Challenge(1), repo)
            val s = c.state.value
            assertEquals(Lesson.ROLL, s.lesson)
            assertEquals(Pointer.AtDie, s.pointer)
            assertEquals(Rule.SORTIE, s.upcoming)
            assertTrue(s.canRoll && s.myTurn)
            assertEquals(Campaign.challenge(1).config.seed, s.seed)
            send(c, GameEvent.DieTapped)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertNull(won.unlocks)
            assertEquals(1, won.rolls)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertEquals(1L, repo.progress.value.faces[2])
            assertEquals("turn", feedback.log.first())
            assertEquals("win", feedback.log.last())
            assertTrue("cue:${CueKind.ROLL}" in feedback.log && "cue:${CueKind.ARRIVE}" in feedback.log)
            assertEquals(3, feedback.log.count { it == "cue:${CueKind.STEP}" })
        }

    @Test
    fun `un geste impossible est explique et rien ne bouge`() =
        runTest {
            val c = controller(GameMode.Challenge(2))
            send(c, GameEvent.PirogueTapped(0, 0))
            assertEquals(Refused(Refusal.ROLL_FIRST, 0, 1), c.state.value.refused)
            send(c, GameEvent.DieTapped)
            assertEquals(Pointer.AtPirogue(0, 1), c.state.value.pointer)
            assertEquals(2, c.state.value.choices.size)
            send(c, GameEvent.DieTapped)
            assertEquals(
                Refusal.ALREADY_ROLLED,
                c.state.value.refused
                    ?.reason,
            )
            send(c, GameEvent.PirogueTapped(1, 0))
            assertEquals(Refused(Refusal.NOT_YOUR_TURN, 0, 3), c.state.value.refused)
            assertEquals(listOf("refused", "refused", "refused"), feedback.log.filter { it == "refused" })
            send(c, GameEvent.PirogueTapped(0, 1))
            assertNull(c.state.value.refused)
            assertEquals(Track.FINISH, c.state.value.race.positions[0][1])
        }

    @Test
    fun `un coup sans choix part tout seul apres un refus`() =
        runTest {
            val c = controller(GameMode.Challenge(3))
            c.onEvent(GameEvent.DieTapped)
            c.onEvent(GameEvent.PirogueTapped(0, 0))
            assertEquals(
                Refusal.OVERSHOOT,
                c.state.value.refused
                    ?.reason,
            )
            assertTrue(
                c.state.value.choices
                    .isEmpty(),
            )
            settle()
            assertEquals(34, c.state.value.race.positions[0][1])
        }

    @Test
    fun `l'indice montre le coup et coute une etoile`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3)))
            val c = controller(GameMode.Challenge(2), repo)
            send(c, GameEvent.DieTapped, GameEvent.HintClicked)
            val hint = assertNotNull(c.state.value.hint)
            assertEquals(1, hint.pirogue)
            assertEquals(Reason.ARRIVE, hint.reason)
            assertEquals(
                1,
                repo.progress.value.run
                    ?.hints,
            )
            assertTrue("hint" in feedback.log)
            send(c, GameEvent.PirogueTapped(0, 1))
            assertNull(c.state.value.hint)
            play(c)
            assertEquals(2, assertIs<Overlay.Won>(c.state.value.overlay).stars)
            assertEquals(3, repo.progress.value.level)
        }

    @Test
    fun `les adversaires reflechissent a leur tour puis rendent la main`() =
        runTest {
            val c = controller(GameMode.Challenge(2), timing = Timing())
            send(c, GameEvent.DieTapped)
            c.onEvent(GameEvent.PirogueTapped(0, 1))
            assertEquals(1, c.state.value.thinking)
            assertTrue(!c.state.value.myTurn)
            send(c, GameEvent.PirogueTapped(0, 0))
            assertEquals(Track.FINISH, c.state.value.race.positions[0][1])
            settle()
            assertNull(c.state.value.thinking)
            assertTrue(c.state.value.myTurn)
            assertTrue(c.scene.settleAt <= currentTime)
        }

    @Test
    fun `chaque geste est garde et la course reprend la ou elle etait`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3)))
            val c = controller(GameMode.Challenge(2), repo)
            send(c, GameEvent.DieTapped)
            assertEquals(SavedRun(listOf(0)), repo.progress.value.run)
            val again = controller(GameMode.Challenge(2), repo)
            assertEquals(2, again.state.value.race.roll)
            assertEquals(Pointer.AtPirogue(0, 1), again.state.value.pointer)
            val other = controller(GameMode.Challenge(1), repo)
            assertNull(other.state.value.race.roll)
        }

    @Test
    fun `recommencer remet la course au depart`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3)))
            val c = controller(GameMode.Challenge(2), repo)
            send(c, GameEvent.DieTapped, GameEvent.PirogueTapped(0, 1))
            send(c, GameEvent.RestartClicked)
            assertEquals(Rules.initial(Campaign.challenge(2).config), c.state.value.race)
            assertNull(repo.progress.value.run)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertTrue(
                c.state.value.rolls
                    .isEmpty(),
            )
        }

    @Test
    fun `pause et journal des des s'ouvrent et se ferment`() =
        runTest {
            val c = controller(GameMode.Challenge(2))
            send(c, GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            send(c, GameEvent.DieTapped, GameEvent.HintClicked, GameEvent.PirogueTapped(0, 1))
            assertNull(c.state.value.race.roll)
            assertNull(c.state.value.hint)
            send(c, GameEvent.JournalClicked)
            assertEquals(Overlay.Journal, c.state.value.overlay)
            send(c, GameEvent.ResumeClicked, GameEvent.PauseClicked, GameEvent.NextClicked, GameEvent.HomeClicked)
            assertEquals(Overlay.Journal, c.state.value.overlay)
            send(c, GameEvent.JournalClosed)
            assertEquals(Overlay.None, c.state.value.overlay)
            send(c, GameEvent.PauseClicked, GameEvent.ResumeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            send(c, GameEvent.DieTapped)
            assertEquals(
                listOf(2),
                c.state.value.rolls
                    .map { it.face },
            )
        }

    @Test
    fun `le dixieme defi ouvre un coffre et annonce la regle suivante`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 10, stars = List(9) { 3 }))
            val c = controller(GameMode.Challenge(10), repo)
            play(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(0, won.toChest)
            assertEquals(Rule.SORTIE, won.unlocks)
            assertEquals(11, repo.progress.value.level)
        }

    @Test
    fun `la course du jour se gagne et fait avancer la serie`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Daily(20_000), repo)
            assertNull(c.state.value.upcoming)
            send(c, GameEvent.DieTapped)
            assertEquals(20_000L, repo.progress.value.daily.runDay)
            play(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(1, won.streak)
            assertEquals(20_000L, repo.progress.value.daily.lastWin)
            assertNull(repo.progress.value.daily.run)
        }

    @Test
    fun `une course libre perdue nomme le vainqueur et sa lecon`() =
        runTest {
            val repo = FakeProgressRepository()
            val setup = RaceSetup(listOf(Opponent.ADJOA))
            val lazy = Verifier.Player { s -> Tactics.moves(s).lastOrNull()?.let { Action.Move(it.pirogue) } ?: Action.Roll }
            val seed = (1L..200L).first { !Verifier.humanWins(FreeRace.config(setup, it), lazy) }
            val c = controller(GameMode.Free(setup, seed), repo)
            send(c, GameEvent.DieTapped)
            assertEquals(
                seed,
                repo.progress.value.race
                    ?.seed,
            )
            play(c) { s -> s.choices.last().pirogue }
            val lost = assertIs<Overlay.Lost>(c.state.value.overlay)
            assertEquals(Opponent.ADJOA, lost.winner)
            assertEquals(seed, lost.seed)
            assertEquals(c.state.value.fingerprint, lost.fingerprint)
            assertEquals(1, repo.progress.value.racePlayed)
            assertEquals(0, repo.progress.value.raceWins)
            assertNull(repo.progress.value.race)
            assertEquals("lose", feedback.log.last())
            send(c, GameEvent.RestartClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `une course libre se reprend et une victoire est comptee`() =
        runTest {
            val repo = FakeProgressRepository()
            val setup = RaceSetup(listOf(Opponent.YAYA))
            val seed = (1L..200L).first { Verifier.humanWins(FreeRace.config(setup, it)) }
            val mode = GameMode.Free(setup, seed)
            send(controller(mode, repo), GameEvent.DieTapped)
            assertNotNull(repo.progress.value.race)
            val c = controller(mode, repo)
            assertTrue(
                c.state.value.rolls
                    .isNotEmpty(),
            )
            play(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(seed, won.seed)
            assertEquals(1, repo.progress.value.raceWins)
            assertEquals(1, repo.progress.value.racePlayed)
        }

    @Test
    fun `a deux sur le meme ecran - chacun joue a son tour`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Free(RaceSetup.DUO, 5), repo)
            send(c, GameEvent.DieTapped)
            assertTrue(c.state.value.myTurn)
            play(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertTrue(won.human in 0..1)
            assertEquals(0, repo.progress.value.racePlayed)
            assertNull(repo.progress.value.race)
        }

    private companion object {
        const val MAX_GESTURES = 3_000
    }
}
