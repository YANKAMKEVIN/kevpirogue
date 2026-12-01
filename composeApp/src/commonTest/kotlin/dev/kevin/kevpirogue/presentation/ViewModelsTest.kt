package dev.kevin.kevpirogue.presentation

import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.campaign.FreeRace
import dev.kevin.kevpirogue.domain.model.DailyProgress
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.SavedRace
import dev.kevin.kevpirogue.domain.repository.Calendar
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
import dev.kevin.kevpirogue.game.GameDeps
import dev.kevin.kevpirogue.game.GameEvent
import dev.kevin.kevpirogue.game.GameMode
import dev.kevin.kevpirogue.game.GameStore
import dev.kevin.kevpirogue.game.Overlay
import dev.kevin.kevpirogue.presentation.album.AlbumViewModel
import dev.kevin.kevpirogue.presentation.feedback.Sounds
import dev.kevin.kevpirogue.presentation.game.GameViewModel
import dev.kevin.kevpirogue.presentation.home.HomeEvent
import dev.kevin.kevpirogue.presentation.home.HomeViewModel
import dev.kevin.kevpirogue.presentation.navigation.AppNavigator
import dev.kevin.kevpirogue.presentation.navigation.Route
import dev.kevin.kevpirogue.presentation.settings.SettingsEvent
import dev.kevin.kevpirogue.presentation.settings.SettingsViewModel
import dev.kevin.kevpirogue.presentation.setup.SetupEvent
import dev.kevin.kevpirogue.presentation.setup.SetupViewModel
import dev.kevin.kevpirogue.scene.Timing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ViewModelsTest {
    private val day = 20_000L
    private val calendar = Calendar { day }
    private val navigator = AppNavigator()
    private val config = AppConfig(fast = true, version = "1.2.3")
    private val seeds = NewSeedUseCase { 4_242L }

    private fun home(repo: FakeProgressRepository) = HomeViewModel(ObserveProgressUseCase(repo), TodayUseCase(calendar), navigator, config)

    private fun game(
        repo: FakeProgressRepository,
        mode: GameMode,
        sounds: RecordingSounds = RecordingSounds(),
    ): GameViewModel {
        val feedback = feedbackFor(repo, sounds)
        val clock = GameClock()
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
        return GameViewModel(mode, GameDeps(store, feedback, Timing.INSTANT, clock::now), navigator, feedback, clock, seeds)
    }

    private fun setup(
        repo: FakeProgressRepository,
        duo: Boolean,
    ) = SetupViewModel(duo, ObserveProgressUseCase(repo), SaveSetupUseCase(repo), seeds, navigator)

    /** Joue la course jusqu'au bout : lancer, puis la première pirogue proposée (les adversaires jouent seuls). */
    private fun playOut(vm: GameViewModel) {
        var guard = 0
        while (vm.state.value.overlay == Overlay.None && guard++ < MAX_GESTURES) {
            val s = vm.state.value
            when {
                s.canRoll -> vm.onEvent(GameEvent.DieTapped)
                s.choices.isNotEmpty() -> vm.onEvent(GameEvent.PirogueTapped(s.race.turn, s.choices.first().pirogue))
                else -> return
            }
        }
    }

    @Test
    fun `l'accueil d'un nouveau joueur propose le defi 1 - annonce la sortie et ferme le defi du jour`() =
        withMain {
            val vm = home(FakeProgressRepository())
            val s = vm.state.value
            assertEquals(1, s.level)
            assertEquals(0, s.stage)
            assertFalse(s.inProgress)
            assertFalse(s.dailyOpen)
            assertEquals(Rule.SORTIE, s.nextRule)
            assertEquals(Campaign.STAGE, s.toChest)
            assertEquals("1.2.3", s.version)
            vm.onEvent(HomeEvent.DailyClicked)
            assertEquals(Route.Home, navigator.current)
            vm.onEvent(HomeEvent.PlayClicked)
            assertEquals(Route.Game(GameMode.Challenge(1)), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.FreeClicked)
            assertEquals(Route.Setup(duo = false), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.DuoClicked)
            assertEquals(Route.Setup(duo = true), navigator.current)
        }

    @Test
    fun `l'accueil suit la progression - course en cours - etoiles - coffre - regle qui vient et serie`() =
        withMain {
            val repo =
                FakeProgressRepository(
                    Progress(
                        level = 14,
                        stars = List(13) { 2 },
                        run = SavedRun(listOf(1)),
                        daily = DailyProgress(lastWin = day - 1, streak = 4, bestStreak = 6),
                    ),
                )
            val vm = home(repo)
            val s = vm.state.value
            assertEquals(14, s.level)
            assertEquals(1, s.stage)
            assertTrue(s.inProgress)
            assertEquals(26, s.stars)
            assertEquals(7, s.toChest)
            assertEquals(Rule.PRISE, s.nextRule)
            assertTrue(s.dailyOpen)
            assertFalse(s.dailyDone)
            assertEquals(4, s.streak)
            vm.onEvent(HomeEvent.DailyClicked)
            assertEquals(Route.Game(GameMode.Daily(day)), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.AlbumClicked)
            assertEquals(Route.Album, navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.SettingsClicked)
            assertEquals(Route.Settings, navigator.current)
        }

    @Test
    fun `une serie interrompue retombe a zero et le defi du jour gagne se ferme`() =
        withMain {
            val broken = home(FakeProgressRepository(Progress(level = 12, daily = DailyProgress(lastWin = day - 3, streak = 5))))
            assertEquals(0, broken.state.value.streak)
            val done = home(FakeProgressRepository(Progress(level = 12, daily = DailyProgress(lastWin = day, streak = 5))))
            assertTrue(done.state.value.dailyDone)
            assertEquals(5, done.state.value.streak)
        }

    @Test
    fun `les reglages s'ecrivent tout de suite et l'effacement demande deux touchers`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 8, stars = List(7) { 3 }))
            navigator.open(Route.Settings)
            val vm =
                SettingsViewModel(ObserveProgressUseCase(repo), UpdateSettingsUseCase(repo), ResetProgressUseCase(repo), navigator, config)
            vm.onEvent(SettingsEvent.MusicChanged(0.2f))
            vm.onEvent(SettingsEvent.SfxChanged(7f))
            vm.onEvent(SettingsEvent.HapticsToggled)
            assertEquals(0.2f, vm.state.value.music)
            assertEquals(1f, vm.state.value.sfx)
            assertFalse(vm.state.value.haptics)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertTrue(vm.state.value.isResetArmed)
            assertEquals(8, repo.progress.value.level)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertFalse(vm.state.value.isResetArmed)
            assertEquals(1, repo.progress.value.level)
            assertFalse(repo.progress.value.settings.haptics)
            vm.onEvent(SettingsEvent.BackClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `le carnet tamponne les etapes finies - ouvre les motifs gagnes et compte les des et les courses libres`() =
        withMain {
            val faces = listOf(3L, 1L, 4L, 1L, 5L, 9L)
            val repo =
                FakeProgressRepository(
                    Progress(
                        level = 14,
                        stars = List(13) { 3 },
                        daily = DailyProgress(bestStreak = 6),
                        raceWins = 2,
                        racePlayed = 5,
                        faces = faces,
                    ),
                )
            navigator.open(Route.Album)
            val vm = AlbumViewModel(ObserveProgressUseCase(repo), ChooseHullUseCase(repo), navigator)
            val s = vm.state.value
            assertEquals(Campaign.STAGES, s.stages.size)
            assertTrue(s.stages[0].stamped)
            assertEquals(30, s.stages[0].stars)
            assertEquals(3, s.stages[1].won)
            assertTrue(s.stages[1].current)
            assertFalse(s.stages[1].stamped)
            assertEquals(0, s.stages[2].won)
            assertEquals(39, s.stars)
            assertEquals(6, s.bestStreak)
            assertEquals(0, s.beyond)
            assertEquals(2, s.hullsOpen)
            assertEquals(2 to 5, s.raceWins to s.racePlayed)
            assertEquals(faces, s.faces)
            assertTrue(vm.onHullChosen(1))
            assertEquals(1, vm.state.value.hull)
            vm.onHullChosen(5)
            assertEquals(1, vm.state.value.hull)
            vm.onBack()
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `apres la campagne le carnet compte les defis en plus`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 64, stars = List(63) { 1 }))
            val s = AlbumViewModel(ObserveProgressUseCase(repo), ChooseHullUseCase(repo), navigator).state.value
            assertTrue(s.stages.all { it.stamped && !it.current })
            assertEquals(3, s.beyond)
            assertEquals(FreeRace.HULLS, s.hullsOpen)
        }

    @Test
    fun `gagner le defi 1 d'un seul lancer - puis suivant ouvre le defi 2 a la place`() =
        withMain {
            val repo = FakeProgressRepository(Progress(hull = 2))
            val sounds = RecordingSounds()
            navigator.open(Route.Game(GameMode.Challenge(1)))
            val vm = game(repo, GameMode.Challenge(1), sounds)
            assertTrue(vm.now() >= 0)
            assertEquals(2, vm.pattern)
            vm.onEvent(GameEvent.DieTapped)
            val won = assertIs<Overlay.Won>(vm.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(2, repo.progress.value.level)
            assertTrue(Sounds.ROLL in sounds.played && Sounds.VICTORY in sounds.played)
            vm.starShown(0)
            vm.chestShown()
            assertEquals(listOf(Sounds.star(0), Sounds.CHEST), sounds.played.takeLast(2))
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(listOf(Route.Home, Route.Game(GameMode.Challenge(2))), navigator.entries.value.map { it.route })
        }

    @Test
    fun `le retour systeme ouvre la pause puis la referme et quitte une course finie`() =
        withMain {
            val repo = FakeProgressRepository()
            navigator.open(Route.Game(GameMode.Challenge(1)))
            val vm = game(repo, GameMode.Challenge(1))
            vm.onBack()
            assertEquals(Overlay.Pause, vm.state.value.overlay)
            vm.onBack()
            assertEquals(Overlay.None, vm.state.value.overlay)
            vm.onEvent(GameEvent.DieTapped)
            vm.onBack()
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `le retour systeme referme le journal des des`() =
        withMain {
            val vm = game(FakeProgressRepository(Progress(level = 2, stars = listOf(3))), GameMode.Challenge(2))
            vm.onEvent(GameEvent.JournalClicked)
            assertEquals(Overlay.Journal, vm.state.value.overlay)
            vm.onBack()
            assertEquals(Overlay.None, vm.state.value.overlay)
        }

    @Test
    fun `accueil depuis la pause et suite du defi du jour ramenent a l'accueil`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 12))
            navigator.open(Route.Game(GameMode.Daily(day)))
            val vm = game(repo, GameMode.Daily(day))
            vm.onEvent(GameEvent.PauseClicked)
            vm.onEvent(GameEvent.HomeClicked)
            assertEquals(Route.Home, navigator.current)
            navigator.open(Route.Game(GameMode.Daily(day)))
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `la course libre se regle - part et se reprend`() =
        withMain {
            val repo = FakeProgressRepository()
            navigator.open(Route.Setup(duo = false))
            val vm = setup(repo, duo = false)
            assertEquals(listOf(Opponent.YAYA), vm.state.value.setup.opponents)
            assertEquals(RaceSetup.SHORT, vm.state.value.setup.pirogues)
            vm.onEvent(SetupEvent.OpponentToggled(Opponent.SEKOU))
            vm.onEvent(SetupEvent.OpponentToggled(Opponent.FATOU))
            assertFalse(vm.state.value.canAdd)
            vm.onEvent(SetupEvent.OpponentToggled(Opponent.ADJOA))
            vm.onEvent(SetupEvent.PiroguesChosen(RaceSetup.LONG))
            val s = vm.state.value.setup
            assertEquals(listOf(Opponent.YAYA, Opponent.FATOU, Opponent.SEKOU), s.opponents)
            assertEquals(RaceSetup.LONG, s.pirogues)
            assertEquals(s, repo.progress.value.solo)
            assertFalse(vm.state.value.canResume)
            vm.onEvent(SetupEvent.ResumeClicked)
            assertEquals(Route.Setup(duo = false), navigator.current)
            vm.onEvent(SetupEvent.PlayClicked)
            assertEquals(Route.Game(GameMode.Free(s, 4_242L)), navigator.current)
            repo.update { it.copy(race = SavedRace(s, 77L, SavedRun(listOf(3)))) }
            navigator.home()
            navigator.open(Route.Setup(duo = false))
            assertTrue(vm.state.value.canResume)
            vm.onEvent(SetupEvent.ResumeClicked)
            assertEquals(Route.Game(GameMode.Free(s, 77L)), navigator.current)
            vm.onEvent(SetupEvent.BackClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `une course libre jouee jusqu'au bout est comptee - puis repart ou rentre`() =
        withMain {
            val repo = FakeProgressRepository()
            val mode = GameMode.Free(RaceSetup(), 31L)
            navigator.open(Route.Game(mode))
            val vm = game(repo, mode)
            playOut(vm)
            val overlay = vm.state.value.overlay
            assertTrue(overlay is Overlay.Won || overlay is Overlay.Lost)
            assertEquals(1, repo.progress.value.racePlayed)
            assertEquals(6, repo.progress.value.faces.size)
            assertTrue(
                repo.progress.value.faces
                    .sum() > 0,
            )
            vm.onEvent(GameEvent.NextClicked)
            val expected = if (overlay is Overlay.Won) Route.Game(GameMode.Free(RaceSetup(), 4_242L)) else Route.Home
            assertEquals(expected, navigator.current)
        }

    @Test
    fun `a deux - pas besoin d'adversaire et la course finie compte un gagnant`() =
        withMain {
            val repo = FakeProgressRepository()
            val vm = setup(repo, duo = true)
            assertTrue(vm.state.value.setup.duo)
            assertEquals(emptyList<Opponent>(), vm.state.value.setup.opponents)
            vm.onEvent(SetupEvent.OpponentToggled(Opponent.ADJOA))
            assertEquals(listOf(Opponent.ADJOA), repo.progress.value.duo.opponents)
            assertTrue(vm.state.value.canAdd)
            val race = game(repo, GameMode.Free(RaceSetup.DUO, 9L))
            assertEquals(2, race.state.value.race.config.players)
            playOut(race)
            val won = assertIs<Overlay.Won>(race.state.value.overlay)
            assertTrue(won.human in 0..1)
            assertEquals(0, repo.progress.value.racePlayed)
        }

    private companion object {
        const val MAX_GESTURES = 3_000
    }
}
