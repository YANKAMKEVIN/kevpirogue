package dev.kevin.kevpirogue.domain.campaign

import dev.kevin.kevpirogue.domain.ai.Advisor
import dev.kevin.kevpirogue.domain.ai.Brains
import dev.kevin.kevpirogue.domain.ai.Tactics
import dev.kevin.kevpirogue.domain.model.Action
import dev.kevin.kevpirogue.domain.model.Outcome
import dev.kevin.kevpirogue.domain.model.RaceConfig
import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.model.Seat
import dev.kevin.kevpirogue.domain.model.Status
import dev.kevin.kevpirogue.domain.rules.Rules
import dev.kevin.kit.random.Mulberry32

/**
 * Joue une course jusqu'au bout, la place humaine tenue par un joueur virtuel. Le dé ne dépendant que
 * de la graine, une course est un casse-tête à information parfaite : si le conseiller la gagne, elle
 * se gagne. Sert à vérifier les défis et à régler la difficulté (part de victoires d'un joueur naïf).
 */
object Verifier {
    /** Un joueur virtuel : le geste qu'il fait dans une position. */
    fun interface Player {
        fun act(state: RaceState): Action
    }

    /** Le conseiller : celui qui gagne chaque défi de la campagne. */
    val WISE = Player { state -> state.roll?.let { Action.Move(Advisor.best(state)?.pirogue ?: 0) } ?: Action.Roll }

    /** Un joueur naïf : il avance une pirogue au hasard (son hasard à lui, tiré de [whim]). */
    fun naive(whim: Long) =
        Player { state ->
            val moves = Tactics.moves(state)
            if (state.roll == null || moves.isEmpty()) {
                Action.Roll
            } else {
                Action.Move(moves[Mulberry32(whim * NAIVE_MIX + state.rolls).nextInt(moves.size)].pirogue)
            }
        }

    /** Vainqueur de la course quand chaque place humaine joue comme [player]. */
    fun winner(
        config: RaceConfig,
        player: Player = WISE,
    ): Int? {
        var state = Rules.initial(config)
        var steps = 0
        while (state.status == Status.PLAYING && steps < MAX_STEPS) {
            val action =
                when (val seat = config.seats[state.turn]) {
                    is Seat.Bot -> Brains.decide(state, seat.opponent)
                    is Seat.Human -> player.act(state)
                }
            state = (Rules.apply(state, action) as Outcome.Done).state
            steps++
        }
        return state.winner
    }

    /** La place humaine (la place 0) gagne-t-elle en jouant comme [player] ? */
    fun humanWins(
        config: RaceConfig,
        player: Player = WISE,
    ): Boolean = winner(config, player) == 0

    /** Part des courses gagnées par un joueur naïf sur [tries] essais : plus elle est basse, plus le défi est corsé. */
    fun naiveRate(
        config: RaceConfig,
        tries: Int = NAIVE_TRIES,
    ): Double = (0 until tries).count { humanWins(config, naive(it.toLong())) } / tries.toDouble()

    /** Première graine à partir de [from] dont la course se gagne en jouant bien (au plus [tries] essais). */
    fun firstWinnable(
        from: Long,
        tries: Int = MAX_TRIES,
        build: (Long) -> RaceConfig,
    ): Long {
        for (i in 0 until tries) {
            if (humanWins(build(from + i))) return from + i
        }
        return from
    }

    private const val MAX_STEPS = 20_000
    private const val MAX_TRIES = 64
    private const val NAIVE_TRIES = 12
    private const val NAIVE_MIX = 7_919L
}
