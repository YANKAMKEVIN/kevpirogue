package dev.kevin.kevpirogue.domain.campaign

import dev.kevin.kevpirogue.domain.rules.Dice

/**
 * La courbe de difficulté de la campagne. Une course se gagne toujours en jouant bien (le conseiller la
 * gagne) ; sa difficulté se mesure à la part de victoires d'un joueur naïf qui pagaie au hasard. Elle
 * baisse d'étape en étape, et plus encore aux défis corsés (le 5e et le 10e de chaque étape).
 */
object Difficulty {
    /** Part de victoires naïves visée au défi [number] : de [band].first à [band].second. */
    fun band(number: Int): Pair<Double, Double> {
        val stage = Campaign.stage(number)
        val hard = Campaign.isHard(number)
        val high = (TOP - stage * STAGE_DROP - if (hard) HARD_DROP else 0.0).coerceAtLeast(FLOOR_HIGH)
        val low = (high - WIDTH).coerceAtLeast(0.0)
        return low to high
    }

    /** La graine [seed] convient-elle au défi [number] ? Gagnable, dans la bande, et (tutoriel) aux bons premiers dés. */
    fun fits(
        number: Int,
        seed: Long,
    ): Boolean {
        val lesson = Lesson.at(number)
        if (lesson != null && Dice.faces(seed, lesson.firstRolls.size) != lesson.firstRolls) return false
        val config = Campaign.config(number, seed)
        if (!Verifier.humanWins(config)) return false
        if (lesson != null) return true
        val (low, high) = band(number)
        return Verifier.naiveRate(config) in low..high
    }

    private const val TOP = 1.0
    private const val STAGE_DROP = 0.1
    private const val HARD_DROP = 0.2
    private const val WIDTH = 0.45
    private const val FLOOR_HIGH = 0.3
}
