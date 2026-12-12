package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Character
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.content.ContentId

// A creature's numbers in play: a character's from its build and the gear at hand, a monster's from its stat block.

/** What this creature has at hand: what it carries, less one copy for each item stowed. */
fun Actor.atHand(): List<ContentId> {
    val atHand = inventory.items.toMutableList()
    inventory.stowed.forEach { atHand.remove(it) }
    return atHand
}

/** The armour this creature wears: the armour among what it has at hand. */
internal fun Actor.armourWorn(rulebook: Rulebook): List<Armor> = atHand().mapNotNull(rulebook::armor)

/** The character it plays, with the weapons, armour and shields it has at hand; null for a creature with no build. */
private fun Actor.character(rulebook: Rulebook): Character? = build?.let { build ->
    Character(
        build,
        atHand().mapNotNull { item ->
            rulebook.weapon(item)?.let { Character.Equipped.Wielded(item, it) }
                ?: rulebook.armor(item)?.let { Character.Equipped.Worn(it) }
                ?: rulebook.shield(item)?.let { Character.Equipped.Held(it) }
        },
    )
}

/** Its stat block: it has no character, so it is a monster. */
internal fun Actor.statBlock(rulebook: Rulebook): Monster {
    val statBlock = checkNotNull(monster) { "${id.value} is neither a character nor a monster" }
    return checkNotNull(rulebook.monster(statBlock)) { "No stat block for $statBlock" }
}

/** The actions it knows: its character's with its gear at hand, or its stat block's. */
fun Actor.knownActions(rulebook: Rulebook): List<KnownAction> =
    character(rulebook)?.actions ?: statBlock(rulebook).stats().actions

/**
 * Its Armor Class: its character's in its gear at hand, or its stat block's; for a character wearing no armour, the
 * better of that and each base its effects give it, as Mage Armor's. Then what its effects raise it by, once for each
 * source however many such effects that source leaves, as two clerics' Shield of Faith raise it by 2 between them.
 */
fun Actor.armorClass(rulebook: Rulebook): Int {
    val character = character(rulebook)
    val own = character?.armorClass ?: statBlock(rulebook).stats().armorClass
    val modifiers = effects.mapNotNull { it.modifier }
    val bases = modifiers.mapNotNull { it.armorClassBase }.mapNotNull { character?.armorClassUnarmored(it) }
    val raised = effects.filter { it.modifier?.armorClassBonus != null }.distinctBy { it.source }
        .sumOf { it.modifier?.armorClassBonus ?: 0 }
    return (bases + own).max() + raised + itemBonus(Item.Bonus.To.ArmorClass, rulebook)
}

/**
 * What the magic items this creature has at hand add [to] its numbers: each item once, however many it carries, and
 * one that needs attunement only while it is attuned to it.
 */
internal fun Actor.itemBonus(to: Item.Bonus.To, rulebook: Rulebook): Int =
    atHand().distinct().filter { rulebook.item(it)?.attunement != true || it in attuned }
        .sumOf { rulebook.item(it)?.bonusTo(to) ?: 0 }

/** The lowest d20 its attack rolls land as Critical Hits on: a 20, or less with a feature such as Improved Critical. */
internal val Actor.criticalFrom: D20Face
    get() = build?.passives.orEmpty().mapNotNull { passive ->
        when (passive) {
            is Passive.CriticalRange -> passive.from
            is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
            Passive.TwoWeaponFighting,
            is Passive.InspirationAfterRest, Passive.InitiativeAdvantage, Passive.InitiativeSwap, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
            is Passive.SneakAttack, is Passive.BonusTactics, Passive.JumpsByDexterity, Passive.ClimbSpeed,
            is Passive.SlotRecovery, Passive.PotentCantrip,
            is Passive.CantripRider, is Passive.CheckBonus, Passive.MartialTraining, is Passive.SlotHealing, is Passive.PreparedSpells, is Passive.FreeCasts,
            is Passive.ArmorTraining,
            is Passive.Darkvision, is Passive.Resistance, is Passive.SpeedBonus, Passive.HitPointPerLevel,
            -> null
        }
    }.fold(D20Face.TWENTY) { lowest, from -> minOf(lowest, from) }

/** [this] creature's spellcasting ability modifier: 0 for one without a character, or with no spellcasting ability. */
fun Actor.spellModifier(rulebook: Rulebook): Int = character(rulebook)?.spellModifier ?: 0

/** [this] creature's spellcasting ability: null for one without a character, or with no spells to cast. */
fun Actor.spellAbility(rulebook: Rulebook): Ability? = character(rulebook)?.spellAbility

/**
 * Its maximum Hit Points: its character's, or its stat block's, raised by what its effects add, once for each source
 * however many such effects that source leaves.
 */
fun Actor.maxHp(rulebook: Rulebook): Int {
    val own = build?.maxHp ?: statBlock(rulebook).stats().maxHp
    val raised = effects.filter { it.modifier?.maxHpBonus != null }.distinctBy { it.source }
        .sumOf { it.modifier?.maxHpBonus ?: 0 }
    return own + raised
}

/**
 * How it takes damage: a stat block's printed defences, or the Resistances a character's features give, as a dwarf's
 * to Poison, with the Resistances its effects give, as Rage's, and Resistance to everything while Petrified.
 */
internal fun Actor.damageResponse(rulebook: Rulebook): DamageResponse {
    val own = build?.let { character ->
        DamageResponse.None.resisting(character.passives.mapNotNull { it.resisted }.toSet())
    } ?: statBlock(rulebook).damageResponse
    val affected = own.resisting(effects.mapNotNull { it.modifier?.resisted }.toSet())
    return if (has(Condition.Petrified)) affected.resistingAll() else affected
}

/** What its damage formulas read: its stat block's numbers, or its character's. */
fun Actor.numbers(rulebook: Rulebook): Numbers = character(rulebook)?.numbers ?: statBlock(rulebook).stats()

/**
 * The attacks one choice of [action] makes: a stat block's Multiattack routine for it, or its Multiattack's count of
 * it; a character's one attack (Extra Attack is not played yet), or a spell attack's every beam at its tier, all at the
 * one target.
 */
internal fun Actor.routineOf(action: KnownAction.Id, rulebook: Rulebook): List<KnownAction.Id> {
    if (build != null) return List(beamsOf(action)) { action }
    val stats = statBlock(rulebook).stats()
    return stats.routines?.get(action) ?: List(stats.multiattack) { action }
}

/** How many beams a character's [action] makes: a spell attack's at the character's tier, else one. */
internal fun Actor.beamsOf(action: KnownAction.Id): Int =
    build?.let { built -> spellOf(action)?.beamsAt(CantripTier.at(built.level)) } ?: 1

/** The spells it can cast, in the order its character knows them: none for a stat block. */
fun Actor.spells(rulebook: Rulebook): List<Spell> = character(rulebook)?.spells.orEmpty()

/** The Armor Class this modifier sets as a base; null for any other modifier. */
private val Modifier.armorClassBase: Int?
    get() = when (this) {
        is Modifier.ArmorClassBase -> base
        is Modifier.Adds, is Modifier.ArmorClassBonus, is Modifier.MaxHpBonus, is Modifier.DamageAtTurnEnd,
        Modifier.NoHealing, Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack,
        Modifier.NoOpportunityAttacks, Modifier.DisadvantageOnItsNextAttack, Modifier.Slowed, Modifier.CannotMove, Modifier.Halted, is Modifier.Resists, is Modifier.Marked,
        is Modifier.DamageBonus, is Modifier.AdvantageOnChecksWith, is Modifier.AdvantageOnSavesWith, Modifier.NoSpells, is Modifier.AdvantageOnSpellAttacksOf, is Modifier.SpellSaveDcBonusFor,
        -> null
    }

/** What this modifier adds to Armor Class; null for any other modifier. */
private val Modifier.armorClassBonus: Int?
    get() = when (this) {
        is Modifier.ArmorClassBonus -> bonus
        is Modifier.Adds, is Modifier.ArmorClassBase, is Modifier.MaxHpBonus, is Modifier.DamageAtTurnEnd,
        Modifier.NoHealing, Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack,
        Modifier.NoOpportunityAttacks, Modifier.DisadvantageOnItsNextAttack, Modifier.Slowed, Modifier.CannotMove, Modifier.Halted, is Modifier.Resists, is Modifier.Marked,
        is Modifier.DamageBonus, is Modifier.AdvantageOnChecksWith, is Modifier.AdvantageOnSavesWith, Modifier.NoSpells, is Modifier.AdvantageOnSpellAttacksOf, is Modifier.SpellSaveDcBonusFor,
        -> null
    }

/** What this modifier adds to the Hit Point maximum; null for any other modifier. */
private val Modifier.maxHpBonus: Int?
    get() = when (this) {
        is Modifier.MaxHpBonus -> bonus
        is Modifier.Adds, is Modifier.ArmorClassBase, is Modifier.ArmorClassBonus, is Modifier.DamageAtTurnEnd,
        Modifier.NoHealing, Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack,
        Modifier.NoOpportunityAttacks, Modifier.DisadvantageOnItsNextAttack, Modifier.Slowed, Modifier.CannotMove, Modifier.Halted, is Modifier.Resists, is Modifier.Marked,
        is Modifier.DamageBonus, is Modifier.AdvantageOnChecksWith, is Modifier.AdvantageOnSavesWith, Modifier.NoSpells, is Modifier.AdvantageOnSpellAttacksOf, is Modifier.SpellSaveDcBonusFor,
        -> null
    }

/** The damage type this modifier resists; null for any other modifier. */
private val Modifier.resisted: DamageType?
    get() = when (this) {
        is Modifier.Resists -> type
        is Modifier.Adds, is Modifier.ArmorClassBase, is Modifier.ArmorClassBonus, is Modifier.MaxHpBonus,
        is Modifier.DamageAtTurnEnd, is Modifier.DamageBonus, is Modifier.Marked, is Modifier.AdvantageOnChecksWith,
        is Modifier.AdvantageOnSavesWith, Modifier.NoSpells, is Modifier.AdvantageOnSpellAttacksOf, is Modifier.SpellSaveDcBonusFor, Modifier.NoHealing, Modifier.OpenToTheNextAttack,
        Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack, Modifier.DisadvantageOnItsNextAttack,
        Modifier.Slowed, Modifier.CannotMove, Modifier.Halted, Modifier.NoOpportunityAttacks,
        -> null
    }

/** The damage type this feature resists; null for any other feature. */
private val Passive.resisted: DamageType?
    get() = when (this) {
        is Passive.Resistance -> type
        is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Darkvision,
        is Passive.SpeedBonus, is Passive.AdvantageOnChecks, is Passive.RescuedCheck, is Passive.SneakAttack,
        is Passive.BonusTactics, is Passive.SlotRecovery, is Passive.CheckBonus, is Passive.SlotHealing,
        is Passive.PreparedSpells, is Passive.FreeCasts, is Passive.ArmorTraining, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, is Passive.CantripRider, Passive.MartialTraining,
        -> null
    }
