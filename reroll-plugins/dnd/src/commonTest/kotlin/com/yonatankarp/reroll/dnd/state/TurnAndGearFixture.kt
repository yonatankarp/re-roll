package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId

fun item(name: String) = requireNotNull(ContentId.parse("srd52:item/$name"))

val LONGSWORD = item("longsword")
val SHIELD = item("shield")
val DAGGER = item("dagger")
val HEALING_POTION = item("potion-of-healing")

fun gold(pieces: Int) = Coins.of(pieces * 100)

fun resource(name: String) = Actor.Resource.of(name)

val FIRST_LEVEL_SLOT = resource("slot:1")
val HIT_DICE = resource("hitDice")
val SECOND_WIND = resource("srd52:feature/second-wind")

fun spent(vararg counts: Pair<Actor.Resource, Int>) = Actor.Spent(counts.toMap())

fun carrying(items: List<ContentId>, stowed: List<ContentId> = emptyList()) = Actor.Inventory(items, stowed)

fun mark(name: String) = Actor.TurnMark.of(name)

/** A turn whose action, Bonus Action and Reaction are all used. */
val SPENT_TURN = Actor.Budget(action = false, bonusAction = false, reaction = false)
