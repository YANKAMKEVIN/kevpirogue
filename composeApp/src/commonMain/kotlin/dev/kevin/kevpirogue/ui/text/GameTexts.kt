package dev.kevin.kevpirogue.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevpirogue.domain.ai.Advice
import dev.kevin.kevpirogue.domain.ai.Reason
import dev.kevin.kevpirogue.domain.campaign.Lesson
import dev.kevin.kevpirogue.domain.model.Refusal
import dev.kevin.kevpirogue.domain.session.Tip
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.hint_advance
import dev.kevin.kevpirogue.resources.hint_arrive
import dev.kevin.kevpirogue.resources.hint_capture
import dev.kevin.kevpirogue.resources.hint_channel
import dev.kevin.kevpirogue.resources.hint_escape
import dev.kevin.kevpirogue.resources.hint_launch
import dev.kevin.kevpirogue.resources.hint_only
import dev.kevin.kevpirogue.resources.hint_roll
import dev.kevin.kevpirogue.resources.hint_safe
import dev.kevin.kevpirogue.resources.hint_shelter
import dev.kevin.kevpirogue.resources.lesson_again
import dev.kevin.kevpirogue.resources.lesson_capture
import dev.kevin.kevpirogue.resources.lesson_choose
import dev.kevin.kevpirogue.resources.lesson_exact
import dev.kevin.kevpirogue.resources.lesson_launch
import dev.kevin.kevpirogue.resources.lesson_roll
import dev.kevin.kevpirogue.resources.lesson_shelter
import dev.kevin.kevpirogue.resources.refused_already_rolled
import dev.kevin.kevpirogue.resources.refused_arrived
import dev.kevin.kevpirogue.resources.refused_game_over
import dev.kevin.kevpirogue.resources.refused_needs_six
import dev.kevin.kevpirogue.resources.refused_no_such
import dev.kevin.kevpirogue.resources.refused_not_your_turn
import dev.kevin.kevpirogue.resources.refused_overshoot
import dev.kevin.kevpirogue.resources.refused_roll_first
import dev.kevin.kevpirogue.resources.tip_capture
import dev.kevin.kevpirogue.resources.tip_exact
import dev.kevin.kevpirogue.resources.tip_launch
import dev.kevin.kevpirogue.resources.tip_pace
import dev.kevin.kevpirogue.resources.tip_shelter
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** La consigne d'un tutoriel : un seul geste, une seule règle. */
val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.ROLL -> Res.string.lesson_roll
            Lesson.CHOOSE -> Res.string.lesson_choose
            Lesson.EXACT -> Res.string.lesson_exact
            Lesson.LAUNCH -> Res.string.lesson_launch
            Lesson.CAPTURE -> Res.string.lesson_capture
            Lesson.SHELTER -> Res.string.lesson_shelter
            Lesson.AGAIN -> Res.string.lesson_again
        }

/** Pourquoi un geste est refusé, dit simplement. */
val Refusal.text: StringResource
    get() =
        when (this) {
            Refusal.ALREADY_ROLLED -> Res.string.refused_already_rolled
            Refusal.ROLL_FIRST -> Res.string.refused_roll_first
            Refusal.NEEDS_SIX -> Res.string.refused_needs_six
            Refusal.OVERSHOOT -> Res.string.refused_overshoot
            Refusal.ARRIVED -> Res.string.refused_arrived
            Refusal.NO_SUCH -> Res.string.refused_no_such
            Refusal.NOT_YOUR_TURN -> Res.string.refused_not_your_turn
            Refusal.GAME_OVER -> Res.string.refused_game_over
        }

/** L'indice dit le coup ET pourquoi (la pirogue conseillée brille sur le fleuve) ; le joueur fait le geste lui-même. */
@Composable
fun adviceText(advice: Advice): String =
    when (advice.reason) {
        Reason.ROLL -> stringResource(Res.string.hint_roll)
        Reason.ONLY -> stringResource(Res.string.hint_only)
        Reason.ARRIVE -> stringResource(Res.string.hint_arrive)
        Reason.CAPTURE -> stringResource(Res.string.hint_capture)
        Reason.ESCAPE -> stringResource(Res.string.hint_escape)
        Reason.CHANNEL -> stringResource(Res.string.hint_channel)
        Reason.LAUNCH -> stringResource(Res.string.hint_launch)
        Reason.SHELTER -> stringResource(Res.string.hint_shelter)
        Reason.SAFE -> stringResource(Res.string.hint_safe)
        Reason.ADVANCE -> stringResource(Res.string.hint_advance)
    }

/** La leçon à retenir après une course perdue. */
val Tip.text: StringResource
    get() =
        when (this) {
            Tip.SHELTER -> Res.string.tip_shelter
            Tip.CAPTURE -> Res.string.tip_capture
            Tip.EXACT -> Res.string.tip_exact
            Tip.LAUNCH -> Res.string.tip_launch
            Tip.PACE -> Res.string.tip_pace
        }
