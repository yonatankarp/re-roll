package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Monster.Action.OnHit
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * What [hitting]'s hit on [target] with [action], a stat block's attack, leaves on it once its damage is [dealt]: each
 * effect the action prints, in its printed order, each on the creature as the ones before left it ([leftBy]). None is
 * left on a creature the hit drops to 0 Hit Points or kills, as a Topple leaves none.
 */
internal fun DndState.leftOnAHit(
    hitting: Actor,
    action: KnownAction.Id,
    target: ActorId,
    dealt: List<Occurrence<DndEvent>>,
    rulebook: Rulebook,
): List<Occurrence<DndEvent>> {
    val place = (action as? KnownAction.Id.Printed)?.index ?: return emptyList()
    val effects = hitting.statBlockId?.let { rulebook.monster(it) }?.action(place)?.onHit.orEmpty()
    if (afterOwn(dealt).actors.getValue(target).isDown) return emptyList()
    return effects.fold(emptyList()) { left, effect ->
        val state = afterOwn(dealt + left)
        left + state.leftBy(effect, hitting, place, state.actors.getValue(target), rulebook).map { Occurrence.Own(it) }
    }
}

/**
 * What one [effect] of [hitting]'s hit with its action printed at [place] leaves on [struck]: Prone, unless it is Prone
 * already, immune to it, or larger than the effect's size limit, kept until it stands up; another condition, unless it is
 * immune to it, until the moment the effect names ([untilAMoment]), given even where another effect gives it already;
 * a push straight away from [hitting], unless it is larger than the push's size limit, as far as the ground lets it go
 * ([pushedAlong]); Advantage on the next attack roll against it, or Disadvantage on its own next one, until the moment
 * the effect names; or damage at the end of its next turn, before [hitting]'s next turn ends.
 */
private fun DndState.leftBy(effect: OnHit, hitting: Actor, place: Int, struck: Actor, rulebook: Rulebook): List<DndEvent> {
    val source = ActiveEffect.Source.ofPrinted(place)
    return when (effect) {
        is OnHit.KnockedProne -> {
            val fits = effect.largest == null || struck.noLargerThan(effect.largest, rulebook)
            if (fits && !struck.has(Condition.Prone) && !struck.immuneTo(Condition.Prone, rulebook)) {
                listOf(DndEvent.EffectAdded(struck.id, ActiveEffect(source, hitting.id, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded)))
            } else {
                emptyList()
            }
        }
        is OnHit.Afflicted -> {
            val (lasts, runsOut) = untilAMoment(effect.lasts, struck.id) ?: return emptyList()
            if (struck.immuneTo(effect.condition, rulebook)) {
                emptyList()
            } else {
                listOf(DndEvent.EffectAdded(struck.id, ActiveEffect(source, hitting.id, ActiveEffect.What.Has(effect.condition), lasts, runsOut)))
            }
        }
        is OnHit.PushedAway -> {
            val fits = effect.largest == null || struck.noLargerThan(effect.largest, rulebook)
            val path = if (fits) pushedAlong(squareOf(hitting), struck, effect.feet) else null
            listOfNotNull(path?.let { DndEvent.Moved(struck.id, it.last(), 0, it) })
        }
        is OnHit.OpenToTheNextAttack -> changedUntil(Modifier.OpenToTheNextAttack, effect.lasts, source, hitting, struck)
        is OnHit.HampersItsNextAttack -> changedUntil(Modifier.DisadvantageOnItsNextAttack, effect.lasts, source, hitting, struck)
        is OnHit.DamageAtItsTurnEnd -> listOf(
            DndEvent.EffectAdded(
                struck.id,
                ActiveEffect(
                    source, hitting.id, ActiveEffect.What.Changes(Modifier.DamageAtTurnEnd(effect.dice, effect.type)),
                    ActiveEffect.Lasts.UntilCastersNextTurnEnds,
                ),
            ),
        )
    }
}

// [modifier] on [struck] until the moment [lasting] names, as [untilAMoment] keeps it.
private fun DndState.changedUntil(
    modifier: Modifier,
    lasting: Monster.Lasting,
    source: ActiveEffect.Source,
    hitting: Actor,
    struck: Actor,
): List<DndEvent> {
    val (lasts, runsOut) = untilAMoment(lasting, struck.id) ?: return emptyList()
    return listOf(DndEvent.EffectAdded(struck.id, ActiveEffect(source, hitting.id, ActiveEffect.What.Changes(modifier), lasts, runsOut)))
}
