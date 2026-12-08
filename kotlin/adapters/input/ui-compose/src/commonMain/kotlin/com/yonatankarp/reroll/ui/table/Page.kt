package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * One page of a run as the session gives it: the [lines] told since the last answer, the [choices] in the groups they
 * are drawn under, those that end the adventure early ([endsEarly]), the words for how it ended once it has
 * ([closing]), the party's sheets ([party]), and the title of the scene the story stands in ([title]).
 */
data class Page(
    val lines: List<Line>,
    val choices: List<ChoiceGroup>,
    val endsEarly: Set<Option.Id>,
    val closing: Closing?,
    val party: List<Sheet>,
    val title: String?,
) {
    /** Every choice in the order drawn, so the first is numbered 1 whatever group it is in. */
    val numbered: List<ChoiceGroup.Choice> get() = choices.flatMap { it.choices }

    companion object {
        /**
         * The page of [session]. When what it told holds no scene, as after the rule system's own decision or a load,
         * the scene the story stands in is read first, so the page is never without it.
         */
        fun of(session: Session): Page {
            val scene = session.scene?.takeIf { session.lines.none { it.kind == Line.Kind.Scene } }
            return Page(
                listOfNotNull(scene?.let { Line(Line.Kind.Scene, it) }) + session.lines,
                session.choices,
                session.endsEarly,
                session.ended?.let { Closing.of(it, session.ending, session.playerDied) },
                session.party,
                session.sceneTitle,
            )
        }
    }
}
