package dev.kevin.kevpirogue.domain.model

/**
 * Les quatre camps de la course. Chacun a sa couleur de coque ET son emblème peint à la proue
 * (jamais la couleur seule) ; le camp `n` part de la case `n × 10` du fleuve.
 */
enum class Camp { ETOILE, LUNE, POISSON, LOSANGE }

/** Les règles que la campagne introduit une à une (la base : avancer du dé, accoster au chiffre exact). */
enum class Rule {
    /** Il faut un 6 pour mettre une pirogue à l'eau. */
    SORTIE,

    /** Tomber sur une pirogue adverse la renvoie à son village. */
    PRISE,

    /** Sur un ponton, personne ne peut être pris. */
    PONTONS,

    /** Un 6 fait relancer ; trois 6 de suite font passer la main. */
    RELANCE,
}

/** Les quatre adversaires, du plus tendre au plus redoutable. */
enum class Opponent {
    /** Yaya, le petit pagayeur : il pagaie au petit bonheur. */
    YAYA,

    /** Fatou la pressée : toujours la pirogue de tête. */
    FATOU,

    /** Tonton Sékou, le prudent : il prend quand il peut, sinon il se met à l'abri. */
    SEKOU,

    /** Mami Adjoa, la doyenne : elle pèse chaque coup, danger compris. */
    ADJOA,
}

/** Qui tient une place : un joueur humain (0 ou 1, à deux sur le même écran) ou un adversaire. */
sealed interface Seat {
    data class Human(
        val index: Int = 0,
    ) : Seat

    data class Bot(
        val opponent: Opponent,
    ) : Seat
}

/**
 * Une course entièrement déterminée : les places (la place 0 en bas de l'écran), le nombre de pirogues
 * par camp, les règles, la graine du dé et, pour les défis, les positions de départ imposées.
 */
data class RaceConfig(
    val seats: List<Seat>,
    val pirogues: Int,
    val rules: Set<Rule>,
    val seed: Long,
    /** Positions de départ, place par place (voir [dev.kevin.kevpirogue.domain.rules.Track]) ; `null` : au village. */
    val start: List<List<Int>>? = null,
) {
    val players: Int get() = seats.size

    /** Camp de chaque place : à deux, les camps se font face. */
    val camps: List<Camp>
        get() =
            when (players) {
                2 -> listOf(Camp.ETOILE, Camp.POISSON)
                3 -> listOf(Camp.ETOILE, Camp.LUNE, Camp.POISSON)
                else -> Camp.entries.take(players)
            }

    companion object {
        const val MIN_PLAYERS = 2
        const val MAX_PLAYERS = 4
        const val MAX_PIROGUES = 4
    }
}

enum class Status { PLAYING, OVER }

/**
 * L'état d'une course : la position de chaque pirogue (place par place), la place qui joue, le dé en
 * attente d'être joué ([roll], `null` s'il faut lancer), le nombre de dés déjà lancés (le rang du
 * prochain tirage), les 6 d'affilée et le vainqueur.
 */
data class RaceState(
    val config: RaceConfig,
    val positions: List<List<Int>>,
    val turn: Int = 0,
    val roll: Int? = null,
    val rolls: Int = 0,
    val sixes: Int = 0,
    val winner: Int? = null,
) {
    val status: Status get() = if (winner == null) Status.PLAYING else Status.OVER

    fun camp(seat: Int): Camp = config.camps[seat]

    fun positionsOf(seat: Int): List<Int> = positions[seat]
}
