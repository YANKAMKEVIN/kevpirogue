package dev.kevin.kevpirogue.domain.model

import dev.kevin.kevpirogue.domain.rules.Dice
import dev.kevin.kevpirogue.domain.session.SavedRun

/** Réglages du joueur. Volumes dans 0..1. */
data class GameSettings(
    val music: Double = 0.45,
    val sfx: Double = 0.8,
    val haptics: Boolean = true,
)

/** La course du jour : partie en cours et série de jours gagnés d'affilée. */
data class DailyProgress(
    /** Jour (depuis 1970) de la partie en cours, si [run] existe. */
    val runDay: Long = 0,
    val run: SavedRun? = null,
    /** Dernier jour gagné, ou -1. */
    val lastWin: Long = -1,
    val streak: Int = 0,
    val bestStreak: Int = 0,
)

/**
 * Une course libre telle que le joueur l'a réglée : adversaires (1 à 3 seul, 0 à 2 à deux sur le même
 * écran) et nombre de pirogues par camp (2 pour une course courte, 4 pour la grande course).
 */
data class RaceSetup(
    val opponents: List<Opponent> = listOf(Opponent.YAYA),
    /** Deux joueurs humains se passent le téléphone. */
    val duo: Boolean = false,
    val pirogues: Int = SHORT,
) {
    val players: Int get() = opponents.size + if (duo) 2 else 1

    companion object {
        const val SHORT = 2
        const val LONG = 4
        val DUO = RaceSetup(opponents = emptyList(), duo = true)
    }
}

/** Une course libre en cours : son réglage, sa graine et les gestes joués. */
data class SavedRace(
    val setup: RaceSetup,
    val seed: Long,
    val run: SavedRun,
)

/**
 * Progression du joueur. [level] est le prochain défi à jouer (1 au départ), [stars] les étoiles des
 * défis gagnés dans l'ordre, [run] la partie en cours sur [level].
 */
data class Progress(
    val level: Int = 1,
    val stars: List<Int> = emptyList(),
    val run: SavedRun? = null,
    val daily: DailyProgress = DailyProgress(),
    /** Course libre en cours (seul ou à deux). */
    val race: SavedRace? = null,
    /** Derniers réglages de course libre, seul et à deux. */
    val solo: RaceSetup = RaceSetup(),
    val duo: RaceSetup = RaceSetup.DUO,
    /** Motif de coque choisi (0 = uni ; les autres s'ouvrent avec les coffres). */
    val hull: Int = 0,
    /** Courses libres gagnées et jouées (contre des adversaires). */
    val raceWins: Int = 0,
    val racePlayed: Int = 0,
    /** Combien de fois chaque face du dé est sortie dans les courses terminées (1 à 6). */
    val faces: List<Long> = List(Dice.FACES) { 0L },
    val settings: GameSettings = GameSettings(),
    /** Nombre d'écritures : sert à vérifier qu'une sauvegarde plus récente n'est pas écrasée. */
    val writes: Long = 0,
) {
    val won: Int get() = level - 1

    val totalStars: Int get() = stars.sum()
}
