package dev.kevin.kevpirogue.game

import dev.kevin.kevpirogue.domain.ai.Advice
import dev.kevin.kevpirogue.domain.ai.MoveInfo
import dev.kevin.kevpirogue.domain.campaign.Lesson
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.model.RaceState
import dev.kevin.kevpirogue.domain.model.Refusal
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.session.RollRecord
import dev.kevin.kevpirogue.domain.session.Tip
import dev.kevin.kevpirogue.scene.CueKind

/** Ce qu'on joue : un défi de la campagne, la course du jour, ou une course libre (seul ou à deux). */
sealed interface GameMode {
    data class Challenge(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode

    data class Free(
        val setup: RaceSetup,
        val seed: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    /** Le journal des dés : tirages de la course, statistiques, graine. */
    data object Journal : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Défis restants avant le prochain coffre (campagne seulement). */
        val toChest: Int,
        /** Étape dont le coffre vient de s'ouvrir (avec un nouveau motif de coque), ou -1. */
        val chest: Int,
        /** Règle qui arrive au défi suivant. */
        val unlocks: Rule?,
        /** Série de jours après la course du jour, ou 0. */
        val streak: Int,
        /** À deux : le joueur humain (0 ou 1) qui gagne ; sinon 0. */
        val human: Int,
        val rolls: Int,
        val hints: Int,
        /** Pirogues du joueur prises, et pirogues adverses qu'il a prises. */
        val lost: Int,
        val taken: Int,
        val seed: Long,
        val fingerprint: String,
    ) : Overlay

    data class Lost(
        /** L'adversaire qui gagne. */
        val winner: Opponent,
        val tip: Tip,
        val seed: Long,
        val fingerprint: String,
    ) : Overlay
}

/** Ce que la main fantôme montre pendant un tutoriel. */
sealed interface Pointer {
    data object AtDie : Pointer

    data class AtPirogue(
        val seat: Int,
        val pirogue: Int,
    ) : Pointer
}

/** Un geste refusé : l'écran dit pourquoi, la pirogue tremble. */
data class Refused(
    val reason: Refusal,
    val pirogue: Int?,
    /** Change à chaque refus, pour rejouer l'effet. */
    val stamp: Int,
)

data class GameUiState(
    val mode: GameMode,
    val race: RaceState,
    /** C'est à un joueur humain d'agir (lancer ou choisir). */
    val myTurn: Boolean = false,
    /** Le joueur peut lancer le dé. */
    val canRoll: Boolean = false,
    /** Les coups entre lesquels le joueur doit choisir (vide s'il n'y a pas de choix à faire). */
    val choices: List<MoveInfo> = emptyList(),
    /** Place de l'adversaire qui réfléchit, ou `null`. */
    val thinking: Int? = null,
    val hint: Advice? = null,
    val refused: Refused? = null,
    val lesson: Lesson? = null,
    val pointer: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine règle de la campagne, annoncée sous le plateau. */
    val upcoming: Rule? = null,
    val seed: Long = 0,
    val fingerprint: String = "",
    /** Le journal des dés de la course. */
    val rolls: List<RollRecord> = emptyList(),
)

sealed interface GameEvent {
    data object DieTapped : GameEvent

    data class PirogueTapped(
        val seat: Int,
        val pirogue: Int,
    ) : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object JournalClicked : GameEvent

    data object JournalClosed : GameEvent

    /** Gérés par l'écran (navigation) : défi suivant ou nouvelle course, et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations de la course (fournis par l'appli, muets en test). */
interface RaceFeedback {
    fun cue(
        kind: CueKind,
        step: Int,
    )

    fun refused()

    fun hint()

    fun turn()

    fun win()

    fun lose()

    object Silent : RaceFeedback {
        override fun cue(
            kind: CueKind,
            step: Int,
        ) = Unit

        override fun refused() = Unit

        override fun hint() = Unit

        override fun turn() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}
