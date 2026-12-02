package dev.kevin.kevpirogue.di

import dev.kevin.kevpirogue.data.repository.ProgressRepositoryImpl
import dev.kevin.kevpirogue.data.time.SystemCalendar
import dev.kevin.kevpirogue.data.time.SystemWallClock
import dev.kevin.kevpirogue.domain.repository.Calendar
import dev.kevin.kevpirogue.domain.repository.ProgressRepository
import dev.kevin.kevpirogue.domain.repository.WallClock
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
import dev.kevin.kevpirogue.game.GameMode
import dev.kevin.kevpirogue.game.GameStore
import dev.kevin.kevpirogue.presentation.AppConfig
import dev.kevin.kevpirogue.presentation.AppController
import dev.kevin.kevpirogue.presentation.GameClock
import dev.kevin.kevpirogue.presentation.album.AlbumViewModel
import dev.kevin.kevpirogue.presentation.feedback.GameFeedback
import dev.kevin.kevpirogue.presentation.game.GameViewModel
import dev.kevin.kevpirogue.presentation.home.HomeViewModel
import dev.kevin.kevpirogue.presentation.navigation.AppNavigator
import dev.kevin.kevpirogue.presentation.settings.SettingsViewModel
import dev.kevin.kevpirogue.presentation.setup.SetupViewModel
import dev.kevin.kevpirogue.scene.Timing
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Services du système fournis par la plateforme (stockage, vibrations, sons) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
): Module =
    module {
        single { services }
        single { services.store }
        single { LanguagePreference(services.store) }
        single { services.haptics }
        single { services.sounds }
        single { config }
    }

val dataModule: Module =
    module {
        single<ProgressRepository> { ProgressRepositoryImpl(get()) }
        single<Calendar> { SystemCalendar() }
        single<WallClock> { SystemWallClock() }
    }

val domainModule: Module =
    module {
        factory { ObserveProgressUseCase(get()) }
        factory { SaveRunUseCase(get()) }
        factory { SaveDailyRunUseCase(get()) }
        factory { SaveRaceUseCase(get()) }
        factory { RecordWinUseCase(get()) }
        factory { RecordDailyWinUseCase(get()) }
        factory { RecordRaceUseCase(get()) }
        factory { RecordDiceUseCase(get()) }
        factory { SaveSetupUseCase(get()) }
        factory { ChooseHullUseCase(get()) }
        factory { NewSeedUseCase(get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { ResetProgressUseCase(get()) }
        factory { TodayUseCase(get()) }
    }

val presentationModule: Module =
    module {
        single { AppNavigator() }
        single { GameClock() }
        single {
            val progress = get<ObserveProgressUseCase>()
            GameFeedback(get(), get()) { progress().value.settings }
        }
        single { AppController(get(), get(), get()) }
        factory {
            val clock = get<GameClock>()
            GameDeps(
                store =
                    GameStore(
                        observeProgress = get(),
                        saveRun = get(),
                        saveDailyRun = get(),
                        saveRace = get(),
                        recordWin = get(),
                        recordDailyWin = get(),
                        recordRace = get(),
                        recordDice = get(),
                    ),
                feedback = get<GameFeedback>(),
                timing = if (get<AppConfig>().fast) Timing.INSTANT else Timing(),
                clock = clock::now,
            )
        }
        viewModel { HomeViewModel(get(), get(), get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
        viewModel { AlbumViewModel(get(), get(), get()) }
        viewModel { (duo: Boolean) -> SetupViewModel(duo, get(), get(), get(), get()) }
        viewModel { (mode: GameMode) -> GameViewModel(mode, get(), get(), get(), get(), get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
): List<Module> = listOf(platformModule(services, config), dataModule, domainModule, presentationModule)
