package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.system.deathSavesHurt
import com.yonatankarp.reroll.kernel.actor.ActorId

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
    budget: Actor.Budget = FULL_TURN,
    usedThisTurn: List<Actor.TurnMark> = emptyList(),
    spent: Actor.Spent = Actor.Spent.Nothing,
    inventory: Actor.Inventory = Actor.Inventory(emptyList(), emptyList()),
) = Actor(
    id, side, hp, tempHp, Actor.DeathSaves(successes, failures), effects, Actor.Exhaustion.of(exhaustion),
    budget, usedThisTurn, spent, inventory, build = null, heroicInspiration = false, monster = null,
)

/** A turn with its action, Bonus Action and Reaction all still to use. */
val FULL_TURN = Actor.Budget(action = true, bonusAction = true, reaction = true)

fun hero(
    hp: Int = 10,
    tempHp: Int = 0,
    successes: Int = 0,
    failures: Int = 0,
    effects: List<ActiveEffect> = emptyList(),
    exhaustion: Int = 0,
    budget: Actor.Budget = FULL_TURN,
    usedThisTurn: List<Actor.TurnMark> = emptyList(),
    spent: Actor.Spent = Actor.Spent.Nothing,
    inventory: Actor.Inventory = Actor.Inventory(emptyList(), emptyList()),
) = actor(
    HERO, Actor.Side.Party, hp, tempHp, successes, failures, effects, exhaustion,
    budget, usedThisTurn, spent, inventory,
)

/** An enemy at 7 Hit Points, as a goblin, unless the test says otherwise. */
fun foe(
    hp: Int = 7,
    tempHp: Int = 0,
    successes: Int = 0,
    failures: Int = 0,
    effects: List<ActiveEffect> = emptyList(),
    exhaustion: Int = 0,
    budget: Actor.Budget = FULL_TURN,
    usedThisTurn: List<Actor.TurnMark> = emptyList(),
    spent: Actor.Spent = Actor.Spent.Nothing,
    inventory: Actor.Inventory = Actor.Inventory(emptyList(), emptyList()),
) = actor(
    FOE, Actor.Side.Enemy, hp, tempHp, successes, failures, effects, exhaustion,
    budget, usedThisTurn, spent, inventory,
)

fun damaged(actor: ActorId, amount: Int, critical: Boolean = false, massive: Boolean = false) =
    DndEvent.Damaged(actor, amount, critical, massive)

/** This creature after [amount] damage as the rules deal it, the Death Saving Throws it leaves worked out with it. */
fun Actor.hurt(amount: Int, critical: Boolean = false, massive: Boolean = false): Actor =
    after(DndEvent.Damaged(id, amount, critical, massive, deathSaves = deathSavesHurt(amount, critical, massive)))

/** A party member at 0 Hit Points making Death Saving Throws, with no counts unless the test says otherwise. */
fun aDyingHero(successes: Int = 0, failures: Int = 0, tempHp: Int = 0) =
    hero(hp = 0, tempHp = tempHp, successes = successes, failures = failures)

/** A party member at 0 Hit Points dead of three failed Death Saving Throws, with no success unless the test says so. */
fun aHeroDeadOfFailures(successes: Int = 0) = hero(hp = 0, successes = successes, failures = 3)

/** A party member at 0 Hit Points made Stable: three successes and no failure unless the test says otherwise. */
fun aStableHero(failures: Int = 0, tempHp: Int = 0) = hero(hp = 0, tempHp = tempHp, successes = 3, failures = failures)

/** A foe with temporary Hit Points, Death Saving Throws, an effect and Exhaustion that an event could wrongly take. */
fun aFoeWithEverythingToLose() = foe(
    tempHp = 2, successes = 1, failures = 2, effects = listOf(conditionFrom(Condition.Prone, caster = HERO)),
    exhaustion = 1,
)

/** The creature after each of [events] in turn. */
fun Actor.after(vararg events: DndEvent): Actor = DndState(listOf(this)).after(*events).actors.getValue(id)

/** The same creature with these effects on it instead. */
fun Actor.withEffects(vararg effects: ActiveEffect): Actor = copy(effects = effects.toList())
