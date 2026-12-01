package dev.kevin.kevpirogue.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Rule
import dev.kevin.kevpirogue.domain.model.Seat
import dev.kevin.kevpirogue.domain.rules.Track
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.camp_etoile
import dev.kevin.kevpirogue.resources.camp_losange
import dev.kevin.kevpirogue.resources.camp_lune
import dev.kevin.kevpirogue.resources.camp_poisson
import dev.kevin.kevpirogue.resources.opponent_adjoa
import dev.kevin.kevpirogue.resources.opponent_adjoa_text
import dev.kevin.kevpirogue.resources.opponent_fatou
import dev.kevin.kevpirogue.resources.opponent_fatou_text
import dev.kevin.kevpirogue.resources.opponent_sekou
import dev.kevin.kevpirogue.resources.opponent_sekou_text
import dev.kevin.kevpirogue.resources.opponent_yaya
import dev.kevin.kevpirogue.resources.opponent_yaya_text
import dev.kevin.kevpirogue.resources.player_name
import dev.kevin.kevpirogue.resources.rule_pontons
import dev.kevin.kevpirogue.resources.rule_pontons_text
import dev.kevin.kevpirogue.resources.rule_prise
import dev.kevin.kevpirogue.resources.rule_prise_text
import dev.kevin.kevpirogue.resources.rule_relance
import dev.kevin.kevpirogue.resources.rule_relance_text
import dev.kevin.kevpirogue.resources.rule_sortie
import dev.kevin.kevpirogue.resources.rule_sortie_text
import dev.kevin.kevpirogue.resources.stage_0
import dev.kevin.kevpirogue.resources.stage_1
import dev.kevin.kevpirogue.resources.stage_2
import dev.kevin.kevpirogue.resources.stage_3
import dev.kevin.kevpirogue.resources.stage_4
import dev.kevin.kevpirogue.resources.stage_5
import dev.kevin.kevpirogue.resources.where_channel
import dev.kevin.kevpirogue.resources.where_finish
import dev.kevin.kevpirogue.resources.where_home
import dev.kevin.kevpirogue.resources.where_loop
import dev.kevin.kevpirogue.resources.win_title_0
import dev.kevin.kevpirogue.resources.win_title_1
import dev.kevin.kevpirogue.resources.win_title_2
import dev.kevin.kevpirogue.resources.win_title_3
import dev.kevin.kevpirogue.resources.win_title_4
import dev.kevin.kevpirogue.resources.win_title_5
import dev.kevin.kevpirogue.resources.win_title_6
import dev.kevin.kevpirogue.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Nom d'un camp, d'après son emblème (la couleur n'est jamais seule : emblème à l'écran, nom à l'oral). */
val Camp.label: StringResource
    get() =
        when (this) {
            Camp.ETOILE -> Res.string.camp_etoile
            Camp.LUNE -> Res.string.camp_lune
            Camp.POISSON -> Res.string.camp_poisson
            Camp.LOSANGE -> Res.string.camp_losange
        }

val Opponent.label: StringResource
    get() =
        when (this) {
            Opponent.YAYA -> Res.string.opponent_yaya
            Opponent.FATOU -> Res.string.opponent_fatou
            Opponent.SEKOU -> Res.string.opponent_sekou
            Opponent.ADJOA -> Res.string.opponent_adjoa
        }

/** Sa façon de jouer, en une phrase. */
val Opponent.blurb: StringResource
    get() =
        when (this) {
            Opponent.YAYA -> Res.string.opponent_yaya_text
            Opponent.FATOU -> Res.string.opponent_fatou_text
            Opponent.SEKOU -> Res.string.opponent_sekou_text
            Opponent.ADJOA -> Res.string.opponent_adjoa_text
        }

/** Nom de la personne d'une place : l'adversaire, ou « Joueur 1 / 2 ». */
@Composable
fun seatName(seat: Seat): String =
    when (seat) {
        is Seat.Bot -> stringResource(seat.opponent.label)
        is Seat.Human -> stringResource(Res.string.player_name, seat.index + 1)
    }

val Rule.label: StringResource
    get() =
        when (this) {
            Rule.SORTIE -> Res.string.rule_sortie
            Rule.PRISE -> Res.string.rule_prise
            Rule.PONTONS -> Res.string.rule_pontons
            Rule.RELANCE -> Res.string.rule_relance
        }

/** La règle expliquée en une phrase. */
val Rule.text: StringResource
    get() =
        when (this) {
            Rule.SORTIE -> Res.string.rule_sortie_text
            Rule.PRISE -> Res.string.rule_prise_text
            Rule.PONTONS -> Res.string.rule_pontons_text
            Rule.RELANCE -> Res.string.rule_relance_text
        }

/** Où se trouve une pirogue, dit au lecteur d'écran : au village, case n, dans la remontée, arrivée. */
@Composable
fun whereText(pos: Int): String =
    when {
        pos == Track.HOME -> stringResource(Res.string.where_home)
        pos == Track.FINISH -> stringResource(Res.string.where_finish)
        Track.inChannel(pos) -> stringResource(Res.string.where_channel, Track.remaining(pos))
        else -> stringResource(Res.string.where_loop, pos + 1)
    }

/** Nom d'une étape de la campagne. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Titres de victoire : ils tournent d'une course à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }
