package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.fighterPregenWith
import com.yonatankarp.reroll.dnd.feature.ACTION_SURGE
import com.yonatankarp.reroll.dnd.feature.SECOND_WIND
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

// A Fighter's features used on its turn: the options that use them, as the turn names them, and fighters of the levels
// that have them.

/** The option for [user] to use Second Wind. */
fun secondWindOption(user: ActorId = ActorId.PLAYER) =
    Option(Option.Id("feature:srd52:feature/second-wind:0|${user.value}"), "Second Wind")

/** The option for [user] to use Action Surge. */
fun actionSurgeOption(user: ActorId = ActorId.PLAYER) =
    Option(Option.Id("feature:srd52:feature/action-surge:0|${user.value}"), "Action Surge")

/** The player's option to use Second Wind. */
val SECOND_WIND_OPTION = secondWindOption()

/** The player's option to use Action Surge. */
val ACTION_SURGE_OPTION = actionSurgeOption()

/** The player's choice of Second Wind, as taken. */
val USING_SECOND_WIND = DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.UseFeature(ActorId.PLAYER, SECOND_WIND.id, 0, "Second Wind"))

/** The player's choice of Action Surge, as taken. */
val USING_ACTION_SURGE =
    DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.UseFeature(ActorId.PLAYER, ACTION_SURGE.id, 0, "Action Surge"))

/** The fighter pregen at level 2, with Action Surge: 20 Hit Points. */
val A_LEVEL_TWO_FIGHTER: CharacterBuild = fighterPregen(2).built()

/** The fighter pregen at level 4, the first with three uses of Second Wind. */
val A_LEVEL_FOUR_FIGHTER: CharacterBuild = fighterPregenWith(CHAMPION, fighterLevels = 4).built()

/** The fighter pregen's first level, then a Rogue level: one Fighter level, and 20 Hit Points. */
val A_FIGHTER_WITH_A_ROGUE_LEVEL: CharacterBuild = fighterPregenWith(CHAMPION, fighterLevels = 1, rogueLevels = 1).built()

/** The mark of the one more action Action Surge gives, taken once a turn. */
val SURGED = Actor.TurnMark.of("surged")

/** So much spent of the features' pools named, and nothing else. */
fun usesSpent(vararg pools: Pair<String, Int>): Actor.Spent =
    Actor.Spent(pools.associate { (pool, count) -> Actor.Resource.of(pool) to count })

/** The fighter pregen playing [build], at [hp], with [budget] of its turn left, having spent [spent]. */
fun aFighter(
    build: CharacterBuild? = null,
    hp: Int? = null,
    budget: Actor.Budget = Actor.Budget.Whole,
    spent: Actor.Spent = Actor.Spent.Nothing,
): Actor = aHero(SRD_FIGHTER) { it.copy(build = build ?: it.build, hp = hp ?: it.hp, budget = budget, spent = spent) }

/** The options of the player's turn in [skirmish] that use a feature, by id. */
fun featuresOffered(skirmish: DndState): List<String> =
    checkNotNull(THE_RULES.nextDecision(skirmish)).options.map { it.id.value }.filter { it.startsWith("feature:") }
