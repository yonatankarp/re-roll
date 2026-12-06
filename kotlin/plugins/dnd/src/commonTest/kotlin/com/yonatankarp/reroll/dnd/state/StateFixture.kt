package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.system.ActorId

val HERO = ActorId("hero")
val FOE = ActorId("foe")

/** An actor for a test: a party member at 10 Hit Points, with nothing else, unless the test says otherwise. */
fun actor(
    id: ActorId = HERO,
    side: Actor.Side = Actor.Side.Party,
    hp: Int = 10,
    tempHp: Int = 0,
    successes: Int = 0,
    failures: Int = 0,
    effects: List<ActiveEffect> = emptyList(),
    exhaustion: Int = 0,
) = Actor(id, side, hp, tempHp, Actor.DeathSaves(successes, failures), effects, Actor.Exhaustion.of(exhaustion))

fun hero(
    hp: Int = 10,
    tempHp: Int = 0,
    successes: Int = 0,
    failures: Int = 0,
    effects: List<ActiveEffect> = emptyList(),
    exhaustion: Int = 0,
) = actor(HERO, Actor.Side.Party, hp, tempHp, successes, failures, effects, exhaustion)

/** An enemy at 7 Hit Points, as a goblin, unless the test says otherwise. */
fun foe(
    hp: Int = 7,
    tempHp: Int = 0,
    successes: Int = 0,
    failures: Int = 0,
    effects: List<ActiveEffect> = emptyList(),
    exhaustion: Int = 0,
) = actor(FOE, Actor.Side.Enemy, hp, tempHp, successes, failures, effects, exhaustion)

fun damaged(actor: ActorId, amount: Int, critical: Boolean = false, massive: Boolean = false) =
    DndEvent.Damaged(actor, amount, critical, massive)

/** What a test reads of a creature after each event: its numbers and whether it is down, dead or stable. */
data class Seen(
    val hp: Int,
    val tempHp: Int,
    val successes: Int,
    val failures: Int,
    val down: Boolean,
    val dead: Boolean,
    val stable: Boolean,
)

fun seen(hp: Int, tempHp: Int, successes: Int, failures: Int, down: Boolean, dead: Boolean, stable: Boolean) =
    Seen(hp, tempHp, successes, failures, down, dead, stable)

fun Actor.seen() = Seen(hp, tempHp, deathSaves.successes, deathSaves.failures, isDown, isDead, isStable)
