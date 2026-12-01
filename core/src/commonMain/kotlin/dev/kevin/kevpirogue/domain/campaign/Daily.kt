package dev.kevin.kevpirogue.domain.campaign

import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.Seat

/**
 * La course du jour : la même pour tout le monde (la graine vient du jour), toutes les règles, deux
 * pirogues par camp contre trois adversaires qui changent d'un jour à l'autre. Toujours gagnable :
 * la graine retenue est la première, à partir de celle du jour, que le conseiller gagne.
 */
object Daily {
    const val PIROGUES = 2

    fun config(day: Long): RaceConfig {
        val seed = Verifier.firstWinnable(DAY_SEED + day * DAY_STEP) { build(day, it) }
        return build(day, seed)
    }

    /** Les adversaires du jour : Mami Adjoa toujours, et deux autres qui tournent. */
    fun opponents(day: Long): List<Opponent> {
        val others = listOf(Opponent.YAYA, Opponent.FATOU, Opponent.SEKOU)
        val skip = (day % others.size).toInt().let { if (it < 0) it + others.size else it }
        return others.filterIndexed { i, _ -> i != skip } + Opponent.ADJOA
    }

    private fun build(
        day: Long,
        seed: Long,
    ) = RaceConfig(listOf<Seat>(Seat.Human()) + opponents(day).map { Seat.Bot(it) }, PIROGUES, Rule.entries.toSet(), seed)

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
    private const val DAY_STEP = 131L
}
