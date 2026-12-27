package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.AdventureMap
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.creation.makesAHero

/**
 * One page of a run as the session gives it: the [lines] told since the last answer, the [choices] in the groups they
 * are drawn under, those that end the adventure early ([endsEarly]), the words for how it ended once it has
 * ([closing]), the party's sheets ([party]), the title of the scene the story stands in ([title]), and for the journal
 * the [story] told since the run began, its newest [STORY_KEPT] lines, the [leads] found, and the [rolls] made, the
 * newest [ROLLS_KEPT] of them, those of each answer together and in the order they were made, the newest answer's first
 * and an answer that rolled nothing left out; and the step of making or growing a character the session shows
 * ([creation]). A step that makes a hero ([making]) is drawn in place of the choices, which it leaves empty, so no
 * number key picks one unseen; any other is read as the choices it lists. A moment of the rule system's is drawn above
 * the choices ([card]), and a merchant's stall ([shop]) or a level's choice ([levelUp]) in their place, each answer
 * there one of the choices. The [rests] the scene offers apart from its choices, shown in full at the [camp], are taken
 * at the bar's Rest, and
 * whether the last answer can be taken back ([undoable]) is said by its Undo. A fight going on ([combat]) is drawn in
 * place of the painting. The decision's [prompt] heads the choices where nothing else says what it asks: none for the
 * scene's own decision, whose prompt is the scene's text, none where a card of the decision's own or a stall stands in
 * for it, and none for a level's choice whose words under its heading say it. A card telling of the party, such as a
 * rest taken, says nothing of what is asked, so the prompt heads the choices under it. The
 * [credits] are those the content of the run asks to be given in About. The adventure's [map], if it draws one, is
 * the journal's, its pins marked where the party has been.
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
    val rolls: List<List<Roll>> = emptyList(),
    val card: Card? = null,
    val shop: Shop? = null,
    val rests: List<ChoiceGroup.Choice> = emptyList(),
    val undoable: Boolean = false,
    val combat: Combat? = null,
    val camp: Map<Option.Id, Rest> = emptyMap(),
    val prompt: String? = null,
    val credits: List<String> = emptyList(),
    val unforgiving: Boolean = false,
    val map: AdventureMap? = null,
) {
    /** The level's choice drawn in place of the choices, if the step of [creation] makes no hero. */
    val levelUp: Creation? get() = creation?.takeUnless { it.makesAHero }

    /** The journal's tabs, the map's only where the adventure draws one. */
    val journalTabs: List<PlayScreen.JournalTab> get() = PlayScreen.JournalTab.entries.filter { it != PlayScreen.JournalTab.Map || map != null }

    /**
     * Every choice in the order drawn, so the first is numbered 1 whatever group it is in; none while a stall or a
     * level's choice is drawn in their place, so the number keys pick nothing there.
     */
    val numbered: List<ChoiceGroup.Choice> get() = if (shop != null || levelUp != null) emptyList() else choices.flatMap { it.choices }

    /** Whether [choice] is one the page offers, numbered or drawn on a stall or a level's picks. */
    fun offers(choice: ChoiceGroup.Choice): Boolean = choices.any { choice in it.choices }

    /** The choice that gives [option], as a ware or a level's pick is pressed, if the page offers one. */
    fun choiceOf(option: Option.Id): ChoiceGroup.Choice? = choices.firstNotNullOfOrNull { group -> group.choices.firstOrNull { it.option == option } }

    /** The step of making a hero, drawn in place of the choices, if the session shows one. */
    val making: Creation? get() = creation?.takeIf { it.makesAHero }

    /** The answers the party's sheets offer now, such as stowing an item, each drawn on its row. */
    val offered: List<Sheet.Answer>
        get() = party.flatMap { sheet -> sheet.sections.flatMap { section -> section.rows.mapNotNull { it.answer } } }.filter { it.offered }

    companion object {
        /** The most lines of the story the journal keeps, the newest, so a long run's journal does not grow without end. */
        const val STORY_KEPT = 500

        /** The most rolls the journal keeps, the newest, a recent history rather than the whole run's. */
        const val ROLLS_KEPT = 100

        /**
         * The page of [session]. When what it told holds no scene, as after the rule system's own decision or a load,
         * the scene the story stands in is read first, so the page is never without it, unless it reads as nothing.
         */
        fun of(session: Session): Page {
            val scene = session.scene?.takeIf { it.isNotEmpty() && session.lines.none { line -> line.kind == Line.Kind.Scene } }
            return Page(
                listOfNotNull(scene?.let { Line(Line.Kind.Scene, it) }) + session.lines,
                if (session.creation?.makesAHero == true) emptyList() else session.choices,
                session.endsEarly,
                session.ended?.let { Closing.of(it, session.ending, session.playerDied, session.tally) },
                session.party,
                session.sceneTitle,
                session.story.takeLast(STORY_KEPT),
                session.leads,
                session.creation,
                newestRolls(session.rolls),
                session.card,
                session.shop,
                session.rests,
                session.undoable,
                session.combat,
                session.camp,
                // A level's pick asks its own question beside the card that tells of the level; a card telling of the party
                // after a rest says nothing of what is asked either; a level's intro that says it stands in for it.
                session.pending?.prompt?.takeIf {
                    it != session.scene &&
                        session.card.let { card -> card == null || card.members.isNotEmpty() } &&
                        session.shop == null &&
                        session.creation?.intro == null
                },
                session.credits,
                unforgiving = session.unforgiving,
                map = session.map,
            )
        }

        // From the newest answer back, until the rolls kept are used up, which may cut an answer's oldest rolls.
        private fun newestRolls(rolls: List<List<Roll>>): List<List<Roll>> {
            var left = ROLLS_KEPT
            return rolls.asReversed().mapNotNull { answer -> answer.takeLast(left).also { left -= it.size }.ifEmpty { null } }
        }
    }
}
