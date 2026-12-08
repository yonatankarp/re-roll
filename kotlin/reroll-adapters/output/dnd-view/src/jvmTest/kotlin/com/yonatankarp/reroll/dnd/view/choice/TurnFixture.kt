package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending

/**
 * The choices [view] (the shipped content's unless said) draws of [actor]'s turn offering [choices] in [state]: Hollis's at
 * the roadside unless said.
 */
fun drawn(
    vararg choices: TurnChoice,
    actor: ActorId = ActorId.PLAYER,
    state: DndState = THE_ROADSIDE,
    view: DndView = THE_VIEW,
): List<ChoiceGroup> {
    val turn = Decision<DndFrame, DndResume>(
        "dnd5.5e:turn:test", actor, "Your turn", choices.map { it.option }, TurnOf(actor, choices.toList()),
    )
    return view.choices(Pending.OfSystem(turn), state)
}

/** The words the view gives [choice] in the player's turn in [state]: Hollis's at the roadside unless said. */
fun wordsFor(choice: TurnChoice, state: DndState = THE_ROADSIDE): String =
    drawn(choice, state = state).single().choices.single().label

/** Each group's heading and its options' ids, in the order drawn. */
fun List<ChoiceGroup>.headings(): List<Pair<String?, List<String>>> =
    map { group -> group.title to group.choices.map { it.option.value } }
