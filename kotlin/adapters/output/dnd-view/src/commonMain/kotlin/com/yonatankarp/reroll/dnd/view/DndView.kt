package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.view.choice.Choices
import com.yonatankarp.reroll.dnd.view.line.Lines
import com.yonatankarp.reroll.dnd.view.sheet.Sheets
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending

/**
 * What a D&D run shows the player, worked out from its [rulebook] and named in the [words] of its content: a line for
 * each thing that happens, each decision's options in the words of what they do, the party's sheets, and whether the
 * hero died.
 */
class DndView(rulebook: Rulebook, words: ContentWords) : SystemView<DndState, DndFrame, DndResume, DndEvent> {
    private val names = Names(rulebook, words)
    private val lines = Lines(rulebook, names)
    private val choices = Choices(rulebook, names, words)
    private val sheets = Sheets(rulebook, names)

    override fun line(occurrence: Occurrence<DndEvent>, before: DndState): String? = lines.of(occurrence, before)

    override fun choices(pending: Pending<DndFrame, DndResume>, state: DndState): List<ChoiceGroup> =
        choices.of(pending, state)

    override fun party(state: DndState): List<Sheet> = sheets.of(state)

    override fun playerDied(state: DndState): Boolean = state.actors[ActorId.PLAYER]?.isDead == true
}
