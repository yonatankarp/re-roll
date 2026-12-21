package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/**
 * The edge [attacker]'s [action] at [target] is likely to have, as a judge of the fight weighs it before anyone moves:
 * each [EdgeRule]'s estimate.
 */
internal fun DndState.likelyEdge(attacker: Actor, target: Actor, action: KnownAction, rulebook: Rulebook): Edge =
    EdgeRule.estimate(EdgeRule.Roll(this, attacker, target, action, rulebook))
