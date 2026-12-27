package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.seeded
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision

// Decisions asked on the way through a run, reached as the player would reach them, and the words the view gives them.

/** Each option drawn, by its id, with its words, all in one list. */
fun List<ChoiceGroup>.labels(): List<Pair<String, String>> =
    flatMap { group -> group.choices.map { it.option.value to it.label } }

/** Each option drawn, by its id, with its small print, all in one list. */
fun List<ChoiceGroup>.details(): List<Pair<String, String?>> =
    flatMap { group -> group.choices.map { it.option.value to it.detail } }

/** Whether [decision] is the player's own turn in a fight. */
fun thePlayersTurn(decision: Decision<DndFrame, DndResume>): Boolean =
    decision.actor == ActorId.PLAYER && decision.id.startsWith("dnd5.5e:turn:")

/** [state] in [encounter], played on [seed] by the fights' script up to the player's first turn. */
fun atThePlayersFirstTurn(state: DndState, encounter: DndEncounter, seed: String): Pair<Playing, Decision<DndFrame, DndResume>> {
    val playing = Playing(state, seeded(seed)).fight(encounter)
    return playing to playing.until(stop = ::thePlayersTurn)
}

/** The decision that comes once [decision] is answered with [option] in [this] run, and the words drawn of it. */
fun Playing.after(decision: Decision<DndFrame, DndResume>, option: String): Pair<Decision<DndFrame, DndResume>, List<ChoiceGroup>> {
    val asked = requireNotNull(answer(decision, option).next()) { "Nothing was asked after $option" }
    return asked to shown(asked)
}
