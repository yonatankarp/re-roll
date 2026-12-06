package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.actor.ActorId

val FIGHTER = ActorId("fighter")
val GOBLIN = ActorId("goblin")

/** A fighter of the party at [hp] Hit Points, with no Temporary Hit Points or Death Saving Throws unless given. */
fun aFighterAt(hp: Int, tempHp: Int = 0, successes: Int = 0, failures: Int = 0) =
    Actor(FIGHTER, Actor.Side.Party, hp, tempHp, Actor.DeathSaves(successes, failures))

/** The fighter at 0 Hit Points, making Death Saving Throws. */
fun aDyingFighter(successes: Int = 0, failures: Int = 0, tempHp: Int = 0) =
    aFighterAt(hp = 0, tempHp = tempHp, successes = successes, failures = failures)

/** The fighter at 0 Hit Points with three successes: no more Death Saving Throws. */
fun aStableFighter(failures: Int = 0, tempHp: Int = 0) =
    aDyingFighter(successes = Actor.DeathSaves.MOST, failures = failures, tempHp = tempHp)

/** The fighter at 0 Hit Points with three failures. */
fun aDeadFighter(successes: Int = 0) = aDyingFighter(successes = successes, failures = Actor.DeathSaves.MOST)

/** A goblin, an enemy, at [hp] Hit Points. */
fun aGoblinAt(hp: Int, tempHp: Int = 0, successes: Int = 0, failures: Int = 0) =
    Actor(GOBLIN, Actor.Side.Enemy, hp, tempHp, Actor.DeathSaves(successes, failures))

fun damage(amount: Int, to: ActorId = FIGHTER) = DndEvent.Damaged(to, amount, critical = false, massive = false)

fun aCriticalHit(amount: Int, to: ActorId = FIGHTER) = DndEvent.Damaged(to, amount, critical = true, massive = false)

/** Damage enough to kill outright, as three failed Death Saving Throws. */
fun massiveDamage(amount: Int, critical: Boolean = false, to: ActorId = FIGHTER) =
    DndEvent.Damaged(to, amount, critical, massive = true)

fun healing(amount: Int, to: ActorId = FIGHTER) = DndEvent.Healed(to, amount)

fun temporaryHitPoints(amount: Int, to: ActorId = FIGHTER) = DndEvent.TempHpGained(to, amount)

/** A Death Saving Throw whose d20 [counts] as that face, [total] with what is added. */
fun aDeathSave(counts: Int, total: Int = counts, by: ActorId = FIGHTER) = DndEvent.DeathSaveRolled(by, counts, total)

fun stabilising(who: ActorId = FIGHTER) = DndEvent.Stabilized(who)

/** The actor as it is after [event], in a state that holds it alone. */
fun Actor.after(event: DndEvent): Actor = DndState(listOf(this)).apply(event).actors.getValue(id)
