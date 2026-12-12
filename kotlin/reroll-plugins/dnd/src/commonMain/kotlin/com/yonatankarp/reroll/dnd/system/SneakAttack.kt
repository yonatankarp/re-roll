package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// Sneak Attack: the rogue's extra dice on a hit, once a turn.

/**
 * The Sneak Attack [attacker]'s hit with [action] on [target], rolled with [edge], deals: none once it has dealt one
 * since its turn began, none with anything but a Finesse or Ammunition weapon, and otherwise one when the roll had
 * Advantage, or had no Disadvantage and an ally of the attacker who is up and not Incapacitated stands beside the
 * target. It may be dealt on another creature's turn, as with an Opportunity Attack.
 */
internal fun DndState.sneakAttack(
    attacker: Actor,
    action: KnownAction.Id,
    target: Actor,
    edge: Edge,
    rulebook: Rulebook,
): Passive.SneakAttack? {
    val sneak = attacker.build?.passives.orEmpty().firstNotNullOfOrNull { it.sneakAttack } ?: return null
    if (SNEAK_ATTACK in attacker.usedThisTurn || !carriesSneakDice(action, rulebook)) return null
    val opened = when (edge) {
        Edge.Advantage -> true
        Edge.Disadvantage -> false
        Edge.None -> attacker.alliesOf(this).any { ally ->
            !ally.isDown && !ally.isIncapacitated && feetBetween(ally, target) <= BESIDE
        }
    }
    return sneak.takeIf { opened }
}

/** Whether [action] is an attack with a weapon that has the Finesse or the Ammunition property, thrown or not. */
private fun carriesSneakDice(action: KnownAction.Id, rulebook: Rulebook): Boolean {
    val weapon = when (action) {
        is KnownAction.Id.Wielded -> rulebook.weapon(action.weapon)
        is KnownAction.Id.Thrown -> rulebook.weapon(action.weapon)
        is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
    }
    return weapon != null && weapon.properties.any { it in SNEAKING_PROPERTIES }
}

private val SNEAKING_PROPERTIES = setOf(Weapon.Property.Finesse, Weapon.Property.Ammunition)

/** The mark of Sneak Attack dealt, once a turn. */
internal val SNEAK_ATTACK = Actor.TurnMark.of("sneak-attack")

private const val BESIDE = 5

/** This feature when it is Sneak Attack; null for any other. */
private val Passive.sneakAttack: Passive.SneakAttack?
    get() = when (this) {
        is Passive.SneakAttack -> this
        is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Darkvision,
        is Passive.Resistance, is Passive.SpeedBonus, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
        is Passive.BonusTactics, is Passive.SlotRecovery, is Passive.CheckBonus, is Passive.SlotHealing,
        is Passive.PreparedSpells, is Passive.FreeCasts, is Passive.ArmorTraining, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, is Passive.CantripRider, Passive.MartialTraining,
        -> null
    }
