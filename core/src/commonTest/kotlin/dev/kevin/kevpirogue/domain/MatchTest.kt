package dev.kevin.kevpirogue.domain

import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.campaign.Daily
import dev.kevin.kevpirogue.domain.campaign.Verifier
import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Outcome
import dev.kevin.kevpirogue.domain.model.RaceEvent
import dev.kevin.kevpirogue.domain.model.Refusal
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.rules.Dice
import dev.kevin.kevpirogue.domain.rules.Track
import dev.kevin.kevpirogue.domain.session.ActionCodec
import dev.kevin.kevpirogue.domain.session.Match
import dev.kevin.kevpirogue.domain.session.RollRecord
import dev.kevin.kevpirogue.domain.session.SavedRun
import dev.kevin.kevpirogue.domain.session.Tip
import dev.kevin.kevpirogue.move
import dev.kevin.kevpirogue.race
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchTest {
    /** Joue la course : le conseiller pour les humains, au plus [limit] gestes humains. */
    private fun Match.play(limit: Int = Int.MAX_VALUE): Match {
        var gestures = 0
        while (!isOver && gestures < limit) {
            if (isHumanTurn) {
                human(Verifier.WISE.act(state))
                gestures++
            } else {
                botStep()
            }
        }
        return this
    }

    @Test
    fun `les gestes s'encodent en entiers et les codes inconnus sont refuses`() {
        for (a in listOf(Action.Roll, move(0), move(3))) assertEquals(a, ActionCodec.decode(ActionCodec.encode(a)))
        assertNull(ActionCodec.decode(-1))
        assertNull(ActionCodec.decode(5))
    }

    @Test
    fun `le premier defi se gagne en lancant le de`() {
        val m = Match(Campaign.challenge(1).config)
        assertTrue(m.isHumanTurn)
        val rolled = m.human(Action.Roll)
        assertIs<Outcome.Done>(rolled)
        assertEquals(RaceEvent.Rolled(0, 3, 0), rolled.events.first())
        val done = m.human(move(0)) as Outcome.Done
        assertTrue(RaceEvent.Won(0) in done.events)
        assertTrue(m.isOver)
        assertFalse(m.isHumanTurn)
        assertEquals(Outcome.Refused(Refusal.GAME_OVER), m.human(Action.Roll))
        assertNull(m.botStep())
        assertEquals(listOf(RollRecord(0, 3)), m.rolls)
        assertEquals(Dice.fingerprint(m.config.seed), m.fingerprint)
    }

    @Test
    fun `un geste refuse ne s'inscrit pas au journal`() {
        val m = Match(Campaign.challenge(1).config)
        assertEquals(Outcome.Refused(Refusal.ROLL_FIRST), m.human(move(0)))
        assertEquals(SavedRun(), m.snapshot())
    }

    @Test
    fun `la course attend l'adversaire puis le fait jouer`() {
        val config = race(listOf(listOf(42), listOf(0)), emptySet(), dice = listOf(5, 1)).config
        val m = Match(config)
        m.human(Action.Roll)
        assertFalse(m.isHumanTurn)
        assertEquals(Outcome.Refused(Refusal.NOT_YOUR_TURN), m.human(Action.Roll))
        assertNotNull(m.botStep())
        assertNotNull(m.botStep())
        assertNull(m.botStep())
        assertTrue(m.isHumanTurn)
        assertEquals(listOf(RollRecord(0, 5), RollRecord(1, 1)), m.rolls)
    }

    @Test
    fun `une partie gardee se rejoue a l'identique`() {
        val config = Daily.config(3)
        val first = Match(config).play(limit = 30)
        first.useHint()
        val again = Match(config, first.snapshot())
        assertEquals(first.state, again.state)
        assertEquals(first.rolls, again.rolls)
        assertEquals(1, again.hints)
        assertEquals(first.lost, again.lost)
    }

    @Test
    fun `le conseiller gagne la course du jour jusqu'au bout`() {
        val m = Match(Daily.config(3)).play()
        assertTrue(m.isOver)
        assertEquals(0, m.state.winner)
    }

    @Test
    fun `une sauvegarde abimee s'arrete au premier geste impossible`() {
        val config = Campaign.challenge(1).config
        val fresh = Match(config).state
        assertEquals(fresh, Match(config, SavedRun(listOf(99, 0))).state)
        assertEquals(fresh, Match(config, SavedRun(listOf(1, 0))).state)
        val after = Match(config, SavedRun(listOf(0, 1, 0, 0)))
        assertTrue(after.isOver)
    }

    @Test
    fun `une pirogue prise par un adversaire conseille les pontons ou la prudence`() {
        // Le joueur avance de 1 (case 3) ; l'adversaire, à sa position 21 (case 1), fait 2 et le prend.
        val dice = listOf(1, 2)
        val sheltered = Match(race(listOf(listOf(2), listOf(21)), dice = dice).config)
        sheltered.human(Action.Roll)
        sheltered.human(move(0))
        while (sheltered.botStep() != null) Unit
        assertEquals(1, sheltered.lost)
        assertEquals(listOf(Track.HOME), sheltered.state.positions[0])
        assertEquals(Tip.SHELTER, sheltered.tip())
        val open = Match(race(listOf(listOf(2), listOf(21)), setOf(Rule.PRISE), dice = dice).config)
        open.human(Action.Roll)
        open.human(move(0))
        while (open.botStep() != null) Unit
        assertEquals(Tip.CAPTURE, open.tip())
    }

    @Test
    fun `une prise du joueur est comptee`() {
        val m = Match(race(listOf(listOf(5), listOf(29)), dice = listOf(4)).config)
        m.human(Action.Roll)
        m.human(move(0))
        assertEquals(1, m.taken)
        assertEquals(0, m.lost)
    }

    @Test
    fun `des lancers perdus dans la remontee rappellent le chiffre exact`() {
        val m = Match(race(listOf(listOf(42), listOf(0)), emptySet(), dice = listOf(5, 1, 5)).config)
        m.human(Action.Roll)
        while (m.botStep() != null) Unit
        m.human(Action.Roll)
        assertEquals(2, m.wasted)
        assertEquals(Tip.EXACT, m.tip())
    }

    @Test
    fun `sans faute particuliere la lecon parle de sortie ou de rythme`() {
        assertEquals(Tip.LAUNCH, Match(race(listOf(listOf(5), listOf(5)), setOf(Rule.SORTIE)).config).tip())
        assertEquals(Tip.PACE, Match(race(listOf(listOf(5), listOf(5)), emptySet()).config).tip())
    }
}
