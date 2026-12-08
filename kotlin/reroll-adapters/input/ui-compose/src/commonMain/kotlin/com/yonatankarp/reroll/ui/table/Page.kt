package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * One page of a run as the session gives it: the [lines] told since the last answer, the [choices] in the groups they
 * are drawn under, those that end the adventure early ([endsEarly]), the words for how it ended once it has
 * ([closing]), the party's sheets ([party]), the title of the scene the story stands in ([title]), and for the journal
 * the [story] told since the run began, its newest [STORY_KEPT] lines, and the [leads] found. A step of making a
 * character ([creation]) is drawn in place of the choices, which it leaves empty, so no number key picks one unseen.
 */
data class Page(
    val lines: List<Line>,
    val choices: List<ChoiceGroup>,
    val endsEarly: Set<Option.Id>,
    val closing: Closing?,
    val party: List<Sheet>,
    val title: String?,
    val story: List<Line> = emptyList(),
    val leads: List<Lead> = emptyList(),
    val creation: Creation? = null,
) {
    /** Every choice in the order drawn, so the first is numbered 1 whatever group it is in. */
    val numbered: List<ChoiceGroup.Choice> get() = choices.flatMap { it.choices }

    companion object {
        /** The most lines of the story the journal keeps, the newest, so a long run's journal does not grow without end. */
        const val STORY_KEPT = 500

        /**
         * The page of [session]. When what it told holds no scene, as after the rule system's own decision or a load,
         * the scene the story stands in is read first, so the page is never without it.
         */
        fun of(session: Session): Page {
            val scene = session.scene?.takeIf { session.lines.none { it.kind == Line.Kind.Scene } }
            return Page(
                listOfNotNull(scene?.let { Line(Line.Kind.Scene, it) }) + session.lines,
                if (session.creation == null) session.choices else emptyList(),
                session.endsEarly,
                session.ended?.let { Closing.of(it, session.ending, session.playerDied) },
                session.party,
                session.sceneTitle,
                session.story.takeLast(STORY_KEPT),
                session.leads,
                session.creation,
            )
        }
    }
}
