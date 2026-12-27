package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * An attack roll about to be made, before any die is drawn: the [attacking] creature, its [known] action, the [target]
 * it goes to, and the [roll] its edge is worked out from.
 */
internal class AttackAimed(val attacking: Actor, val known: KnownAction, val target: Actor, val roll: EdgeRule.Roll)
