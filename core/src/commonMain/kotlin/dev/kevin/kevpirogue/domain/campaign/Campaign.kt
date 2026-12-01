package dev.kevin.kevpirogue.domain.campaign

import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.Seat

/** Un défi de la campagne : sa course, et la leçon qu'il apprend s'il en apprend une. */
data class Challenge(
    val number: Int,
    val config: RaceConfig,
    val lesson: Lesson? = null,
)

/**
 * La campagne : 60 défis en 6 étapes de 10, sur le fleuve. Chaque étape ajoute une règle, annoncée à
 * l'avance et apprise par un défi-tutoriel d'un seul geste guidé ; les adversaires se durcissent d'étape
 * en étape. Les graines sont figées (choisies par `outils/ChoisirGraines` pour suivre la courbe de
 * difficulté) et chaque défi est vérifié gagnable dans les tests. Après le 60e, des défis sans fin.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE
    const val MAX_OPPONENTS = 3

    fun challenge(number: Int): Challenge {
        require(number >= 1) { "Les défis commencent à 1" }
        val lesson = Lesson.at(number)
        return Challenge(number, config(number, seed(number)), lesson)
    }

    /** La course du défi [number] avec la graine [seed] (sert aussi à choisir les graines). */
    fun config(
        number: Int,
        seed: Long,
    ): RaceConfig {
        val lesson = Lesson.at(number)
        val stage = stage(number)
        val hard = isHard(number) || number > LEVELS
        val opponents = lesson?.opponents ?: opponents(stage, hard, number)
        return RaceConfig(
            seats = listOf<Seat>(Seat.Human()) + opponents.map { Seat.Bot(it) },
            pirogues = lesson?.start?.first()?.size ?: pirogues(stage, hard, opponents.size),
            rules = rulesAt(number),
            seed = seed,
            start = lesson?.start,
        )
    }

    /** Étape (0..5) du défi ; au-delà de la campagne, la dernière. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Défis corsés : le 5e et le 10e de chaque étape (sauf le 5e de la première, qui reste une mise en jambes). */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Les règles en jeu au défi [number] : une de plus à chaque étape à partir de la deuxième. */
    fun rulesAt(number: Int): Set<Rule> = Rule.entries.filter { introducedAt(it) <= number }.toSet()

    /** Le défi qui introduit la règle [rule] (le premier de son étape). */
    fun introducedAt(rule: Rule): Int = (rule.ordinal + 1) * STAGE + 1

    /** Règle qui apparaît exactement au défi [number]. */
    fun newRuleAt(number: Int): Rule? = Rule.entries.firstOrNull { introducedAt(it) == number }

    /** Prochaine règle à venir après le défi [number] (annoncée à l'avance). */
    fun upcoming(number: Int): Rule? = Rule.entries.firstOrNull { introducedAt(it) > number }

    /** Défis qu'il reste à gagner avant le prochain coffre, une fois [won] défis gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] défis gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    fun seed(number: Int): Long =
        if (number <= LEVELS) {
            SEEDS[number - 1]
        } else {
            Verifier.firstWinnable(ENDLESS_SEED + number * ENDLESS_STEP) { config(number, it) }
        }

    /** Les adversaires d'un défi : de Yaya seul au début jusqu'aux trois plus forts à la fin. */
    private fun opponents(
        stage: Int,
        hard: Boolean,
        number: Int,
    ): List<Opponent> {
        val second = number % STAGE > STAGE / 2 || number % STAGE == 0
        val line = LINEUPS[stage]
        return when {
            hard -> line.hard
            second -> line.second
            else -> line.first
        }
    }

    /** Les adversaires d'une étape : première moitié, seconde moitié, défis corsés. */
    private class Lineup(
        val first: List<Opponent>,
        val second: List<Opponent>,
        val hard: List<Opponent>,
    )

    private val LINEUPS: List<Lineup> =
        listOf(
            Lineup(listOf(Opponent.YAYA), listOf(Opponent.YAYA), listOf(Opponent.YAYA, Opponent.YAYA)),
            Lineup(listOf(Opponent.YAYA), listOf(Opponent.FATOU), listOf(Opponent.YAYA, Opponent.FATOU)),
            Lineup(listOf(Opponent.FATOU), listOf(Opponent.FATOU), listOf(Opponent.FATOU, Opponent.FATOU)),
            Lineup(listOf(Opponent.FATOU), listOf(Opponent.SEKOU), listOf(Opponent.FATOU, Opponent.SEKOU)),
            Lineup(
                listOf(Opponent.SEKOU, Opponent.FATOU),
                listOf(Opponent.SEKOU, Opponent.FATOU),
                listOf(Opponent.YAYA, Opponent.FATOU, Opponent.SEKOU),
            ),
            Lineup(listOf(Opponent.ADJOA), listOf(Opponent.SEKOU, Opponent.ADJOA), listOf(Opponent.FATOU, Opponent.SEKOU, Opponent.ADJOA)),
        )

    /** Pirogues par camp : deux au début, quatre pour les duels de la dernière étape. */
    private fun pirogues(
        stage: Int,
        hard: Boolean,
        opponents: Int,
    ): Int =
        when {
            stage < 3 -> 2
            stage == STAGES - 1 && opponents == 1 -> 4
            hard || opponents > 2 -> 2
            else -> 3
        }

    private const val ENDLESS_SEED = 900_000L
    private const val ENDLESS_STEP = 97L

    /** Graines retenues par `outils/ChoisirGraines` (une par défi). */
    private val SEEDS: LongArray =
        longArrayOf(
            1002,
            2002,
            3005,
            4000,
            5000,
            6001,
            7001,
            8000,
            9000,
            10001,
            11018,
            12000,
            13002,
            14004,
            15000,
            16001,
            17008,
            18009,
            19028,
            20001,
            21001,
            22003,
            23005,
            24000,
            25001,
            26000,
            27003,
            28003,
            29009,
            30002,
            31009,
            32001,
            33000,
            34002,
            35003,
            36002,
            37000,
            38000,
            39000,
            40000,
            41153,
            42002,
            43003,
            44000,
            45006,
            46000,
            47012,
            48001,
            49000,
            50006,
            51007,
            52000,
            53004,
            54002,
            55003,
            56000,
            57000,
            58000,
            59013,
            60002,
        )
}
