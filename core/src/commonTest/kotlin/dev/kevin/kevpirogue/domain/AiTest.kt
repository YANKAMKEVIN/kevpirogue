package dev.kevin.kevpirogue.domain

import dev.kevin.kevpirogue.domain.ai.Advisor
import dev.kevin.kevpirogue.domain.ai.Brains
import dev.kevin.kevpirogue.domain.ai.Reason
import dev.kevin.kevpirogue.domain.ai.Tactics
import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.rules.Track
import dev.kevin.kevpirogue.move
import dev.kevin.kevpirogue.race
import dev.kevin.kevpirogue.rolled
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Le joueur (place 0) est du camp de l'étoile (départ case 0), l'adversaire (place 1) du camp du poisson
 * (départ case 20) : sa position p est la case (20 + p) % 40 de la boucle.
 */
class AiTest {
    @Test
    fun `une pirogue a six cases ou moins devant un adversaire est menacee`() {
        // Adversaires à leur position 30 : case 10. Elles atteignent les cases 11 à 16.
        val s = race(listOf(listOf(12, 2), listOf(30, 30)))
        assertEquals(2, Tactics.danger(s, 0, 12))
        assertEquals(0, Tactics.danger(s, 0, 2))
        assertEquals(0, Tactics.danger(s, 0, 17))
        // Hors de la boucle, sur un ponton ou sans la règle des prises : aucun danger.
        assertEquals(0, Tactics.danger(s, 0, 40))
        assertEquals(0, Tactics.danger(s, 0, 18))
        assertEquals(0, Tactics.danger(race(listOf(listOf(12), listOf(30)), setOf(Rule.PONTONS)), 0, 12))
    }

    @Test
    fun `une pirogue au village menace la case de depart de son camp`() {
        val s = race(listOf(listOf(20, 2), listOf(Track.HOME, 5)), setOf(Rule.PRISE, Rule.SORTIE))
        assertEquals(1, Tactics.danger(s, 0, 20))
    }

    @Test
    fun `les coups distincts sont lus avec leurs consequences`() {
        val s = race(listOf(listOf(5, 5, 30), listOf(29, 29))).rolled(4)
        val moves = Tactics.moves(s)
        assertEquals(listOf(0, 2), moves.map { it.pirogue })
        assertEquals(listOf(1 to 0, 1 to 1), moves.first().captures)
        assertTrue(moves.none { it.launches || it.arrives || it.entersChannel })
        assertTrue(Tactics.moves(race(listOf(listOf(5), listOf(29)))).isEmpty())
        assertEquals(6 + 6 + 31, Tactics.progress(s, 0))
    }

    @Test
    fun `le conseiller dit de lancer le de puis se tait une fois la course finie`() {
        val s = race(listOf(listOf(5), listOf(29)))
        assertEquals(Reason.ROLL, Advisor.advise(s)?.reason)
        assertNull(Advisor.advise(s)?.pirogue)
        assertNull(Advisor.advise(s.copy(winner = 0)))
    }

    @Test
    fun `un seul coup possible est annonce comme tel`() {
        val s = race(listOf(listOf(5, Track.FINISH), listOf(29, 29))).rolled(1)
        assertEquals(Reason.ONLY, Advisor.advise(s)?.reason)
    }

    @Test
    fun `le conseiller accoste d'abord`() {
        val advice = Advisor.advise(race(listOf(listOf(41, 5), listOf(5, 5))).rolled(3))
        assertEquals(0, advice?.pirogue)
        assertEquals(Reason.ARRIVE, advice?.reason)
        assertEquals(Track.FINISH, advice?.move?.to)
    }

    @Test
    fun `le conseiller prend une pirogue adverse`() {
        val advice = Advisor.advise(race(listOf(listOf(5, 30), listOf(29, 29))).rolled(4))
        assertEquals(0, advice?.pirogue)
        assertEquals(Reason.CAPTURE, advice?.reason)
    }

    @Test
    fun `le conseiller sauve une pirogue menacee`() {
        val escape = Advisor.advise(race(listOf(listOf(12, 2), listOf(30, 30))).rolled(5))
        assertEquals(0, escape?.pirogue)
        assertEquals(Reason.ESCAPE, escape?.reason)
        val shelter = Advisor.advise(race(listOf(listOf(12, 1), listOf(30, 30))).rolled(6))
        assertEquals(0, shelter?.pirogue)
        assertEquals(Reason.SHELTER, shelter?.reason)
    }

    @Test
    fun `le conseiller rentre dans la remontee et sort sur un 6`() {
        val channel = Advisor.advise(race(listOf(listOf(36, 2), listOf(5, 5))).rolled(4))
        assertEquals(0, channel?.pirogue)
        assertEquals(Reason.CHANNEL, channel?.reason)
        val launch = Advisor.advise(race(listOf(listOf(Track.HOME, 3), listOf(5, 5))).rolled(6))
        assertEquals(0, launch?.pirogue)
        assertEquals(Reason.LAUNCH, launch?.reason)
    }

    @Test
    fun `le conseiller evite de s'exposer puis avance simplement`() {
        // Adversaires à leur position 26 : case 6, elles atteignent 7 à 12.
        val safe = Advisor.advise(race(listOf(listOf(3, 13), listOf(26, 26))).rolled(4))
        assertEquals(1, safe?.pirogue)
        assertEquals(Reason.SAFE, safe?.reason)
        val plain = Advisor.advise(race(listOf(listOf(1, 13), listOf(5, 5))).rolled(4))
        assertEquals(Reason.ADVANCE, plain?.reason)
    }

    @Test
    fun `chacun lance le de quand il n'a rien a jouer`() {
        val idle = race(listOf(listOf(Track.HOME), listOf(5)), setOf(Rule.SORTIE))
        for (o in Opponent.entries) {
            assertEquals(Action.Roll, Brains.decide(idle, o))
            assertEquals(Action.Roll, Brains.decide(idle.rolled(3), o))
        }
    }

    @Test
    fun `Fatou pousse la pirogue de tete et ne sort qu'en dernier`() {
        val s = race(listOf(listOf(Track.HOME, 5, 20), listOf(5, 5, 5))).rolled(6)
        assertEquals(move(2), Brains.decide(s, Opponent.FATOU))
        val home = race(listOf(listOf(Track.HOME, Track.FINISH), listOf(5, 5))).rolled(6)
        assertEquals(move(0), Brains.decide(home, Opponent.FATOU))
    }

    @Test
    fun `Sekou prend - accoste - se sauve - sort - puis choisit le plus sur`() {
        val capture = race(listOf(listOf(1, 5), listOf(29, 29))).rolled(4)
        assertEquals(move(1), Brains.decide(capture, Opponent.SEKOU))
        val arrive = race(listOf(listOf(1, 41), listOf(5, 5))).rolled(3)
        assertEquals(move(1), Brains.decide(arrive, Opponent.SEKOU))
        val escape = race(listOf(listOf(12, 2), listOf(30, 30))).rolled(5)
        assertEquals(move(0), Brains.decide(escape, Opponent.SEKOU))
        val launch = race(listOf(listOf(Track.HOME, 2), listOf(5, 5))).rolled(6)
        assertEquals(move(0), Brains.decide(launch, Opponent.SEKOU))
        val careful = race(listOf(listOf(3, 13), listOf(26, 26))).rolled(4)
        assertEquals(move(1), Brains.decide(careful, Opponent.SEKOU))
    }

    @Test
    fun `Mami Adjoa joue comme le conseiller et Yaya tire son hasard de la graine`() {
        val s = race(listOf(listOf(3, 13, 20), listOf(26, 26, 26))).rolled(4)
        assertEquals(move(Advisor.best(s)!!.pirogue), Brains.decide(s, Opponent.ADJOA))
        val yaya = Brains.decide(s, Opponent.YAYA)
        assertEquals(yaya, Brains.decide(s, Opponent.YAYA))
        assertTrue((yaya as Action.Move).pirogue in Tactics.moves(s).map { it.pirogue })
    }
}
