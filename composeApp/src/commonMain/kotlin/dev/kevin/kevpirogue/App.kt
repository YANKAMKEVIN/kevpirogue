package dev.kevin.kevpirogue

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.kevin.kevpirogue.presentation.AppConfig
import dev.kevin.kevpirogue.presentation.AppController
import dev.kevin.kevpirogue.presentation.navigation.AppNavigator
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.ui.components.LocalAnimated
import dev.kevin.kevpirogue.ui.components.LocalUiFeedback
import dev.kevin.kevpirogue.ui.navigation.AppNavHost
import dev.kevin.kevpirogue.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.PlatformServices
import dev.kevin.kit.ui.i18n.LocalizedApp
import dev.kevin.kit.ui.skin.LocalIdleMotion
import dev.kevin.kit.ui.skin.prefersReducedMotion
import org.koin.compose.koinInject

/** Point d'entrée Compose partagé par Android, iOS et le bureau (tests). Koin est démarré par la plateforme. */
@Composable
fun App(
    services: PlatformServices = koinInject(),
    controller: AppController = koinInject(),
    navigator: AppNavigator = koinInject(),
    config: AppConfig = koinInject(),
    language: LanguagePreference = koinInject(),
) {
    LaunchedEffect(Unit) {
        controller.loadSounds { path -> Res.readBytes(path) }
        controller.followMusic()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { controller.onBackground(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { controller.onBackground(false) }
    // Parcours automatisés, ou animations réduites dans les réglages du système : tout se met au repos.
    val animated = !config.fast && !prefersReducedMotion()
    LocalizedApp(language) {
        FleuveTheme {
            CompositionLocalProvider(
                LocalUiFeedback provides controller::uiTap,
                LocalEdgeSwipeBack provides services.edgeSwipeBack,
                LocalAnimated provides animated,
                LocalIdleMotion provides animated,
            ) {
                AppNavHost(navigator)
            }
        }
    }
}
