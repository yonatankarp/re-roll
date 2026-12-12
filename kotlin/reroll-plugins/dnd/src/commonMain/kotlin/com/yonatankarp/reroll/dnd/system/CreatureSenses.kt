package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * How far it sees without light: its stat block's printed senses, or the farthest Darkvision its features give, as its
 * species' or a drow's lineage's.
 */
internal fun Actor.senses(rulebook: Rulebook): Senses {
    val build = build ?: return statBlock(rulebook).senses()
    val darkvision = build.passives.mapNotNull { it.darkvisionFeet }
    return Senses(darkvision.maxOrNull() ?: 0, 0, 0)
}

/** How far this feature lets it see in the dark; null for any other feature. */
private val Passive.darkvisionFeet: Int?
    get() = when (this) {
        is Passive.Darkvision -> feet
        is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Resistance,
        is Passive.SpeedBonus, is Passive.AdvantageOnChecks, is Passive.RescuedCheck, is Passive.SneakAttack,
        is Passive.BonusTactics, is Passive.SlotRecovery, is Passive.CheckBonus, is Passive.SlotHealing,
        is Passive.PreparedSpells, is Passive.FreeCasts, is Passive.ArmorTraining, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, is Passive.CantripRider, Passive.MartialTraining,
        -> null
    }
