package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent

/**
 * What this creature still has spent once a Short Rest's recharges leave [spent]: each feature that recovers slots and
 * has a use left gives back spent slots, the highest of level 5 or lower first, while their levels fit its budget, and
 * spends its use when any came back.
 */
internal fun Actor.slotsRecovered(spent: Actor.Spent, rulebook: Rulebook): Actor.Spent =
    build?.passives.orEmpty().mapNotNull { it.slotRecovery }.fold(spent) { left, recovery ->
        recovered(left, recovery, rulebook)
    }

private fun Actor.recovered(spent: Actor.Spent, recovery: Passive.SlotRecovery, rulebook: Rulebook): Actor.Spent {
    val numbers = numbers(rulebook)
    val uses = build?.features.orEmpty().firstNotNullOfOrNull { feature -> feature.uses?.takeIf { it.pool == recovery.pool } }
    val pool = Actor.Resource.of(recovery.pool.name)
    if (uses == null || spent[pool] >= uses.most(numbers)) return spent
    var budget = recovery.budget.evaluate(numbers)
    var left = spent
    for (level in HIGHEST_RECOVERED downTo 1) {
        val slot = Actor.Resource.SpellSlot(level)
        while (left[slot] > 0 && level <= budget) {
            left = left.restored(slot, DndEvent.ResourceRestored.Restoring.Uses(1))
            budget -= level
        }
    }
    return if (left == spent) spent else left.plus(pool, 1)
}

/** No slot above this level comes back. */
private const val HIGHEST_RECOVERED = 5

/** This feature when it recovers spell slots; null for any other. */
private val Passive.slotRecovery: Passive.SlotRecovery?
    get() = when (this) {
        is Passive.SlotRecovery -> this
        is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Darkvision,
        is Passive.Resistance, is Passive.SpeedBonus, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
        is Passive.SneakAttack, is Passive.BonusTactics, is Passive.CheckBonus, is Passive.SlotHealing,
        is Passive.PreparedSpells, is Passive.FreeCasts, is Passive.ArmorTraining, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, is Passive.CantripRider, Passive.MartialTraining,
        -> null
    }
