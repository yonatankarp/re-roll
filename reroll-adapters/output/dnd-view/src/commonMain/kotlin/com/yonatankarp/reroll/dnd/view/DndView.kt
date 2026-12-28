package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.FightReads
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.view.board.Fights
import com.yonatankarp.reroll.dnd.view.card.Cards
import com.yonatankarp.reroll.dnd.view.card.Moments
import com.yonatankarp.reroll.dnd.view.choice.Choices
import com.yonatankarp.reroll.dnd.view.choice.Prompts
import com.yonatankarp.reroll.dnd.view.creation.Creations
import com.yonatankarp.reroll.dnd.view.cue.Cues
import com.yonatankarp.reroll.dnd.view.ending.Tally
import com.yonatankarp.reroll.dnd.view.line.LineIcons
import com.yonatankarp.reroll.dnd.view.line.Lines
import com.yonatankarp.reroll.dnd.view.rest.RestPlans
import com.yonatankarp.reroll.dnd.view.roll.Rolls
import com.yonatankarp.reroll.dnd.view.roll.Thrown
import com.yonatankarp.reroll.dnd.view.sheet.Sheets
import com.yonatankarp.reroll.dnd.view.shop.Stalls
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.turn.Pending

/**
 * What a D&D run shows the player, worked out from its [rulebook] and named in the [words] of its content: a line for
 * each thing that happens, with its picture and the fight's round, each decision's options in the words of what they do, the party's sheets, and whether the
 * hero died; the rests at the camp in full; treasure found, a rest taken and a level gained as a card, a merchant's stall, the fight on its board and what it plays of each moment, each roll of the dice for the journal, the hero's own thrown, a clue found as it
 * reads, and what the ending counts.
 */
class DndView(rulebook: Rulebook, words: ContentWords) : SystemView<DndState, DndFrame, DndResume, DndEvent> {
    private val names = Names(rulebook, words)
    private val lines = Lines(rulebook, names)
    private val choices = Choices(rulebook, names, words)
    private val prompts = Prompts(names)
    private val sheets = Sheets(rulebook, names, words)
    private val cards = Cards(names)
    private val moments = Moments(rulebook, names)
    private val stalls = Stalls(rulebook, names)
    private val rolls = Rolls(names)
    private val restPlans = RestPlans(rulebook, names)
    private val creations = Creations(rulebook, names, words)
    private val fights = Fights(rulebook, names, sheets, words, choices, FightReads.of(rulebook))
    private val cues = Cues(rulebook, names, lines, ::roll)

    override fun line(occurrence: Occurrence<DndEvent>, before: DndState): String? = lines.of(occurrence, before)

    override fun icon(occurrence: Occurrence<DndEvent>, before: DndState): Icon? = LineIcons.of(occurrence)

    override fun round(state: DndState): Int? = state.combat?.round

    override fun choices(pending: Pending<DndFrame, DndResume>, state: DndState): List<ChoiceGroup> =
        choices.of(pending, state)

    override fun prompt(pending: Pending<DndFrame, DndResume>, state: DndState): String? = prompts.of(pending, state)

    override fun party(state: DndState): List<Sheet> = sheets.of(state)

    override fun playerDied(state: DndState): Boolean = state.actors[ActorId.PLAYER]?.isDead == true

    override fun card(pending: Pending<DndFrame, DndResume>, state: DndState): Card? = cards.of(pending, state)

    override fun moment(said: List<Telling.Said<DndState, DndEvent>>, state: DndState): Card? = moments.of(said)

    override fun moment(said: List<Telling.Said<DndState, DndEvent>>, pending: Pending<DndFrame, DndResume>, state: DndState): Card? =
        moments.of(said, pending, state)

    override fun rest(option: Option.Id, state: DndState): Rest? = restPlans.of(option, state)

    override fun shop(pending: Pending<DndFrame, DndResume>, state: DndState): Shop? = stalls.of(pending, state)

    override fun creation(pending: Pending<DndFrame, DndResume>, state: DndState): Creation? =
        creations.of(pending, state)

    override fun combat(pending: Pending<DndFrame, DndResume>, state: DndState): Combat? = fights.of(pending, state)

    override fun roll(event: DndEvent, before: DndState): Roll? = rolls.of(event, before)?.let { Thrown.of(event, it) }

    override fun cue(occurrence: Occurrence<DndEvent>, before: DndState): Cue? = cues.of(occurrence, before)

    override fun tally(said: List<Telling.Said<DndState, DndEvent>>): List<String> = Tally.of(said)

    override fun clue(text: String): String = text
}
