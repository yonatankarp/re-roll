package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.equipment.armorClass
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.kernel.content.ContentId

/** A character as it plays: its build, its species, and what it has on and to hand, with the numbers they give. */
class Character(private val build: CharacterBuild, private val species: Species, equipped: List<Equipped>) {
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

    /** What every class of the character trains it with, together. */
    private val training = build.classes.map { it.armorTraining }.reduce { all, next -> all + next }

    private val level = Level.of(build.classLevels.values.sumOf { it.value })

    /** The proficiency bonus at the character's level, all its classes counted. */
    val proficiency: Int = level.proficiencyBonus

    /**
     * The ability of the casting class with the most levels, the first taken of equals. A character with no casting
     * class who knows spells casts them with the best of Intelligence, Wisdom and Charisma; one who knows none has none.
     */
    val spellAbility: Ability? = build.classes.filter { it.spellcastingAbility != null }
        .sortedByDescending { build.classLevels.getValue(it.id).value }
        .firstOrNull()?.spellcastingAbility
        ?: build.abilities.bestMental().takeIf { build.spells.isNotEmpty() }

    private val spellModifier: Int = spellAbility?.let { build.abilities[it].modifier } ?: 0

    /** 8 plus the proficiency bonus and the spellcasting ability's modifier. */
    val spellSaveDc: Int = SPELL_SAVE_BASE + proficiency + spellModifier

    /** The proficiency bonus and the spellcasting ability's modifier. */
    val spellAttackBonus: Int = proficiency + spellModifier

    /**
     * The best Armor Class the armour worn gives (10 plus Dexterity without any), the shield's bonus with training in
     * shields from any class, and what features add while armour is worn.
     */
    val armorClass: Int = run {
        val worn = armour.ifEmpty { listOf(null) }.maxOf { armorClass(build.abilities, it, shield, training) }
        val inArmor = if (armour.isEmpty()) 0 else build.passives.sumOf { passive ->
            when (passive) {
                is Passive.ArmorClassInArmor -> passive.bonus
            }
        }
        worn + inArmor
    }

    /** Whether any armour worn is of a type no class of the character trains it with. */
    val untrainedArmor: Boolean = armour.any { !training.covers(it) }

    /** The species' speed, 10 feet less in armour the character is too weak for, and never below 0. */
    val speed: Int =
        maxOf(0, species.speed - if (armour.any { it.slows(build.abilities[Ability.Strength]) }) SLOWED else 0)

    /**
     * Each weapon to hand once, in the order carried, each throw right after its weapon, then the Unarmed Strike, then
     * each spell known in the order answered, unless the character wears armour it isn't trained with. A weapon is
     * swung in both hands unless a shield is held; a cantrip deals the damage of its tier at the character's level.
     */
    val actions: List<KnownAction> = buildList {
        val wielded = equipped.mapNotNull { item ->
            when (item) {
                is Equipped.Wielded -> item
                is Equipped.Worn, is Equipped.Held -> null
            }
        }.distinctBy { it.id }
        for (item in wielded) {
            val proficient = build.classes.any { it.weaponTraining.covers(item.weapon) }
            val swing = item.weapon.attack(build.abilities, proficient, twoHanded = shield == null)
            add(KnownAction(KnownAction.Id.Wielded(item.id), attackOf(swing)))
            item.weapon.thrown(build.abilities, proficient)?.let {
                add(KnownAction(KnownAction.Id.Thrown(item.id), attackOf(it)))
            }
        }
        add(KnownAction(KnownAction.Id.UnarmedStrike, attackOf(Weapon.unarmedStrike(build.abilities))))
        if (!untrainedArmor) {
            val tier = CantripTier.at(level)
            for (spell in build.spells) {
                add(KnownAction(KnownAction.Id.Cast(spell.id), Attack(spellAttackBonus, listOf(spell.damageAt(tier)))))
            }
        }
    }

    /** A weapon's attack as an action: the proficiency bonus when proficient and the ability's modifier to hit. */
    private fun attackOf(attack: Weapon.Attack) = Attack(
        (if (attack.proficient) proficiency else 0) + build.abilities[attack.ability].modifier,
        listOf(attack.damage),
    )

    /** Something a character has on and to hand, not stowed. */
    sealed interface Equipped {
        /** A weapon, named by its content, as its actions are. */
        class Wielded(val id: ContentId, val weapon: Weapon) : Equipped

        class Worn(val armor: Armor) : Equipped

        class Held(val shield: Shield) : Equipped
    }
}

private const val SLOWED = 10

private const val SPELL_SAVE_BASE = 8
