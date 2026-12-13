package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.sight.coverAgainst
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

/** The damage a failed save against [this] caster's spell that [damages] takes, at the caster's tier for a cantrip. */
fun Actor.saveDamageOf(damages: Spell.Resolution.Save.OnFail.Damages): Damage =
    damages.damageAt(CantripTier.at(checkNotNull(build) { "${id.value} casts no spell" }.level))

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
    val leaves = spell?.takeIf { !thrown.saved }?.let { riderOnAFailure(caster.id, it, rider, target) }
    val left = listOfNotNull(leaves).map { Occurrence.Own(DndEvent.EffectAdded(target, it)) }
    return reported + dealt(target, taken, critical = false, rulebook, dice) + left
}

/**
 * What [caster]'s [spell] leaves on [target] when it fails its save, besides the damage: its [rider], until the end of
 * the target's next turn. Nothing for a spell without one.
 */
private fun DndState.riderOnAFailure(
    caster: ActorId,
    spell: Spell.Id,
    rider: Spell.Resolution.Save.OnFail.Damages.Rider?,
    target: ActorId,
): ActiveEffect? {
    val modifier = when (rider) {
        Spell.Resolution.Save.OnFail.Damages.Rider.DisadvantageOnItsNextAttack -> Modifier.DisadvantageOnItsNextAttack
        null -> return null
    }
    return ActiveEffect(
        ActiveEffect.Source.ofSpell(spell), caster, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilEnded,
        nextTurnOf(target)?.copy(atItsTurnEnd = true),
    )
}
