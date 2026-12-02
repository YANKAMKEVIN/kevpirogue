package dev.kevin.kevpirogue.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevpirogue.domain.ai.Advisor
import dev.kevin.kevpirogue.domain.ai.Tactics
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.repository.ProgressRepository
import dev.kevin.kevpirogue.domain.rules.Rules
import dev.kevin.kevpirogue.domain.session.Match
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.AndroidStore
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import java.io.File

/**
 * Parcours complet sur un vrai Android : accueil, premier défi gagné d'un lancer, défis suivants joués
 * comme le conseiller (rejoués en miroir : le dé ne dépend que de la graine), geste refusé, échec puis
 * course rejouée, retour système (pause), reprise après fermeture, course libre, carnet et réglages.
 * Mesure le temps jusqu'au premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevpirogue", 0)
            .edit()
            .clear()
            .commit()
        // La CI tourne en anglais : le parcours vérifie les textes français.
        LanguagePreference(AndroidStore(context, "kevpirogue")).select(AppLanguage.FRENCH)
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    private val wise: (RaceState) -> Int = { Advisor.best(it)?.pirogue ?: 0 }

    /** Le paresseux : il avance toujours la pirogue la plus en retard. Au défi 5, il perd. */
    private val lazy: (RaceState) -> Int = { Tactics.moves(it).last().pirogue }

    /** Gestes du défi en cours, tels que l'appli les a sauvegardés. */
    private fun saved(): List<Int> =
        GlobalContext
            .get()
            .get<ProgressRepository>()
            .progress.value.run
            ?.actions
            .orEmpty()

    /**
     * Joue à l'écran sur [mirror] : lancer le dé, puis toucher la pirogue que [pick] choisit ; jusqu'à la
     * fin ou [limit] gestes. Avant chaque geste, le miroir rattrape l'appli (adversaires, coup sans choix
     * joué tout seul) et l'écran doit en être au même point.
     */
    private fun play(
        mirror: Match,
        pick: (RaceState) -> Int,
        limit: Int = Int.MAX_VALUE,
    ) {
        var moves = 0
        while (!mirror.isOver && moves < limit) {
            mirror.catchUp()
            if (mirror.isOver) break
            sync(mirror)
            val s = mirror.state
            val action =
                if (s.roll == null) {
                    Action.Roll.also { rule.tap("de") }
                } else {
                    Action.Move(pick(s)).also { rule.tap("pirogue-${s.turn}-${it.pirogue}") }
                }
            mirror.human(action)
            moves++
        }
        mirror.catchUp()
        if (mirror.isOver) rule.waitTag(if (mirror.state.winner == 0) "victoire" else "echec")
    }

    /** Attend que l'écran ait rattrapé le miroir ; sinon, l'échec dit où chacun en est. */
    private fun sync(
        mirror: Match,
        needHint: Boolean = true,
    ) {
        val expected = mirror.snapshot().actions
        try {
            rule.waitUntil(TIMEOUT) { saved() == expected && (!needHint || rule.enabled("indice")) }
        } catch (e: ComposeTimeoutException) {
            throw AssertionError(
                "Écran en retard sur le miroir : attendu $expected, sauvegardé ${saved()}, " +
                    "indice présent=${rule.exists("indice")} actif=${rule.enabled("indice")}, " +
                    "miroir tour=${mirror.state.turn} dé=${mirror.state.roll}",
                e,
            )
        }
    }

    private fun win(number: Int) {
        play(Match(Campaign.challenge(number).config), wise)
        rule.tap("suivant")
        rule.waitGone("victoire")
    }

    @Test
    fun deLAccueilAuSixiemeDefi() {
        // Premier geste : accueil, un bouton, la table. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        rule.waitTag("de")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-defi-1")
        rule.tap("de")
        rule.waitTag("victoire")
        capture("03-victoire")
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Défi 2 : toucher une pirogue avant d'avoir lancé est refusé, et le bandeau dit pourquoi.
        rule.waitUntil(TIMEOUT) { rule.enabled("indice") }
        rule.tap("pirogue-0-0")
        capture("04-refus")
        win(2)
        win(3)
        capture("05-defi-4")
        win(4)

        // Défi 5 : à toujours traîner la pirogue de queue, on perd ; l'échec s'explique et la course se rejoue.
        play(Match(Campaign.challenge(5).config), lazy)
        rule.waitTag("echec")
        capture("06-echec")
        rule.tap("rejouer")
        rule.waitGone("echec")
        win(5)

        // Défi 6 : un lancer, retour système (pause), puis l'appli se ferme et reprend la course.
        val six = Match(Campaign.challenge(6).config)
        play(six, wise, limit = 1)
        sync(six, needHint = false)
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("07-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("08-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        capture("09-reprise")
        play(six, wise)
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Course libre, carnet et réglages.
        rule.tap("libre")
        rule.waitTag("ecran-course")
        capture("10-partie-libre")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("11-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("12-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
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
