package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * The damage a failed save against [this] caster's spell that [damages] takes: at the caster's tier for a cantrip, and
 * for a levelled spell cast [levelsAbove] its own level with the dice each level adds.
 */
fun Actor.saveDamageOf(damages: Spell.Resolution.Save.OnFail.Damages, levelsAbove: Int = 0): Damage =
    if (damages.upcast != null) {
        damages.damageWith(levelsAbove)
    } else {
        damages.damageAt(CantripTier.at(checkNotNull(build) { "${id.value} casts no spell" }.level))
    }

/**
 * [target]'s saving throw of [ability] against [caster]'s spell save DC (for its [spell], when a spell forces it), a Dexterity save with what its cover from the
 * caster adds, against damage already [rolled]: a failure takes all of it, and a success what [onSuccess] leaves of
 * each, each dealt as a hit's damage is, and a failure what the spell's [rider] leaves on it besides, after the damage. The save
 * forced on a foe extends what the caster keeps up turn by turn.
 */
internal fun DndState.savedAgainst(
    caster: Actor,
    ability: Ability,
    rolled: Map<DamageType, Int>,
    onSuccess: SavedDamage,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
    spell: Spell.Id? = null,
    rider: Spell.Resolution.Save.OnFail.Damages.Rider? = null,
): List<Occurrence<DndEvent>> {
    val saving = actors.getValue(target)
    val dc = Dc.of(caster.spellSaveDc(spell, rulebook))
    val thrown = saving.rollSave(ability, dc, rulebook, dice, coverAgainst(caster, saving))
    val reported = (listOfNotNull(thrown.rolled) + extendedBy(caster.id, target)).map { Occurrence.Own(it) }
    val taken = if (thrown.saved) rolled.mapValues { (_, amount) -> onSuccess.kept(amount) } else rolled
    val damaged = reported + dealt(target, taken, critical = false, rulebook, dice)
    val left = spell?.takeIf { !thrown.saved }?.let { riderOnAFailure(caster, it, rider, target, damaged, rulebook) }.orEmpty()
    return damaged + left.map { Occurrence.Own(it) }
}

/**
 * What [caster]'s [spell] leaves on [target] when it fails its save, besides the damage it took ([damaged]): its
 * [rider]. Disadvantage on its next attack lasts until the end of the target's next turn; a push moves it straight away
 * from the caster, as far as walls, the map's edge and other living creatures let it, whether or not the damage dropped
 * it. Fleeing, once the damage is dealt, spends its Reaction to move its walking speed the same way, provoking nothing,
 * unless it has no Reaction left, is down, is held in place (a condition that stops it moving or reacting), or has
 * nowhere to go. Nothing for a spell without one.
 */
private fun DndState.riderOnAFailure(
    caster: Actor,
    spell: Spell.Id,
    rider: Spell.Resolution.Save.OnFail.Damages.Rider?,
    target: ActorId,
    damaged: List<Occurrence<DndEvent>>,
    rulebook: Rulebook,
): List<DndEvent> = when (rider) {
    Spell.Resolution.Save.OnFail.Damages.Rider.DisadvantageOnItsNextAttack -> listOf(
        DndEvent.EffectAdded(
            target,
            ActiveEffect(
                ActiveEffect.Source.ofSpell(spell), caster.id, ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack),
                ActiveEffect.Lasts.UntilEnded, nextTurnOf(target)?.copy(atItsTurnEnd = true),
            ),
        ),
    )
    is Spell.Resolution.Save.OnFail.Damages.Rider.PushedAway ->
        listOfNotNull(pushedTo(squareOf(caster), actors.getValue(target), rider.feet)?.let { DndEvent.Moved(target, it, 0) })
    Spell.Resolution.Save.OnFail.Damages.Rider.FleesWithItsReaction ->
        afterOwn(damaged).let { it.fled(caster, it.actors.getValue(target), rulebook) }
    null -> emptyList()
}

/** [fleeing]'s Reaction spent to move its walking speed straight away from [caster]; nothing where it cannot ([riderOnAFailure]). */
private fun DndState.fled(caster: Actor, fleeing: Actor, rulebook: Rulebook): List<DndEvent> {
    if (!fleeing.budget.reaction || fleeing.isDown || fleeing.isHeldInPlace) return emptyList()
    val to = pushedTo(squareOf(caster), fleeing, fleeing.walkSpeed(rulebook)) ?: return emptyList()
    return listOf(DndEvent.BudgetSpent(fleeing.id, Actor.Budget.Part.Reaction), DndEvent.Moved(fleeing.id, to, 0))
}
