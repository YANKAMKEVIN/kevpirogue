package dev.kevin.kevpirogue.domain.rules

import dev.kevin.kit.random.Mulberry32
import dev.kevin.kit.save.fnv1a

/**
 * Le dé vérifiable. Le tirage n° k d'une course est le k-ième nombre du générateur Mulberry32 de sa
 * graine, ramené à 1..6 : il ne dépend ni des coups joués ni de qui lance. Avec la graine affichée en
 * fin de partie, n'importe qui peut refaire la suite des dés et vérifier qu'elle n'a pas été arrangée.
 */
object Dice {
    const val FACES = 6

    /** Face du tirage n° [index] (à partir de 0) pour la graine [seed]. */
    fun face(
        seed: Long,
        index: Int,
    ): Int {
        // Mulberry32 avance son état d'un pas fixe à chaque tirage : on saute directement au bon rang.
        val state = seed.toInt() + index * STEP
        val draw = Mulberry32(state.toLong()).next()
        return (draw * FACES).toInt() + 1
    }

    /** Les [count] premiers tirages de la graine [seed]. */
    fun faces(
        seed: Long,
        count: Int,
    ): List<Int> = List(count) { face(seed, it) }

    /** Empreinte des [count] premiers tirages : deux courses de même empreinte ont les mêmes dés. */
    fun fingerprint(
        seed: Long,
        count: Int = PRINT_LENGTH,
    ): String = fnv1a(faces(seed, count).joinToString(""))

    /** Combien de fois chaque face (1 à 6) sort dans [faces]. */
    fun counts(faces: List<Int>): List<Int> = (1..FACES).map { f -> faces.count { it == f } }

    /** Première graine à partir de [from] dont les premiers tirages sont exactement [wanted]. */
    fun seedStartingWith(
        wanted: List<Int>,
        from: Long = 1,
    ): Long {
        var seed = from
        while (faces(seed, wanted.size) != wanted) seed++
        return seed
    }

    private const val STEP = 0x6d2b79f5
    private const val PRINT_LENGTH = 64
}
