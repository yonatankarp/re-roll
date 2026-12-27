package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Treasure found, gear put on, potions drunk and shops visited, as the engine plays them between the scenes.

/** The decision a frame or an effect stops on, its only next step. */
fun SystemResult<DndEvent, DndFrame, DndResume>.decisionAsked(): Decision<DndFrame, DndResume> =
    when (val next = next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("Ran ${next.frame} instead of asking")
    }

/** The frames a frame or an effect runs next, in order. */
fun SystemResult<DndEvent, DndFrame, DndResume>.framesRun(): List<DndFrame> = next.map {
    when (it) {
        is Next.Run -> it.frame
        is Next.Ask -> error("Asked ${it.decision.id}")
    }
}

/** What the rules make of [effect] in this run, on [dice]. */
fun DndState.applying(effect: DndEffect, dice: Dice = noDice(), rules: DndSystem = THE_RULES) =
    rules.applyEffect(effect, this, dice)

/** What the rules make of [frame] in this run, on [dice]. */
fun DndState.running(frame: DndFrame, dice: Dice = noDice(), rules: DndSystem = THE_RULES) =
    rules.runFrame(frame, this, dice)

/** The run once the player has found [items], the [stowed] ones in its pack. */
fun DndState.withFound(items: List<ContentId>, stowed: List<ContentId> = emptyList()): DndState =
    after(listOf(Occurrence.Own(DndEvent.TreasureFound(ActorId.PLAYER, Coins.None, items, stowed))))

/** The run with [gold] in the party's purse. */
fun DndState.withGold(gold: Coins): DndState =
    DndState(actors.values.toList(), gold, difficulty, combat, shopBought, sinceLongRest, surprise, revealed, xp)

/** The run with [actors] in it besides those already there. */
fun DndState.joinedBy(vararg actors: Actor): DndState =
    DndState(this.actors.values.toList() + actors, gold, difficulty, combat, shopBought, sinceLongRest, surprise, revealed, xp)

/** The gear step that follows finding [items], and [gold], as the player is asked it, after [step] choices. */
fun DndState.foundStep(
    items: List<ContentId>,
    gold: Coins = Coins.None,
    step: Int = 0,
    rules: DndSystem = THE_RULES,
): Decision<DndFrame, DndResume> = running(DndFrame.GearStep(step, gold, items), rules = rules).decisionAsked()

/** A run as [pregen] once the treasure of [items] is found, its gear in the pack, as the treasure effect leaves it. */
fun aRunAsHavingFound(pregen: Pregen, items: List<ContentId>, rules: DndSystem = THE_RULES): DndState {
    val start = aRunAs(pregen, rules)
    return start.after(start.applying(DndEffect.Treasure(Coins.None, items), rules = rules).events)
}
