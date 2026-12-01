package dev.kevin.kevpirogue.domain.model

/** Un geste de joueur : lancer le dé, ou faire avancer une pirogue du chiffre sorti. */
sealed interface Action {
    data object Roll : Action

    data class Move(
        val pirogue: Int,
    ) : Action
}

/** Ce qui s'est passé pendant un geste, dans l'ordre (l'écran l'anime tel quel). */
sealed interface RaceEvent {
    /** La place [seat] a lancé le dé : c'était le tirage n° [index] de la course. */
    data class Rolled(
        val seat: Int,
        val face: Int,
        val index: Int,
    ) : RaceEvent

    /** Aucune pirogue ne peut jouer ce chiffre : la main passe (ou relance après un 6). */
    data class NoMove(
        val seat: Int,
        val face: Int,
    ) : RaceEvent

    /** Troisième 6 d'affilée : la main passe sans jouer. */
    data class ThirdSix(
        val seat: Int,
    ) : RaceEvent

    data class Moved(
        val seat: Int,
        val pirogue: Int,
        val from: Int,
        val to: Int,
    ) : RaceEvent

    /** La pirogue [pirogue] de la place [seat] est prise et renvoyée à son village (depuis [from]). */
    data class Captured(
        val seat: Int,
        val pirogue: Int,
        val from: Int,
        val by: Int,
    ) : RaceEvent

    data class Arrived(
        val seat: Int,
        val pirogue: Int,
    ) : RaceEvent

    /** Un 6 avec la relance : la même place relance. */
    data class Again(
        val seat: Int,
    ) : RaceEvent

    data class Won(
        val seat: Int,
    ) : RaceEvent
}

/** Pourquoi un geste est refusé (l'écran le dit au joueur). */
enum class Refusal {
    /** Le dé est déjà lancé : il faut choisir une pirogue. */
    ALREADY_ROLLED,

    /** Il faut d'abord lancer le dé. */
    ROLL_FIRST,

    /** Cette pirogue est encore au village : il faut un 6 pour la sortir. */
    NEEDS_SIX,

    /** Dans la remontée, il faut le chiffre exact pour accoster. */
    OVERSHOOT,

    /** Cette pirogue est déjà arrivée. */
    ARRIVED,

    /** Pas de pirogue à ce numéro. */
    NO_SUCH,

    NOT_YOUR_TURN,

    GAME_OVER,
}

sealed interface Outcome {
    data class Done(
        val state: RaceState,
        val events: List<RaceEvent>,
    ) : Outcome

    data class Refused(
        val reason: Refusal,
    ) : Outcome
}
