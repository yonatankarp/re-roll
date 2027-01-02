package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Features a creature uses on its own hit once it lands, before the damage is rolled, as a goliath's Giant Ancestry.

/**
 * What [frame]'s attacker is offered before its hit is dealt, unless it has [DndFrame.ApplyHit.settled]: the player is
 * asked which of the features it may still use ([ridersFor]) it uses, if any, and anyone else uses the first at once.
 * Null when there is none to offer, so the hit is dealt.
 */
internal fun DndState.riderOffer(frame: DndFrame.ApplyHit, rulebook: Rulebook): Stepped? {
    if (frame.settled) return null
    val attacker = actors.getValue(frame.attacker)
    val offered = ridersFor(attacker, frame, rulebook)
    if (offered.isEmpty()) return null
    if (attacker.id != ActorId.PLAYER) return SystemResult(next = listOf(Next.Run(frame.copy(riding = frame.riding + offered.first()))))
    val offer = HitOffer(attacker.id, frame, offered)
    val asked = Decision("dnd5.5e:hit:${attacker.id.value}:ride", attacker.id, "Your attack hits. Use a feature on the hit?", offer.options, offer)
    return SystemResult(next = listOf(Next.Ask(asked)))
}

/**
 * The features [attacker] may still use on [frame]'s hit, in the order it has them: each one used on a hit not already
 * riding it, whose pool has a use left once those riding it have taken theirs, at a target within its reach that is no
 * larger than it says.
 */
internal fun DndState.ridersFor(attacker: Actor, frame: DndFrame.ApplyHit, rulebook: Rulebook): List<Feature.Id> {
    val target = actors.getValue(frame.target)
    val riding = frame.riding.mapNotNull { attacker.riderOf(it) }
    return attacker.build?.features.orEmpty().filter { feature ->
        val rider = feature.passives.filterIsInstance<Passive.HitRider>().firstOrNull() ?: return@filter false
        val taken = riding.count { it.spends == rider.spends }
        val fits = rider.largest == null || target.noLargerThan(rider.largest, rulebook)
        feature.id !in frame.riding && attacker.usesLeft(rider.spends, rulebook) > taken && fits && feetBetween(attacker, target) <= rider.feet
    }.map { it.id }
}

/** The use on a hit [feature] gives [this] creature, if it has the feature and the feature gives one. */
internal fun Actor.riderOf(feature: Feature.Id): Passive.HitRider? =
    build?.features.orEmpty().firstOrNull { it.id == feature }?.passives?.filterIsInstance<Passive.HitRider>()?.firstOrNull()

/** The use of its pool each of [riding] takes from [attacker], in the order they were picked. */
internal fun ridersSpent(attacker: Actor, riding: List<Feature.Id>): List<Occurrence<DndEvent>> = riding.mapNotNull { feature ->
    attacker.riderOf(feature)?.let { Occurrence.Own(DndEvent.ResourceSpent(attacker.id, Actor.Resource.of(it.spends.name), 1)) }
}

/** The damage each of [riding] deals with the hit, rolled in the order they were picked, [times] over. */
internal fun ridersDamage(attacker: Actor, riding: List<Feature.Id>, times: Int, dice: Dice): List<Map<DamageType, Int>> =
    riding.flatMap { feature ->
        attacker.riderOf(feature)?.does.orEmpty().filterIsInstance<Passive.HitRider.Does.Damage>().map { mapOf(it.type to it.dice.roll(dice, times)) }
    }

/**
 * What each of [riding] leaves on [target] once the hit is dealt, in the order they were picked: Speed 10 feet less until
 * [attacker]'s next turn starts, and Prone, unless it is Prone already or immune to it. Nothing on a target the hit
 * dropped, nor on one it did not [hurt].
 */
internal fun DndState.ridersLeft(
    attacker: Actor,
    riding: List<Feature.Id>,
    target: ActorId,
    hurt: Boolean,
    rulebook: Rulebook,
): List<Occurrence<DndEvent>> {
    val struck = actors.getValue(target)
    if (struck.isDown || !hurt) return emptyList()
    var prone = struck.has(Condition.Prone) || struck.immuneTo(Condition.Prone, rulebook)
    return riding.flatMap { feature ->
        val source = ActiveEffect.Source.ofFeature(feature, 0)
        attacker.riderOf(feature)?.does.orEmpty().mapNotNull { does ->
            when (does) {
                is Passive.HitRider.Does.Damage -> null
                Passive.HitRider.Does.Slowed ->
                    ActiveEffect(source, attacker.id, ActiveEffect.What.Changes(Modifier.Slowed), ActiveEffect.Lasts.UntilCastersNextTurn)
                Passive.HitRider.Does.Prone -> if (prone) {
                    null
                } else {
                    prone = true
                    ActiveEffect(source, attacker.id, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded)
                }
            }?.let { Occurrence.Own(DndEvent.EffectAdded(target, it)) }
        }
    }
}
