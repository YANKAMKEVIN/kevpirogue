package dev.kevin.kevpirogue.domain

import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Outcome
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.RaceEvent
import dev.kevin.kevpirogue.domain.model.Refusal
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.Seat
import dev.kevin.kevpirogue.domain.model.Status
import dev.kevin.kevpirogue.domain.rules.Reach
import dev.kevin.kevpirogue.domain.rules.Rules
import dev.kevin.kevpirogue.domain.rules.Track
import dev.kevin.kevpirogue.done
import dev.kevin.kevpirogue.move
import dev.kevin.kevpirogue.race
import dev.kevin.kevpirogue.rolled
import dev.kevin.kevpirogue.then
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    private val two = listOf<Seat>(Seat.Human(), Seat.Bot(Opponent.YAYA))

    private fun refused(
        outcome: Outcome,
        reason: Refusal,
    ) = assertEquals(reason, assertIs<Outcome.Refused>(outcome).reason)

    @Test
    fun `au depart les pirogues sont au village - ou deja a l'eau sans la regle de sortie`() {
        val home = Rules.initial(RaceConfig(two, 4, setOf(Rule.SORTIE), 1))
        assertTrue(home.positions.flatten().all { it == Track.HOME })
        val water = Rules.initial(RaceConfig(two, 2, emptySet(), 1))
        assertEquals(listOf(listOf(0, 0), listOf(0, 0)), water.positions)
        assertEquals(0, water.turn)
        assertNull(water.roll)
        assertEquals(Status.PLAYING, water.status)
    }

    @Test
    fun `les positions imposees sont bornees et completees`() {
        val s = Rules.initial(RaceConfig(two, 2, setOf(Rule.SORTIE), 1, listOf(listOf(50, -5), listOf(3))))
        assertEquals(listOf(listOf(Track.FINISH, Track.HOME), listOf(3, Track.HOME)), s.positions)
    }

    @Test
    fun `une course mal formee est refusee`() {
        assertFailsWith<IllegalArgumentException> { Rules.initial(RaceConfig(listOf(Seat.Human()), 2, emptySet(), 1)) }
        assertFailsWith<IllegalArgumentException> { Rules.initial(RaceConfig(two, 5, emptySet(), 1)) }
        assertFailsWith<IllegalArgumentException> { Rules.initial(RaceConfig(two, 2, emptySet(), 1, listOf(listOf(1)))) }
    }

    @Test
    fun `les camps se font face a deux et se suivent a trois ou quatre`() {
        assertEquals(listOf(Camp.ETOILE, Camp.POISSON), RaceConfig(two, 2, emptySet(), 1).camps)
        val three = two + Seat.Bot(Opponent.FATOU)
        assertEquals(listOf(Camp.ETOILE, Camp.LUNE, Camp.POISSON), RaceConfig(three, 2, emptySet(), 1).camps)
        assertEquals(Camp.entries, RaceConfig(three + Seat.Bot(Opponent.SEKOU), 2, emptySet(), 1).camps)
    }

    @Test
    fun `ou va une pirogue - sortie - accostage exact - deja arrivee`() {
        val s = race(listOf(listOf(Track.HOME, 42, Track.FINISH), listOf(0, 0, 0)), setOf(Rule.SORTIE))
        assertEquals(Reach.No(Refusal.NEEDS_SIX), Rules.reach(s, 0, 3))
        assertEquals(Reach.To(0), Rules.reach(s, 0, 6))
        assertEquals(Reach.To(Track.FINISH), Rules.reach(s, 1, 2))
        assertEquals(Reach.No(Refusal.OVERSHOOT), Rules.reach(s, 1, 3))
        assertEquals(Reach.No(Refusal.ARRIVED), Rules.reach(s, 2, 1))
        assertEquals(Reach.No(Refusal.NO_SUCH), Rules.reach(s, 7, 1))
        val free = race(listOf(listOf(Track.HOME), listOf(0)), emptySet())
        assertEquals(Reach.To(0), Rules.reach(free, 0, 3))
    }

    @Test
    fun `lancer puis avancer - la main passe a l'adversaire`() {
        val s = race(listOf(listOf(10), listOf(30)), emptySet(), dice = listOf(4))
        val rolled = s.done(Action.Roll)
        assertEquals(listOf<RaceEvent>(RaceEvent.Rolled(0, 4, 0)), rolled.events)
        assertEquals(4, rolled.state.roll)
        assertEquals(1, rolled.state.rolls)
        refused(Rules.apply(rolled.state, Action.Roll), Refusal.ALREADY_ROLLED)
        val moved = rolled.state.done(move(0))
        assertEquals(listOf<RaceEvent>(RaceEvent.Moved(0, 0, 10, 14)), moved.events)
        assertEquals(14, moved.state.positions[0][0])
        assertEquals(1, moved.state.turn)
        assertNull(moved.state.roll)
        refused(Rules.apply(moved.state, move(0)), Refusal.ROLL_FIRST)
        refused(Rules.apply(rolled.state, move(3)), Refusal.NO_SUCH)
    }

    @Test
    fun `sans coup possible la main passe toute seule`() {
        val s = race(listOf(listOf(Track.HOME), listOf(Track.HOME)), setOf(Rule.SORTIE), dice = listOf(3))
        val d = s.done(Action.Roll)
        assertEquals(listOf(RaceEvent.Rolled(0, 3, 0), RaceEvent.NoMove(0, 3)), d.events)
        assertEquals(1, d.state.turn)
        assertNull(d.state.roll)
    }

    @Test
    fun `un 6 sort une pirogue et fait relancer avec la relance`() {
        val s = race(listOf(listOf(Track.HOME, Track.HOME), listOf(0, 0)), setOf(Rule.SORTIE, Rule.RELANCE), dice = listOf(6))
        val rolled = s.then(Action.Roll)
        assertEquals(1, rolled.sixes)
        val d = rolled.done(move(1))
        assertEquals(listOf(RaceEvent.Moved(0, 1, Track.HOME, 0), RaceEvent.Again(0)), d.events)
        assertEquals(0, d.state.turn)
        assertNull(d.state.roll)
        assertEquals(1, d.state.sixes)
    }

    @Test
    fun `un 6 sans coup possible fait quand meme relancer`() {
        val s = race(listOf(listOf(43), listOf(0)), setOf(Rule.RELANCE), dice = listOf(6))
        val d = s.done(Action.Roll)
        assertEquals(listOf(RaceEvent.Rolled(0, 6, 0), RaceEvent.NoMove(0, 6), RaceEvent.Again(0)), d.events)
        assertEquals(0, d.state.turn)
    }

    @Test
    fun `trois 6 d'affilee font passer la main sans jouer`() {
        val s = race(listOf(listOf(0), listOf(0)), setOf(Rule.RELANCE), dice = listOf(6, 6, 6))
        val third =
            s
                .then(Action.Roll)
                .then(move(0))
                .then(Action.Roll)
                .then(move(0))
                .done(Action.Roll)
        assertEquals(listOf(RaceEvent.Rolled(0, 6, 2), RaceEvent.ThirdSix(0)), third.events)
        assertEquals(12, third.state.positions[0][0])
        assertEquals(1, third.state.turn)
        assertEquals(0, third.state.sixes)
        assertNull(third.state.roll)
    }

    @Test
    fun `sans la relance un 6 ne fait pas rejouer`() {
        val s = race(listOf(listOf(0), listOf(0)), emptySet(), dice = listOf(6))
        val d = s.then(Action.Roll).done(move(0))
        assertEquals(1, d.state.turn)
        assertEquals(0, d.state.sixes)
    }

    @Test
    fun `tomber sur une pirogue adverse la renvoie au village`() {
        // L'adversaire (camp du poisson, départ case 20) est à sa position 29 : case 9 de la boucle.
        val s = race(listOf(listOf(5, Track.HOME), listOf(29, 29)), setOf(Rule.PRISE), dice = listOf(4))
        val d = s.then(Action.Roll).done(move(0))
        assertEquals(
            listOf(
                RaceEvent.Moved(0, 0, 5, 9),
                RaceEvent.Captured(1, 0, 29, 0),
                RaceEvent.Captured(1, 1, 29, 0),
            ),
            d.events,
        )
        assertEquals(listOf(Track.HOME, Track.HOME), d.state.positions[1])
    }

    @Test
    fun `sans la regle des prises on partage la case`() {
        val s = race(listOf(listOf(5), listOf(29)), emptySet(), dice = listOf(4))
        val d = s.then(Action.Roll).done(move(0))
        assertEquals(29, d.state.positions[1][0])
        assertTrue(Rules.victims(s.rolled(4), 9).isEmpty())
    }

    @Test
    fun `sur un ponton ou a un depart personne n'est pris`() {
        val ponton = race(listOf(listOf(4), listOf(28)), setOf(Rule.PRISE, Rule.PONTONS), dice = listOf(4))
        assertEquals(28, ponton.then(Action.Roll).then(move(0)).positions[1][0])
        // L'adversaire attend sur la case de départ du joueur : avec les pontons, on y sort sans le prendre.
        val start = race(listOf(listOf(Track.HOME), listOf(20)), setOf(Rule.SORTIE, Rule.PRISE, Rule.PONTONS), dice = listOf(6))
        assertEquals(20, start.then(Action.Roll).then(move(0)).positions[1][0])
        val open = race(listOf(listOf(Track.HOME), listOf(20)), setOf(Rule.SORTIE, Rule.PRISE), dice = listOf(6))
        assertEquals(Track.HOME, open.then(Action.Roll).then(move(0)).positions[1][0])
        assertFalse(Rules.isSafe(open, 0))
        assertTrue(Rules.isSafe(start, 8))
    }

    @Test
    fun `accoster toutes ses pirogues gagne la course`() {
        val s = race(listOf(listOf(43, Track.FINISH), listOf(0, 0)), emptySet(), dice = listOf(1))
        val d = s.then(Action.Roll).done(move(0))
        assertEquals(listOf(RaceEvent.Moved(0, 0, 43, 44), RaceEvent.Arrived(0, 0), RaceEvent.Won(0)), d.events)
        assertEquals(0, d.state.winner)
        assertEquals(Status.OVER, d.state.status)
        refused(Rules.apply(d.state, Action.Roll), Refusal.GAME_OVER)
    }

    @Test
    fun `une pirogue qui accoste sans finir la course passe la main`() {
        val s = race(listOf(listOf(43, 10), listOf(0, 0)), emptySet(), dice = listOf(1))
        val d = s.then(Action.Roll).done(move(0))
        assertEquals(listOf(RaceEvent.Moved(0, 0, 43, 44), RaceEvent.Arrived(0, 0)), d.events)
        assertNull(d.state.winner)
        assertEquals(1, d.state.turn)
    }

    @Test
    fun `un seul vrai choix quand toutes les pirogues jouables partent de la meme case`() {
        val same = race(listOf(listOf(10, 10), listOf(0, 0)), emptySet()).rolled(3)
        assertEquals(0, Rules.forced(same))
        val two = race(listOf(listOf(10, 20), listOf(0, 0)), emptySet()).rolled(3)
        assertNull(Rules.forced(two))
        assertEquals(listOf(0, 1), Rules.movable(two))
        val none = race(listOf(listOf(Track.HOME), listOf(0)), setOf(Rule.SORTIE)).rolled(3)
        assertNull(Rules.forced(none))
        assertTrue(Rules.movable(race(listOf(listOf(1), listOf(1)), emptySet())).isEmpty())
    }
}
