package dev.kevin.kevpirogue.domain

import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.domain.rules.Dice
import dev.kevin.kevpirogue.domain.rules.Track
import dev.kevin.kit.random.Mulberry32
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiceTest {
    @Test
    fun `le tirage n est le n-ieme nombre de Mulberry32 de la graine - verifiable par tous`() {
        for (seed in listOf(0L, 1L, 42L, 123_456_789L, -7L)) {
            val rng = Mulberry32(seed)
            repeat(200) { k ->
                val expected = (rng.next() * 6).toInt() + 1
                assertEquals(expected, Dice.face(seed, k), "graine $seed, tirage $k")
            }
        }
    }

    @Test
    fun `le de est equilibre - chaque face sort environ une fois sur six`() {
        val faces = Dice.faces(2026, 12_000)
        assertTrue(faces.all { it in 1..6 })
        val counts = Dice.counts(faces)
        assertEquals(6, counts.size)
        assertEquals(12_000, counts.sum())
        counts.forEach { assertTrue(abs(it - 2_000) < 200, "face trop rare ou trop frequente : $counts") }
    }

    @Test
    fun `l'empreinte suit la graine`() {
        assertEquals(Dice.fingerprint(77), Dice.fingerprint(77))
        assertNotEquals(Dice.fingerprint(77), Dice.fingerprint(78))
        assertEquals(8, Dice.fingerprint(1).length)
    }

    @Test
    fun `on retrouve une graine qui commence par les des voulus`() {
        val seed = Dice.seedStartingWith(listOf(6, 6, 1), from = 10)
        assertTrue(seed >= 10)
        assertEquals(listOf(6, 6, 1), Dice.faces(seed, 3))
    }

    @Test
    fun `le parcours - cases de la boucle - remontee et debarcadere`() {
        assertEquals(0, Track.square(Camp.ETOILE, 0))
        assertEquals(20, Track.square(Camp.POISSON, 0))
        assertEquals(5, Track.square(Camp.POISSON, 25))
        assertEquals(38, Track.square(Camp.ETOILE, Track.LAST_LOOP))
        assertNull(Track.square(Camp.LUNE, Track.LAST_LOOP + 1))
        assertNull(Track.square(Camp.LUNE, Track.HOME))
        assertTrue(Track.inChannel(40))
        assertFalse(Track.inChannel(Track.FINISH))
        assertFalse(Track.onLoop(Track.HOME))
        assertEquals(44, Track.FINISH)
        assertEquals(45, Track.remaining(Track.HOME))
        assertEquals(0, Track.remaining(Track.FINISH))
        assertEquals(setOf(0, 8, 10, 18, 20, 28, 30, 38), Track.PONTONS)
        assertEquals(30, Track.startSquare(Camp.LOSANGE))
    }
}
