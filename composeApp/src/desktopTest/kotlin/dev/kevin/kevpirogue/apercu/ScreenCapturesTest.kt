package dev.kevin.kevpirogue.apercu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevpirogue.App
import dev.kevin.kevpirogue.di.appModules
import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.repository.ProgressRepository
import dev.kevin.kevpirogue.presentation.AppConfig
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.io.File
import java.util.Base64
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Captures des écrans du jeu, rendues hors écran par la cible bureau : téléphone en portrait (390 x 844 dp,
 * densité 2), téléphone couché et fenêtre d'ordinateur. Les images vont dans `build/reports/captures`
 * (la CI les publie avec les rapports) : de quoi relire l'habillage sans téléphone. Chaque capture doit
 * être un vrai dessin, pas un aplat.
 */
@OptIn(ExperimentalTestApi::class)
class ScreenCapturesTest {
    @BeforeTest
    fun start() {
        stopKoin()
        val store = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
        startKoin {
            modules(
                appModules(
                    PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "captures"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private fun progress(level: Int) {
        GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 + it % 3 }) }
    }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.waitTurn() =
        waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasTestTag("indice") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.show() {
        setContent {
            val owner = remember { ResumedOwner() }
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                Box(Modifier.fillMaxSize()) { App() }
            }
        }
    }

    /** Enregistre l'écran courant, et vérifie qu'il n'est pas un aplat (au moins quelques couleurs). */
    private fun ComposeUiTest.capture(name: String) {
        waitForIdle()
        val bitmap = onRoot().captureToImage().asSkiaBitmap()
        val colors = HashSet<Int>()
        for (y in 0 until bitmap.height step SAMPLE) {
            for (x in 0 until bitmap.width step SAMPLE) colors += bitmap.getColor(x, y)
        }
        assertTrue(colors.size >= MIN_COLORS, "$name : ${colors.size} couleurs seulement")
        val png = Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.PNG)
        assertTrue(png != null, "$name : image non encodée")
        val dir = File(OUTPUT).apply { mkdirs() }
        File(dir, "$name.png").writeBytes(png!!.bytes)
        if (System.getenv(JOURNAL_ENV) == "1") printToLog(name, bitmap)
    }

    /**
     * Copie l'image dans la sortie standard (JPEG en base64, par tranches, entre des marqueurs) : c'est le
     * seul moyen de relire les captures quand on n'a que le journal de la CI. `outils/captures-du-journal.py`
     * les reconstruit.
     */
    private fun printToLog(
        name: String,
        bitmap: Bitmap,
    ) {
        val jpeg = Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.JPEG, JPEG_QUALITY)
        assertTrue(jpeg != null, "$name : JPEG non encodé")
        Base64
            .getEncoder()
            .encodeToString(jpeg!!.bytes)
            .chunked(LOG_CHUNK)
            .forEachIndexed { i, part -> println("CAPTURE|$name|$i|$part") }
        println("CAPTURE-FIN|$name")
    }

    @Test
    fun `telephone en portrait - accueil, carnet, course libre, reglages`() =
        runSkikoComposeUiTest(size = PHONE, density = Density(PHONE_DENSITY)) {
            show()
            waitTag("ecran-accueil")
            capture("portrait-accueil")
            tap("carnet")
            waitTag("ecran-carnet")
            capture("portrait-carnet")
            tap("retour")
            tap("libre")
            waitTag("ecran-course")
            capture("portrait-course-libre")
            tap("retour")
            tap("reglages")
            waitTag("ecran-reglages")
            capture("portrait-reglages")
        }

    @Test
    fun `telephone en portrait - premier defi, pause, journal, victoire`() =
        runSkikoComposeUiTest(size = PHONE, density = Density(PHONE_DENSITY)) {
            show()
            tap("jouer")
            waitTag("ecran-partie")
            waitTurn()
            capture("portrait-defi")
            tap("pause")
            waitTag("pause-fenetre")
            capture("portrait-pause")
            tap("reprendre")
            tap("journal")
            waitTag("journal-fenetre")
            capture("portrait-journal")
            tap("journal-fermer")
            tap("de")
            waitTag("victoire")
            capture("portrait-victoire")
        }

    @Test
    fun `telephone en portrait - accueil avance et course a quatre camps`() =
        runSkikoComposeUiTest(size = PHONE, density = Density(PHONE_DENSITY)) {
            progress(Campaign.STAGE * 4 + 5)
            show()
            waitTag("ecran-accueil")
            capture("portrait-accueil-avance")
            tap("jouer")
            waitTag("ecran-partie")
            waitTurn()
            capture("portrait-quatre-camps")
            tap("indice")
            capture("portrait-indice")
        }

    @Test
    fun `telephone couche et ordinateur - accueil et course`() {
        listOf("paysage" to LANDSCAPE, "ordinateur" to DESKTOP).forEach { (name, size) ->
            start()
            runSkikoComposeUiTest(size = size, density = Density(1f)) {
                progress(Campaign.STAGE * 2 + 5)
                show()
                waitTag("ecran-accueil")
                capture("$name-accueil")
                tap("jouer")
                waitTag("ecran-partie")
                waitTurn()
                capture("$name-course")
                tap("pause")
                waitTag("pause-fenetre")
                capture("$name-pause")
            }
        }
    }

    @Test
    fun `telephone couche - premier defi gagne`() =
        runSkikoComposeUiTest(size = LANDSCAPE, density = Density(1f)) {
            show()
            tap("jouer")
            waitTag("ecran-partie")
            waitTurn()
            capture("paysage-defi")
            tap("de")
            waitTag("victoire")
            capture("paysage-victoire")
        }

    private companion object {
        const val TIMEOUT = 20_000L
        const val PHONE_DENSITY = 2f
        const val SAMPLE = 8
        const val MIN_COLORS = 12
        const val OUTPUT = "build/reports/captures"
        const val JOURNAL_ENV = "CAPTURES_JOURNAL"
        const val JPEG_QUALITY = 88
        const val LOG_CHUNK = 4000
        val PHONE = Size(780f, 1688f)
        val LANDSCAPE = Size(844f, 390f)
        val DESKTOP = Size(1280f, 800f)
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}
