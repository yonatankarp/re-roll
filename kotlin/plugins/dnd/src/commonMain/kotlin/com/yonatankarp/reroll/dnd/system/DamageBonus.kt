package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier

// Flat damage effects add to a creature's weapon attacks, as Rage Damage.

/**
 * What [this] creature's effects add to the first damage of its weapon attack [action]: each source's bonus once, for
 * the ability the attack is made with. A spell adds none, and so does a stat block's printed attack, which names no
 * ability.
 */
internal fun Actor.damageBonus(action: KnownAction.Id, rulebook: Rulebook): Int {
    val ability = attackAbility(action, rulebook) ?: return 0
    return effects.filter { it.modifier?.addedDamage != null }.distinctBy { it.source }
        .mapNotNull { it.modifier?.addedDamage }
        .filter { it.ability == ability }
        .sumOf { it.bonus }
}

/**
 * What the party's judge counts [this] creature's effects adding to a hit with [action]: every bonus to damage on it,
 * whatever ability the attack is made with, on any attack but a spell.
 */
internal fun Actor.likelyDamageBonus(action: KnownAction.Id): Int =
    if (action.isSpell) 0 else effects.mapNotNull { it.modifier?.addedDamage }.sumOf { it.bonus }

/** The ability [this] creature makes [action] with: its weapon's, Strength bare-handed; null for any other attack. */
private fun Actor.attackAbility(action: KnownAction.Id, rulebook: Rulebook): Ability? {
    val build = build ?: return null
    return when (action) {
        is KnownAction.Id.Wielded -> rulebook.weapon(action.weapon)?.abilityFor(build.abilities)
        is KnownAction.Id.Thrown -> rulebook.weapon(action.weapon)?.abilityFor(build.abilities)
        KnownAction.Id.UnarmedStrike -> Ability.Strength
        is KnownAction.Id.Printed, is KnownAction.Id.Cast -> null
    }
}

/** This modifier when it adds to damage; null for any other modifier. */
private val Modifier.addedDamage: Modifier.DamageBonus?
    get() = when (this) {
        is Modifier.DamageBonus -> this
        is Modifier.Adds, is Modifier.ArmorClassBase, is Modifier.ArmorClassBonus, is Modifier.MaxHpBonus,
        is Modifier.DamageAtTurnEnd, is Modifier.Resists, is Modifier.AdvantageOnChecksWith,
        is Modifier.AdvantageOnSavesWith, Modifier.NoSpells, Modifier.NoHealing, Modifier.OpenToTheNextAttack,
        Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack, Modifier.DisadvantageOnItsNextAttack,
        Modifier.Slowed, Modifier.CannotMove, Modifier.NoOpportunityAttacks,
        -> null
    }
