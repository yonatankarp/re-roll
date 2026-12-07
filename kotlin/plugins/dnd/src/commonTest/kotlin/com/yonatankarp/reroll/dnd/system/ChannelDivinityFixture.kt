package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.feature.CHANNEL_DIVINITY
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

// A Cleric's Channel Divinity used on its turn: the options that use its Divine Spark, the choices taken, and clerics of
// the levels that have it.

/** Channel Divinity's pool of uses. */
val CHANNEL_DIVINITY_POOL: Actor.Resource = Actor.Resource.of("cleric-channel-divinity")

/** The option to use Divine Spark on [target], which has [hp] Hit Points. */
fun divineSparkOption(target: ActorId, hp: Int) =
    Option(Option.Id("feature:srd52:feature/channel-divinity:0|${target.value}"), "Channel Divinity (Divine Spark): ${target.value} ($hp HP)")

/** [user]'s choice of Divine Spark on [target], as taken. */
fun usingDivineSpark(target: ActorId, user: ActorId = ActorId.PLAYER) = DndFrame.TakeAction(
    user,
    TurnChoice.UseFeature(
        user, CHANNEL_DIVINITY.id, 0, "Channel Divinity (Divine Spark)",
        TurnChoice.UseFeature.Target(target, TurnChoice.Use.Looks.HitPoints(0)),
    ),
)

/** The option to strike [foe], unhurt, with Divine Spark's Radiant spark. */
fun radiantSparkOption(foe: ActorId) = Option(
    Option.Id("feature:srd52:feature/channel-divinity:1|${foe.value}"),
    "Channel Divinity (Divine Spark, Radiant): ${foe.value} (unhurt)",
)

/** The option to strike [foe], unhurt, with Divine Spark's Necrotic spark. */
fun necroticSparkOption(foe: ActorId) = Option(
    Option.Id("feature:srd52:feature/channel-divinity:2|${foe.value}"),
    "Channel Divinity (Divine Spark, Necrotic): ${foe.value} (unhurt)",
)

/** [user]'s choice of Divine Spark's Radiant spark at [foe], as taken. */
fun usingARadiantSpark(foe: ActorId, user: ActorId = ActorId.PLAYER) = sparkingAt(foe, 1, "Radiant", user)

/** [user]'s choice of Divine Spark's Necrotic spark at [foe], as taken. */
fun usingANecroticSpark(foe: ActorId, user: ActorId = ActorId.PLAYER) = sparkingAt(foe, 2, "Necrotic", user)

private fun sparkingAt(foe: ActorId, way: Int, kind: String, user: ActorId) = DndFrame.TakeAction(
    user,
    TurnChoice.UseFeature(
        user, CHANNEL_DIVINITY.id, way, "Channel Divinity (Divine Spark, $kind)",
        TurnChoice.UseFeature.Target(foe, TurnChoice.Use.Looks.HitPoints(0)),
    ),
)

/**
 * The cleric pregen as the player at [level], answering [domain] at level 3, at its full Hit Points or [hp], having
 * spent [spent], with [budget] of its turn left and [effects] on it.
 */
fun theClericAt(
    level: Int,
    domain: Subclass? = null,
    hp: Int? = null,
    spent: Actor.Spent = Actor.Spent.Nothing,
    budget: Actor.Budget = Actor.Budget.Whole,
    effects: List<ActiveEffect> = emptyList(),
): Actor {
    val build = clericPregen(level, domain = domain).built()
    return thePlayer(SRD_CLERIC, effects = effects).copy(build = build, hp = hp ?: build.maxHp, spent = spent, budget = budget)
}
