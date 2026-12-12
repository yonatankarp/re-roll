package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * [target] healed by [caster]'s spell cast [levelsAbove] its own level with the [slot] spent, as its [healing] says: the
 * dice, the caster's spellcasting ability modifier, and what its features add to healing cast with a slot, at most the
 * Hit Points it has room for (a dying one's from 0), and reported even when there is no room. Nothing, and no dice, for
 * a creature that can't regain Hit Points.
 */
internal fun DndState.healedBy(
    caster: Actor,
    healing: Spell.Resolution.Automatic.Healing,
    levelsAbove: Int,
    slot: Spell.Level?,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
): List<DndEvent> {
    val healed = actors.getValue(target)
    if (healed.cannotHeal) return emptyList()
    val room = maxOf(0, healed.maxHp(rulebook) - maxOf(healed.hp, 0))
    val rolled = healing.diceAbove(levelsAbove).roll(dice, times = 1) + caster.spellModifier(rulebook) +
        caster.slotHealing(slot, rulebook)
    return listOf(DndEvent.Healed(target, minOf(maxOf(0, rolled), room)))
}

/** What [this] caster's features add to healing cast with [slot], as Disciple of Life's 2 and the slot's level. */
private fun Actor.slotHealing(slot: Spell.Level?, rulebook: Rulebook): Int {
    if (slot == null) return 0
    return build?.passives.orEmpty().mapNotNull { it.slotHealing }
        .sumOf { it.bonus.evaluate(numbers(rulebook)) + slot.value }
}

/**
 * [target] toughened by [caster]'s [spell] cast with the [slot] spent: its Hit Point maximum rises by the [toughness]'s
 * points until the fight ends, then it regains as many, and what the caster's features add to healing cast with a slot,
 * at most the room the raised maximum leaves (a dying one's from 0), reported even when there is none. A creature that
 * can't regain Hit Points has its maximum raised all the same.
 */
internal fun DndState.toughened(
    caster: Actor,
    spell: Spell,
    toughness: Spell.Resolution.Automatic.Toughness,
    slot: Spell.Level?,
    target: ActorId,
    rulebook: Rulebook,
): List<DndEvent> {
    val source = ActiveEffect.Source.of(KnownAction.Id.Cast(spell.id).key)
    val effect = ActiveEffect(source, caster.id, ActiveEffect.What.Changes(Modifier.MaxHpBonus(toughness.points)), ActiveEffect.Lasts.UntilEnded)
    val raised = DndEvent.EffectAdded(target, effect)
    val toughened = apply(raised).actors.getValue(target)
    if (toughened.cannotHeal) return listOf(raised)
    val room = maxOf(0, toughened.maxHp(rulebook) - maxOf(toughened.hp, 0))
    return listOf(raised, DndEvent.Healed(target, minOf(toughness.points + caster.slotHealing(slot, rulebook), room)))
}

/** This feature when it adds to healing cast with a slot; null for any other. */
private val Passive.slotHealing: Passive.SlotHealing?
    get() = when (this) {
        is Passive.SlotHealing -> this
        is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Darkvision,
        is Passive.Resistance, is Passive.SpeedBonus, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
        is Passive.SneakAttack, is Passive.BonusTactics, is Passive.SlotRecovery, is Passive.CheckBonus,
        is Passive.PreparedSpells, is Passive.FreeCasts, is Passive.ArmorTraining, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, is Passive.CantripRider, Passive.MartialTraining,
        -> null
    }
