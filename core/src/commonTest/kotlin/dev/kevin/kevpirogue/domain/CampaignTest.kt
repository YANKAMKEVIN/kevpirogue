package dev.kevin.kevpirogue.domain

import dev.kevin.kevpirogue.domain.campaign.Campaign
import dev.kevin.kevpirogue.domain.campaign.Daily
import dev.kevin.kevpirogue.domain.campaign.Difficulty
import dev.kevin.kevpirogue.domain.campaign.FreeRace
import dev.kevin.kevpirogue.domain.campaign.Lesson
import dev.kevin.kevpirogue.domain.campaign.Verifier
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.Seat
import dev.kevin.kevpirogue.domain.rules.Dice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    @Test
    fun `chacun des soixante defis se gagne et suit la courbe de difficulte`() {
        for (n in 1..Campaign.LEVELS) {
            val challenge = Campaign.challenge(n)
            assertTrue(Verifier.humanWins(challenge.config), "défi $n")
            assertTrue(Difficulty.fits(n, challenge.config.seed), "défi $n hors de sa bande")
        }
    }

    @Test
    fun `la difficulte baisse d'etape en etape et aux defis corses`() {
        assertEquals(0.55, Difficulty.band(1).first, 1e-9)
        assertEquals(1.0, Difficulty.band(1).second, 1e-9)
        assertTrue(Difficulty.band(15).second < Difficulty.band(14).second)
        assertTrue(Difficulty.band(21).second < Difficulty.band(11).second)
        assertEquals(0.3, Difficulty.band(60).second, 1e-9)
        assertEquals(0.0, Difficulty.band(60).first, 1e-9)
        // Un tutoriel exige ses premiers dés.
        assertFalse(Difficulty.fits(1, Dice.seedStartingWith(listOf(4))))
    }

    @Test
    fun `les tutoriels partent de leur course arrangee`() {
        for (lesson in Lesson.entries) {
            val c = Campaign.challenge(lesson.number)
            assertEquals(lesson, c.lesson)
            assertEquals(lesson.start, c.config.start)
            assertEquals(lesson.firstRolls, Dice.faces(c.config.seed, lesson.firstRolls.size))
            assertEquals(lesson.opponents.map { Seat.Bot(it) }, c.config.seats.drop(1))
        }
        assertNull(Lesson.at(4))
        assertNull(Campaign.challenge(4).lesson)
    }

    @Test
    fun `une regle de plus a chaque etape - annoncee a l'avance`() {
        assertEquals(emptySet(), Campaign.rulesAt(10))
        assertEquals(setOf(Rule.SORTIE), Campaign.rulesAt(11))
        assertEquals(Rule.entries.toSet(), Campaign.rulesAt(60))
        assertEquals(listOf(11, 21, 31, 41), Rule.entries.map { Campaign.introducedAt(it) })
        assertEquals(Rule.PRISE, Campaign.newRuleAt(21))
        assertNull(Campaign.newRuleAt(22))
        assertEquals(Rule.SORTIE, Campaign.upcoming(1))
        assertEquals(Rule.RELANCE, Campaign.upcoming(40))
        assertNull(Campaign.upcoming(41))
        for (rule in Rule.entries) assertTrue(Lesson.entries.any { it.number == Campaign.introducedAt(rule) })
    }

    @Test
    fun `etapes - defis corses et coffres`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(200))
        assertEquals(listOf(10, 15, 20), (1..20).filter { Campaign.isHard(it) })
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(10, Campaign.toNextChest(10))
        assertEquals(0, Campaign.chests(9))
        assertEquals(1, Campaign.chests(10))
        assertEquals(Campaign.STAGES, Campaign.chests(500))
        assertFailsWith<IllegalArgumentException> { Campaign.challenge(0) }
    }

    @Test
    fun `les adversaires se durcissent et restent au plus trois`() {
        val strongest =
            (1..Campaign.LEVELS).map { n ->
                Campaign
                    .challenge(n)
                    .config.seats
                    .filterIsInstance<Seat.Bot>()
            }
        assertTrue(strongest.all { it.size in 1..Campaign.MAX_OPPONENTS })
        assertEquals(listOf(Seat.Bot(Opponent.YAYA)), strongest[3])
        assertTrue(strongest[Campaign.LEVELS - 2].any { it.opponent == Opponent.ADJOA })
        assertEquals(4, Campaign.challenge(52).config.pirogues)
        assertEquals(3, Campaign.challenge(32).config.pirogues)
        assertEquals(2, Campaign.challenge(45).config.pirogues)
        assertEquals(2, Campaign.challenge(55).config.pirogues)
        assertEquals(2, Campaign.challenge(12).config.pirogues)
        assertEquals(
            2,
            Campaign
                .challenge(42)
                .config.seats.size - 1,
        )
    }

    @Test
    fun `apres la campagne viennent des defis sans fin gagnables`() {
        val endless = Campaign.challenge(Campaign.LEVELS + 1)
        assertTrue(Verifier.humanWins(endless.config))
        assertEquals(Rule.entries.toSet(), endless.config.rules)
        assertEquals(3, endless.config.seats.size - 1)
        assertEquals(Campaign.seed(Campaign.LEVELS + 1), endless.config.seed)
    }

    @Test
    fun `la course du jour est la meme pour tous et se gagne`() {
        val today = Daily.config(20_000)
        assertEquals(today, Daily.config(20_000))
        assertTrue(Verifier.humanWins(today))
        assertEquals(Daily.PIROGUES, today.pirogues)
        assertEquals(Rule.entries.toSet(), today.rules)
        for (day in listOf(-4L, 0L, 1L, 2L)) {
            val o = Daily.opponents(day)
            assertEquals(3, o.size)
            assertEquals(o.distinct(), o)
            assertEquals(Opponent.ADJOA, o.last())
        }
        assertTrue(Daily.opponents(0) != Daily.opponents(1))
    }

    @Test
    fun `la serie du jour avance - tient ou retombe`() {
        assertEquals(4, Daily.nextStreak(10, 10, 4))
        assertEquals(5, Daily.nextStreak(11, 10, 4))
        assertEquals(1, Daily.nextStreak(13, 10, 4))
        assertEquals(4, Daily.liveStreak(11, 10, 4))
        assertEquals(0, Daily.liveStreak(12, 10, 4))
    }

    @Test
    fun `le verificateur trouve une graine gagnable ou rend celle de depart`() {
        val build = { seed: Long -> Daily.config(1).copy(seed = seed) }
        val seed = Verifier.firstWinnable(77, build = build)
        assertTrue(seed >= 77)
        assertTrue(Verifier.humanWins(build(seed)))
        assertEquals(77L, Verifier.firstWinnable(77, tries = 0, build = build))
        val rate = Verifier.naiveRate(Campaign.challenge(9).config, tries = 4)
        assertTrue(rate in 0.0..1.0)
    }

    @Test
    fun `la course libre place les humains d'abord et garde ses limites`() {
        val duo = FreeRace.config(RaceSetup(listOf(Opponent.SEKOU), duo = true, pirogues = 4), 9)
        assertEquals(listOf(Seat.Human(0), Seat.Human(1), Seat.Bot(Opponent.SEKOU)), duo.seats)
        assertEquals(4, duo.pirogues)
        assertEquals(9L, duo.seed)
        val clean =
            FreeRace.normalize(
                RaceSetup(listOf(Opponent.ADJOA, Opponent.YAYA, Opponent.YAYA, Opponent.SEKOU, Opponent.FATOU), pirogues = 3),
            )
        assertEquals(listOf(Opponent.YAYA, Opponent.FATOU, Opponent.SEKOU), clean.opponents)
        assertEquals(RaceSetup.SHORT, clean.pirogues)
        assertEquals(listOf(Opponent.YAYA), FreeRace.normalize(RaceSetup(emptyList())).opponents)
        assertEquals(emptyList(), FreeRace.normalize(RaceSetup.DUO).opponents)
        assertEquals(2, RaceSetup.DUO.players)
    }

    @Test
    fun `ajouter ou retirer un adversaire reste dans les limites`() {
        val solo = RaceSetup(listOf(Opponent.YAYA))
        assertEquals(solo, FreeRace.toggle(solo, Opponent.YAYA))
        val two = FreeRace.toggle(solo, Opponent.ADJOA)
        assertEquals(listOf(Opponent.YAYA, Opponent.ADJOA), two.opponents)
        val three = FreeRace.toggle(two, Opponent.FATOU)
        assertEquals(three, FreeRace.toggle(three, Opponent.SEKOU))
        assertEquals(listOf(Opponent.FATOU, Opponent.ADJOA), FreeRace.toggle(three, Opponent.YAYA).opponents)
        val duo = FreeRace.toggle(FreeRace.toggle(RaceSetup.DUO, Opponent.YAYA), Opponent.SEKOU)
        assertEquals(duo, FreeRace.toggle(duo, Opponent.ADJOA))
        assertEquals(listOf(Opponent.SEKOU), FreeRace.toggle(duo, Opponent.YAYA).opponents)
    }

    @Test
    fun `graines libres et motifs de coque`() {
        assertEquals(123L, FreeRace.freshSeed(123))
        assertTrue(FreeRace.freshSeed(-5_000_000_123) >= 0)
        assertEquals(1, FreeRace.hullsOpen(0))
        assertEquals(2, FreeRace.hullsOpen(10))
        assertEquals(FreeRace.HULLS, FreeRace.hullsOpen(10_000))
    }
}
