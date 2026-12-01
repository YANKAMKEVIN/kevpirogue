package dev.kevin.kevpirogue.presentation

import dev.kevin.kevpirogue.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevpirogue.presentation.feedback.Sounds
import dev.kevin.kevpirogue.scene.CueKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppControllerTest {
    private val repo = FakeProgressRepository()
    private val sounds = RecordingSounds()
    private val haptics = RecordingHaptics()
    private val feedback = feedbackFor(repo, sounds, haptics)
    private val controller = AppController(ObserveProgressUseCase(repo), feedback, sounds)

    @Test
    fun `charge toute la banque de sons - un fichier manquant n'empeche rien`() =
        runTest {
            controller.loadSounds { path ->
                if (path.endsWith("${Sounds.VICTORY}.wav")) error("absent") else path.encodeToByteArray()
            }
            assertTrue(controller.isLoaded)
            assertEquals(Sounds.ALL.size - 1, sounds.loaded.size)
            assertEquals("files/sons/de.wav", sounds.loaded[Sounds.ROLL]?.decodeToString())
        }

    @Test
    fun `la musique suit le reglage de volume et se coupe a zero`() =
        runTest(UnconfinedTestDispatcher()) {
            val job = launch { controller.followMusic() }
            assertEquals(Sounds.MUSIC, sounds.looping?.first)
            repo.update { it.copy(settings = it.settings.copy(music = 0.0)) }
            assertNull(sounds.looping)
            repo.update { it.copy(settings = it.settings.copy(music = 0.3)) }
            assertEquals(0.3f, sounds.looping?.second)
            job.cancel()
        }

    @Test
    fun `l'arriere-plan suspend le son`() {
        controller.onBackground(true)
        assertTrue(sounds.suspended)
        controller.onBackground(false)
        assertFalse(sounds.suspended)
        controller.uiTap()
        assertEquals(Sounds.UI, sounds.played.last())
    }

    @Test
    fun `chaque temps fort de la course a son bruit - et presque tous leur vibration`() {
        CueKind.entries.forEach { feedback.cue(it, 0) }
        feedback.refused()
        feedback.hint()
        feedback.turn()
        feedback.win()
        feedback.lose()
        feedback.star(1)
        feedback.chest()
        assertEquals(
            CueKind.entries.map { Sounds.of(it) } +
                listOf(Sounds.REFUSED, Sounds.HINT, Sounds.TURN, Sounds.VICTORY, Sounds.DEFEAT, Sounds.star(1), Sounds.CHEST),
            sounds.played,
        )
        // Le changement de tour ne vibre pas : tout le reste, si.
        assertEquals(sounds.played.size - 1, haptics.calls.size)
        assertTrue(CueKind.entries.all { Sounds.of(it) in Sounds.ALL })
    }

    @Test
    fun `sans vibrations seuls les sons restent`() {
        repo.update { it.copy(settings = it.settings.copy(haptics = false)) }
        feedback.cue(CueKind.LAUNCH, 0)
        feedback.win()
        feedback.ui()
        assertEquals(3, sounds.played.size)
        assertTrue(haptics.calls.isEmpty())
    }

    @Test
    fun `chaque coup de pagaie d'une glissade monte d'une note - puis reste en haut`() {
        (0..Sounds.PADDLE_STEPS + 2).forEach { feedback.cue(CueKind.STEP, it) }
        assertEquals(
            (0 until Sounds.PADDLE_STEPS).map(Sounds::paddle) + List(3) { Sounds.paddle(Sounds.PADDLE_STEPS - 1) },
            sounds.played,
        )
        assertTrue(sounds.played.all { it in Sounds.ALL })
    }

    @Test
    fun `tous les sons de la banque ont un nom distinct`() {
        assertEquals(Sounds.ALL.size, Sounds.ALL.toSet().size)
    }
}
