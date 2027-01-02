package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.equipment.armorClass
import com.yonatankarp.reroll.dnd.equipment.armorClassWithout
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A character as it plays: its build, what it has on and to hand, and the spells of its spellbook it has [prepared]
 * (with none named, those it prepares by default), with the numbers they give, which its formulas read: its
 * abilities, proficiency, spell save DC, class levels and scaling numbers. A hand may be held by something that is no
 * weapon, as a light burning in it ([aHandHeld]).
 */
class Character(
    private val build: CharacterBuild,
    equipped: List<Equipped>,
    prepared: List<Spell.Id>? = null,
    private val aHandHeld: Boolean = false,
) : Numbers {
    private val prepared: List<Spell.Id>? = prepared?.toList()

    private val armour: List<Armor> = equipped.mapNotNull { item ->
        when (item) {
            is Equipped.Worn -> item.armor
            is Equipped.Wielded, is Equipped.Held -> null
        }
    }

    private val shield: Shield? = equipped.mapNotNull { item ->
        when (item) {
            is Equipped.Held -> item.shield
            is Equipped.Wielded, is Equipped.Worn -> null
        }
    }.maxByOrNull { it.bonus }

    override val abilities: AbilityScores = build.abilities

    private val wielded: List<Equipped.Wielded> = equipped.mapNotNull { item ->
        when (item) {
            is Equipped.Wielded -> item
            is Equipped.Worn, is Equipped.Held -> null
        }
    }.distinctBy { it.id }

    /**
     * Whether Martial Arts' benefits may hold: no armour worn, no Shield held, and every weapon to hand a Monk weapon,
     * or none at all; the weaker reading of "wielding only Monk weapons", since a weapon to hand is one wielded here.
     */
    val unarmoredWithMonkWeapons: Boolean get() = martialArtsBar == null

    /** What bars Martial Arts' benefits now, the first of armour worn, a Shield held and a weapon to hand that is no Monk weapon; null when nothing does. */
    val martialArtsBar: MartialArtsBar? = when {
        armour.isNotEmpty() -> MartialArtsBar.Armour
        shield != null -> MartialArtsBar.Shield
        !wielded.all { it.weapon.isMonkWeapon } -> MartialArtsBar.NonMonkWeapon
        else -> null
    }

    /**
     * The die its Martial Arts rolls while its benefits hold: the sides its scaling number gives, the first feature's
     * of several; null without Martial Arts, outside its conditions, or for a number that is no die.
     */
    private val martialArtsDie: Die? = build.passives.filterIsInstance<Passive.MartialArts>()
        .firstNotNullOfOrNull { arts -> build.scaling[arts.die]?.let { sides -> Die.entries.find { it.sides == sides } } }
        ?.takeIf { unarmoredWithMonkWeapons }

    /** The ability its Unarmed Strike, Grapple and Shove use: Strength, or Dexterity when greater under Martial Arts. */
    val unarmedAbility: Ability =
        if (martialArtsDie != null && abilities[Ability.Dexterity].modifier > abilities[Ability.Strength].modifier) {
            Ability.Dexterity
        } else {
            Ability.Strength
        }

    /** The ability its attack with [action] is made with: a wielded or thrown weapon's, the Unarmed Strike's; else null. */
    fun attackAbility(action: KnownAction.Id): Ability? = when (action) {
        is KnownAction.Id.Wielded -> wieldedAbility(action.weapon)
        is KnownAction.Id.Thrown -> wieldedAbility(action.weapon)
        KnownAction.Id.UnarmedStrike -> unarmedAbility
        is KnownAction.Id.Printed, is KnownAction.Id.Cast -> null
    }

    private fun wieldedAbility(item: ContentId): Ability? =
        wielded.find { it.id == item }?.weapon?.abilityFor(abilities, dexterous = martialArtsDie != null)

    /** The proficiency bonus at the character's level, all its classes counted. */
    override val proficiency: Int = build.proficiency

    /**
     * The ability of the casting class with the most levels, the first taken of equals. A character with no casting
     * class who knows spells casts them with the ability chosen for its species' spells, or with none chosen, the best
     * of Intelligence, Wisdom and Charisma; one who knows none has none.
     */
    val spellAbility: Ability? = build.classes.filter { it.spellcastingAbility != null }
        .sortedByDescending { build.classLevels.getValue(it.id).value }
        .firstOrNull()?.spellcastingAbility
        ?: (build.originSpellAbility ?: build.abilities.bestMental()).takeIf { build.spellsWith(this.prepared).isNotEmpty() }

    /** The spellcasting ability's modifier, 0 with none. */
    val spellModifier: Int = spellAbility?.let { build.abilities[it].modifier } ?: 0

    /** 8 plus the proficiency bonus and the spellcasting ability's modifier. */
    override val spellSaveDc: Int = SPELL_SAVE_BASE + proficiency + spellModifier

    /** The proficiency bonus and the spellcasting ability's modifier. */
    val spellAttackBonus: Int = proficiency + spellModifier

    /**
     * The best Armor Class the armour worn gives (10 plus Dexterity without any, or a feature's own way without any, as
     * Unarmored Defense's, the Monk's only with no shield held), the shield's bonus with training in shields from any
     * class, and what features add while armour is worn.
     */
    val armorClass: Int = run {
        val unarmoredDefense = if (armour.isEmpty()) build.passives.filterIsInstance<Passive.UnarmoredDefense>() else emptyList()
        val defended = unarmoredDefense.filter { shield == null || it.withShield }
            .map { armorClassWithout(build.abilities, it.base, it.added, shield, build.armorTraining) }
        val worn = (
            armour.ifEmpty { listOf(null) }.map { armorClass(build.abilities, it, shield, build.armorTraining) } +
                defended
            ).max()
        val inArmor = if (armour.isEmpty()) 0 else build.passives.sumOf { it.summary.armorClassInArmor }
        worn + inArmor
    }

    /**
     * Its Armor Class with [base] plus its Dexterity modifier in place of the 10 of no armour, and the shield's bonus as
     * ever; null while it wears armour.
     */
    fun armorClassUnarmored(base: Int): Int? =
        if (armour.isEmpty()) armorClass(build.abilities, null, shield, build.armorTraining, base) else null

    /** Whether any armour worn is of a type neither its classes nor its features train it with. */
    val untrainedArmor: Boolean = build.untrainedIn(armour)

    /** The species' speed, 10 feet less in armour the character is too weak for, and never below 0. */
    val speed: Int = build.speedIn(armour)

    /**
     * The spells it knows and has prepared, in the order answered, which it can cast unless it wears armour it isn't
     * trained with.
     */
    val spells: List<Spell> = if (untrainedArmor) emptyList() else build.spellsWith(this.prepared)

    override val level: Int get() = build.level.value

    override fun classLevel(characterClass: ContentId): Int = build.classLevels[CharacterClass.Id(characterClass)]?.value ?: 0

    override fun scaling(key: ScalingKey): Int? = build.scaling[key]

    /**
     * Each cantrip rider its features give, in the order given, with the one cantrip it rides: of the cantrips it knows
     * that make a spell attack and were learned at the levels of the rider's class, the one whose dice come to most at
     * its tier over all its beams, the first known of equals. A cantrip its species, background, a feat or another
     * class gives is never ridden.
     */
    private val riders: List<Pair<Passive.CantripRider, Spell.Id>> = run {
        val tier = CantripTier.at(build.level)
        build.passives.filterIsInstance<Passive.CantripRider>().mapNotNull { rider ->
            val ofClass = build.spellsAnsweredAt(CharacterClass.Id(rider.list))
            spells.filter { it.isCantrip && it.resolves is Spell.Resolution.Attack && it.id in ofClass }
                .maxByOrNull { it.averageDamageAt(tier) }?.let { rider to it.id }
        }
    }

    /**
     * Each weapon to hand once, in the order carried, each throw right after its weapon, then the Unarmed Strike, then
     * each spell it can cast that makes a spell attack, in the order answered. A weapon is swung in both hands unless a
     * shield or something else is held, and a Two-Handed one not at all while a hand is held; while Martial Arts'
     * benefits hold, the weapons and the Unarmed Strike are made as it says. A cantrip deals the damage of its tier at
     * the character's level, with what its riders add.
     */
    val actions: List<KnownAction> = buildList {
        for (item in wielded.filterNot { aHandHeld && Weapon.Property.TwoHanded in it.weapon.properties }) {
            val proficient = Passive.MartialTraining in build.passives ||
                build.classes.any { it.weaponTraining.covers(item.weapon) }
            val swing = item.weapon.attack(build.abilities, proficient, twoHanded = shield == null && !aHandHeld, martialArtsDie)
            add(KnownAction(KnownAction.Id.Wielded(item.id), attackOf(swing), KnownAction.Cost.Action))
            item.weapon.thrown(build.abilities, proficient, martialArtsDie)?.let {
                add(KnownAction(KnownAction.Id.Thrown(item.id), attackOf(it), KnownAction.Cost.Action))
            }
        }
        val unarmed = attackOf(Weapon.unarmedStrike(build.abilities, martialArtsDie))
        add(KnownAction(KnownAction.Id.UnarmedStrike, unarmed, KnownAction.Cost.Action))
        val tier = CantripTier.at(build.level)
        for (spell in spells) {
            when (val resolves = spell.resolves) {
                is Spell.Resolution.Attack -> {
                    val ridden = riders.filter { (_, cantrip) -> cantrip == spell.id }.map { it.first }
                    val further = ridden.mapNotNull { it.range }.sumOf { it.evaluate(this@Character) }.takeIf { spell.range > TOUCH } ?: 0
                    val range = Attack.Range(spell.range + further, normal = null)
                    val damage = ridden.mapNotNull { it.damage }.fold(resolves.damageAt(tier)) { dealt, more ->
                        Damage(dealt.amount.adding(more), dealt.type)
                    }
                    val cast = Attack(spellAttackBonusFor(spell), listOf(damage), range)
                    val cost = if (spell.isCantrip) KnownAction.Cost.Action else KnownAction.Cost.ActionAndSpellSlot
                    add(KnownAction(KnownAction.Id.Cast(spell.id), cast, cost))
                }
                is Spell.Resolution.Save, is Spell.Resolution.Automatic -> Unit
            }
        }
    }

    /**
     * The spellcasting ability's modifier [spell] is cast with: a spell its species' traits or lineage give, with the
     * ability chosen for them, though its class knows it too; any other with [spellAbility].
     */
    private fun spellModifierFor(spell: Spell.Id): Int =
        build.originSpellAbility?.takeIf { spell in build.originSpells }?.let { build.abilities[it].modifier } ?: spellModifier

    /** The attack bonus [spell] is cast with, its ability as [spellModifierFor] takes it. */
    private fun spellAttackBonusFor(spell: Spell): Int = proficiency + spellModifierFor(spell.id)

    /** The spell save DC [spell] is cast with, its ability as [spellModifierFor] takes it. */
    fun spellSaveDcFor(spell: Spell.Id): Int = SPELL_SAVE_BASE + proficiency + spellModifierFor(spell)

    /**
     * A weapon's attack as an action: the proficiency bonus when proficient and the ability's modifier to hit, out to
     * the weapon's reach or range.
     */
    private fun attackOf(attack: Weapon.Attack) = Attack(
        (if (attack.proficient) proficiency else 0) + build.abilities[attack.ability].modifier,
        listOf(attack.damage),
        Attack.Range(attack.range, attack.normalRange),
    )

    /** Something a character has on and to hand, not stowed. */
    sealed interface Equipped {
        /** A weapon, named by its content, as its actions are. */
        class Wielded(val id: ContentId, val weapon: Weapon) : Equipped

        class Worn(val armor: Armor) : Equipped

        class Held(val shield: Shield) : Equipped
    }
}

private const val SPELL_SAVE_BASE = 8

/** The feet of a touch, which no rider stretches. */
private const val TOUCH = 5
