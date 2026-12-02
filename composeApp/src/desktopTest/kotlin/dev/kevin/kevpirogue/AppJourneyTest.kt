package dev.kevin.kevpirogue

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevpirogue.di.appModules
import dev.kevin.kevpirogue.domain.ai.Advisor
import dev.kevin.kevpirogue.domain.ai.Tactics
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.campaign.Daily
import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.repository.ProgressRepository
import dev.kevin.kevpirogue.domain.rules.Rules
import dev.kevin.kevpirogue.domain.session.Match
import dev.kevin.kevpirogue.domain.usecase.TodayUseCase
import dev.kevin.kevpirogue.presentation.AppConfig
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, écran de téléphone en portrait) : du premier lancement au
 * premier coffre, avec geste refusé, pause, reprise, échec puis course rejouée, course du jour, course
 * à deux, carnet et réglages. Les gestes sont ceux du conseiller, rejoués en miroir sur une course en
 * Kotlin pur : le dé ne dépendant que de la graine, le miroir et l'écran restent d'accord du début à la
 * fin. Puis les contrôles d'ergonomie de la grille QA : écrans avant de jouer, taille des cibles, place
 * du bouton principal, aucun toucher sans effet.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        // La CI tourne en anglais : le parcours vérifie les textes français.
        val store = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
        startKoin {
            modules(
                appModules(
                    PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Le conseiller : celui qui gagne chaque défi de la campagne. */
    private val wise: (RaceState) -> Int = { Advisor.best(it)?.pirogue ?: 0 }

    /** Le paresseux : il avance toujours la pirogue la plus en retard. Au défi 5, il perd. */
    private val lazy: (RaceState) -> Int = { Tactics.moves(it).last().pirogue }

    /** Gestes enregistrés par l'appli pour la course d'un défi (la sauvegarde suit chaque geste). */
    private val challengeLog: () -> List<Int> = { progress.run?.actions.orEmpty() }

    /**
     * Joue la course [config] à l'écran avec [pick], en la rejouant en miroir ; s'arrête à la victoire ou
     * à l'échec, ou après [limit] gestes du joueur.
     */
    private fun ComposeUiTest.playRace(
        config: RaceConfig,
        pick: (RaceState) -> Int,
        limit: Int = Int.MAX_VALUE,
        log: () -> List<Int> = challengeLog,
    ): Match = Match(config).also { drive(it, pick, limit, log) }

    /**
     * Continue la course du miroir : lancer le dé, puis toucher la pirogue choisie. Avant chaque geste, le
     * miroir rattrape l'appli (adversaires, coup sans choix que l'appli joue toute seule), puis on attend
     * que l'écran en soit au même point (mêmes gestes sauvegardés, et la main au joueur).
     */
    private fun ComposeUiTest.drive(
        mirror: Match,
        pick: (RaceState) -> Int,
        limit: Int = Int.MAX_VALUE,
        log: () -> List<Int> = challengeLog,
    ) {
        var moves = 0
        while (!mirror.isOver && moves < limit) {
            mirror.catchUp()
            if (mirror.isOver) break
            sync(mirror, log)
            val s = mirror.state
            val action =
                if (s.roll == null) {
                    Action.Roll.also { tap("de") }
                } else {
                    Action.Move(pick(s)).also { tap("pirogue-${s.turn}-${it.pirogue}") }
                }
            mirror.human(action)
            moves++
        }
        mirror.catchUp()
        if (mirror.isOver) waitTag(if (mirror.state.winner == 0) "victoire" else "echec")
    }

    /** Attend que l'écran ait rattrapé le miroir ; sinon, l'échec dit où chacun en est. */
    private fun ComposeUiTest.sync(
        mirror: Match,
        log: () -> List<Int>,
    ) {
        val expected = mirror.snapshot().actions
        try {
            waitUntil(timeoutMillis = TIMEOUT) { log() == expected && enabled("indice") }
        } catch (e: ComposeTimeoutException) {
            throw AssertionError(
                "Écran en retard sur le miroir : attendu $expected, sauvegardé ${log()}, " +
                    "indice présent=${exists("indice")} actif=${enabled("indice")}, " +
                    "miroir tour=${mirror.state.turn} dé=${mirror.state.roll}",
                e,
            )
        }
    }

    private fun ComposeUiTest.win(
        config: RaceConfig,
        log: () -> List<Int> = challengeLog,
    ) {
        val mirror = playRace(config, wise, log = log)
        assertEquals(0, mirror.state.winner)
    }

    @Test
    fun `du premier lancement au premier coffre - puis defi du jour - partie a deux - carnet et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            firstChallenges()
            pauseThenResume()
            loseThenReplay()
            reachFirstChest()
            dailyRace()
            duoRace()
            albumAndSettings()
        }

    /** Un écran, un bouton : le premier défi se gagne d'un lancer. Au deuxième, un geste refusé se dit. */
    private fun ComposeUiTest.firstChallenges() {
        waitTag("ecran-accueil")
        assertFalse(enabled("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("conseil"))
        assertTrue(exists("fleuve"))
        tap("de")
        waitTag("victoire")
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        next()

        // Défi 2 : toucher une pirogue avant d'avoir lancé est refusé, et le bandeau dit pourquoi.
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        tap("pirogue-0-0")
        assertTrue(exists("conseil"))
        assertTrue(progress.run?.actions.isNullOrEmpty())
        win(Campaign.challenge(2).config)
        next()
        win(Campaign.challenge(3).config)
        next()
    }

    /** Défi 4 : un lancer, pause, accueil ; la course est gardée et reprend là où elle en était. */
    private fun ComposeUiTest.pauseThenResume() {
        val mirror = playRace(Campaign.challenge(4).config, wise, limit = 1)
        sync(mirror, challengeLog)
        tap("pause")
        waitTag("pause-fenetre")
        assertTrue(exists("graine"))
        tap("reprendre")
        waitGone("pause-fenetre")
        tap("journal")
        waitTag("journal-fenetre")
        assertTrue(exists("journal-des"))
        tap("journal-fermer")
        waitGone("journal-fenetre")
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
        assertEquals(mirror.snapshot().actions, progress.run?.actions)
        tap("jouer")
        waitTag("ecran-partie")
        sync(mirror, challengeLog)
        tap("indice")
        waitUntil(timeoutMillis = TIMEOUT) { progress.run?.hints == 1 }
        drive(mirror, wise)
        assertEquals(0, mirror.state.winner)
        assertTrue(progress.stars.last() <= 2)
        next()
    }

    /** Défi 5 : à toujours traîner la pirogue de queue, on perd ; l'échec s'explique et la course se rejoue d'un toucher. */
    private fun ComposeUiTest.loseThenReplay() {
        val five = Campaign.challenge(5).config
        val lost = playRace(five, lazy)
        assertTrue(lost.state.winner != 0)
        assertTrue(exists("graine"))
        tap("rejouer")
        waitGone("echec")
        assertTrue(progress.run?.actions.isNullOrEmpty())
        win(five)
        next()
    }

    /** Jusqu'au défi 10 : le coffre de la première étape s'ouvre (et un nouveau motif de coque). */
    private fun ComposeUiTest.reachFirstChest() {
        for (n in FIRST_FREE..Campaign.STAGE) {
            win(Campaign.challenge(n).config)
            if (n < Campaign.STAGE) next()
        }
        assertTrue(exists("coffre"))
        assertEquals(Campaign.STAGE + 1, progress.level)
        tap("victoire-accueil")
        waitTag("ecran-accueil")
    }

    /** Course du jour : une victoire fait naître la série, puis elle se ferme jusqu'à demain. */
    private fun ComposeUiTest.dailyRace() {
        val day = GlobalContext.get().get<TodayUseCase>()()
        assertTrue(enabled("jour"))
        tap("jour")
        waitTag("ecran-partie")
        win(Daily.config(day)) {
            progress.daily.run
                ?.actions
                .orEmpty()
        }
        assertEquals(1, progress.daily.streak)
        tap("suivant")
        waitTag("ecran-accueil")
        assertFalse(enabled("jour"))
    }

    /** À deux : chacun son camp sur le même écran ; la course est gardée en quittant. */
    private fun ComposeUiTest.duoRace() {
        tap("deux")
        waitTag("ecran-course")
        tap("depart")
        waitTag("ecran-partie")
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        assertTrue(exists("camp-1"))
        tap("de")
        waitUntil(timeoutMillis = TIMEOUT) {
            progress.race
                ?.run
                ?.actions
                ?.isNotEmpty() == true
        }
        assertTrue(progress.race?.setup?.duo == true)
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.albumAndSettings() {
        tap("carnet")
        waitTag("ecran-carnet")
        assertTrue(exists("etape-0"))
        assertTrue(exists("carnet-des"))
        tap("motif-1")
        assertEquals(1, progress.hull)
        tap("retour")
        waitTag("ecran-accueil")
        tap("reglages")
        waitTag("ecran-reglages")
        tap("vibrations")
        assertFalse(progress.settings.haptics)
        tap("retour")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.next() {
        tap("suivant")
        waitGone("victoire")
    }

    @Test
    fun `ergonomie - un seul ecran avant de jouer - bouton principal sous le pouce - cibles d'au moins 44 dp`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")

            // Le bouton principal : au moins 240 x 52 dp, centré entre 70 et 80 % de la hauteur.
            val play = onNodeWithTag("jouer").fetchSemanticsNode()
            assertTrue(play.size.width >= MAIN_WIDTH && play.size.height >= MAIN_HEIGHT, "bouton principal : ${play.size}")
            val center = play.boundsInRoot.center.y / PHONE_HEIGHT
            assertTrue(center in MAIN_FROM..MAIN_TO, "bouton principal à ${center * PERCENT} % de la hauteur")
            assertTargets("accueil")

            // Un toucher, et on joue : le fleuve est le deuxième écran, et un lancer suffit à gagner.
            tap("jouer")
            waitTag("ecran-partie")
            assertTargets("défi 1")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("reprendre")
            waitGone("pause-fenetre")
            tap("de")
            waitTag("victoire")
            assertTargets("victoire")
        }

    @Test
    fun `ergonomie - les cibles restent assez grandes avec quatre camps et des pirogues serrees`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            for (level in listOf(Campaign.STAGE * 2 + 5, Campaign.STAGE * 4 + 5, Campaign.LEVELS)) {
                GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 }) }
                waitForIdle()
                tap("jouer")
                waitTag("ecran-partie")
                assertTargets("défi $level")
                // Quelques gestes : les pirogues se croisent sur le fleuve et restent touchables.
                playRace(Campaign.challenge(level).config, lazy, limit = GROW_MOVES)
                assertTargets("défi $level, en course")
                if (exists("echec")) {
                    tap("echec-accueil")
                } else if (exists("victoire")) {
                    tap("victoire-accueil")
                } else {
                    tap("pause")
                    tap("accueil")
                }
                waitTag("ecran-accueil")
            }
        }

    @Test
    fun `aucun toucher sans effet a l'accueil - chaque bouton mene quelque part`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 12, stars = List(11) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            val clickable = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            val destinations =
                listOf(
                    "jouer" to "ecran-partie",
                    "jour" to "ecran-partie",
                    "libre" to "ecran-course",
                    "deux" to "ecran-course",
                    "carnet" to "ecran-carnet",
                    "reglages" to "ecran-reglages",
                )
            assertEquals(destinations.size, clickable)
            destinations.forEach { (button, screen) ->
                tap(button)
                waitTag(screen)
                if (screen == "ecran-partie") {
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("retour")
                }
                waitTag("ecran-accueil")
            }
        }

    /** Toute cible tactile à l'écran mesure au moins 44 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val size = node.size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$where : cible de ${size.width} x ${size.height} dp")
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val FIRST_FREE = 6
        const val GROW_MOVES = 12
        const val MIN_TARGET = 44
        const val MAIN_WIDTH = 240
        const val MAIN_HEIGHT = 52
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val PERCENT = 100
        val TEST_TIMEOUT = 10.minutes
    }
}

private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 800

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un petit écran de téléphone en portrait, 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(PHONE_WIDTH.dp, PHONE_HEIGHT.dp)) { content() }
    }
}

/**
 * Fait jouer au miroir ce que l'appli joue sans attendre de toucher : les adversaires, et le coup sans
 * choix après un lancer (l'appli le joue toute seule, et le sauvegarde comme un geste du joueur).
 */
private fun Match.catchUp() {
    while (!isOver) {
        if (botStep() != null) continue
        val forced = state.roll?.let { Rules.forced(state) }
        if (forced == null || !isHumanTurn) return
        human(Action.Move(forced))
    }
}
