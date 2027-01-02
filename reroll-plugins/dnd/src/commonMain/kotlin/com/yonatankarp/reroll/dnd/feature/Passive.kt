package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId

/** Something a feature does all the time, without being used. */
sealed interface Passive {
    /** What it adds to the numbers its character's passives fold together. */
    val summary: PassiveSummary

    /** A bonus to Armor Class while wearing armour of any type, as the Defense fighting style's +1. */
    data class ArmorClassInArmor(val bonus: Int) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary(armorClassInArmor = bonus)
    }

    /**
     * While wearing no armour, a base Armor Class of [base] plus the modifiers of [added], as Unarmored Defense's 10 plus
     * the Dexterity and Constitution modifiers; while a Shield is held too only [withShield], as the Barbarian's and not
     * the Monk's.
     */
    data class UnarmoredDefense(val base: Int, val added: List<Ability>, val withShield: Boolean) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** The proficiency bonus added to Initiative, as Alert's. */
    data object ProficiencyToInitiative : Passive {
        override val summary: PassiveSummary get() = PassiveSummary(proficiencyToInitiative = true)
    }

    /** Once a turn, a weapon's damage dice are rolled twice and the higher kept, as the Savage Attacker feat's. */
    data object SavageAttacker : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Heroic Inspiration as each [rest] ends, as a human's Resourceful trait gives after a Long Rest. */
    data class InspirationAfterRest(val rest: Rest) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Attack rolls land as Critical Hits on a d20 of [from] or more, as Improved Critical's 19. */
    data class CriticalRange(val from: D20Face) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary(criticalFrom = from)
    }

    /** The extra attack with a Light weapon in the other hand keeps the ability modifier, as Two-Weapon Fighting's. */
    data object TwoWeaponFighting : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Darkvision reaching [feet], as a dragonborn's 60 feet. */
    data class Darkvision(val feet: Int) : Passive {
        init {
            require(feet >= 1) { "Darkvision reaches at least 1 foot, not $feet" }
        }

        override val summary: PassiveSummary get() = PassiveSummary(darkvision = feet)
    }

    /** Resistance to damage of [type], as a dwarf's to Poison. */
    data class Resistance(val type: DamageType) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary(resists = type)
    }

    /** [feet] more Speed, as a wood elf's 5. */
    data class SpeedBonus(val feet: Int) : Passive {
        init {
            require(feet >= 1) { "A Speed bonus is at least 1 foot, not $feet" }
        }

        override val summary: PassiveSummary get() = PassiveSummary(speed = feet)
    }

    /** [bonus] more feet of Speed while its bearer wears nothing it is [lostIn], as Fast Movement's and Unarmored Movement's. */
    data class UnburdenedSpeed(val bonus: Formula, val lostIn: LostIn) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING

        /** What its bearer loses the bonus in: Heavy armour, as a barbarian, or any armour or a Shield, as a monk. */
        enum class LostIn { HeavyArmour, ArmourOrShield }
    }

    /** One more Hit Point maximum for each character level, as Dwarven Toughness gives. */
    data object HitPointPerLevel : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Disadvantage on some rolls while in the light that harms it, as Sunlight Sensitivity gives. */
    data class LightSensitive(val sensitivity: LightSensitivity) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Initiative rolled with Advantage, as Remarkable Athlete gives. */
    data object InitiativeAdvantage : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * Right after Initiative is rolled, the player may swap Initiative with a willing ally, as Alert's Initiative
     * Swap.
     */
    data object InitiativeSwap : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * Before it rolls a D20 Test of one of [tests], it may spend a use of [spends] for Advantage on it, as Lucky's Luck
     * Points; or, where [tests] holds [Test.Attacked], before a foe's attack roll against it, to give that roll
     * Disadvantage.
     */
    data class Lucky(val spends: Pool, val tests: Set<Test>) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING

        /**
         * A D20 Test a Luck Point is spent on: the bearer's own saving throw, ability check or attack roll, or an attack
         * roll a foe makes against it ([Attacked]).
         */
        enum class Test { Save, Check, Attack, Attacked }
    }

    /**
     * When a foe's attack roll hits it, it may make the foe roll again with its Reaction, spending a use of [spends],
     * where [seen] only a foe it can see, as Second Chance.
     */
    data class RollAgain(val spends: Pool, val seen: Boolean) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * When a foe within [feet] (one it sees, where [seen]) deals it damage, it may strike back at that foe alone with its
     * Reaction, spending a use of [spends] where there is one: [does] it, as Storm's Thunder and Retaliation.
     */
    data class StrikeBack(val spends: Pool?, val feet: Int, val seen: Boolean, val does: Does) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING

        init {
            require(feet >= 1) { "A strike back reaches at least 1 foot, not $feet" }
        }

        /** What striking back does to the foe. */
        sealed interface Does {
            /** [dice] of [type] damage, as Storm's Thunder's 1d8 Thunder. */
            data class Damage(val dice: DiceExpression, val type: DamageType) : Does

            /** One melee attack with a weapon or an Unarmed Strike, as Retaliation's. */
            data object Attack : Does
        }
    }

    /**
     * When an attacker it can see hits it with an attack roll, it may take its Reaction to halve that attack's damage
     * against it, rounded down, as Uncanny Dodge: the damage rolled, before its resistances and the like.
     */
    data object HalvesAHit : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * When an attack roll hits it with damage that includes a type it is taken [against] (any, where that is empty),
     * seen or not, it may take its Reaction to cut that attack's total damage against it by [amount], rolled, as
     * Deflect Attacks: the damage rolled, before its resistances and the like.
     */
    class CutsAHit(val amount: Amount, against: Set<DamageType>) : Passive {
        val against: Set<DamageType> = against.toSet()

        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * In place of the cut the feature [of] gives ([CutsAHit]), [cut], still offered as that feature's Reaction, as Deflect
     * Energy's cut against any type of damage in place of Deflect Attacks': one Reaction offered, never two.
     */
    class ReplacesACut(val of: Feature.Id, val cut: CutsAHit) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * Once its attack roll hits a target within [feet], before the damage is rolled, it may spend a use of [spends] to do
     * each of [does] to the target, one no larger than [largest] where it says, as Fire's Burn's 1d10 Fire damage and
     * Hill's Tumble's Prone; what it does besides damage only once the hit deals the target some.
     */
    class HitRider(val spends: Pool, does: List<Does>, val largest: Size?, val feet: Int) : Passive {
        val does: List<Does> = does.toList()
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING

        init {
            require(this.does.isNotEmpty()) { "A feature used on a hit does something" }
            require(feet >= 1) { "A feature used on a hit reaches at least 1 foot, not $feet" }
        }

        /** What it does to the target. */
        sealed interface Does {
            /** [dice] of [type] damage, dealt with the hit's own and rolled twice over on a Critical Hit. */
            data class Damage(val dice: DiceExpression, val type: DamageType) : Does

            /** Its Speed is 10 feet less until the user's next turn starts, as Frost's Chill's. */
            data object Slowed : Does

            /** It has the Prone condition. */
            data object Prone : Does
        }
    }

    /** Checks with [skill] rolled with Advantage, as Remarkable Athlete's Athletics. */
    data class AdvantageOnChecks(val skill: Skill) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * A failed check gets [dice] added when their highest could make it, for a use of the feature counted in [pool], as
     * Tactical Mind's 1d10 for a use of Second Wind. The use is kept when the check still fails.
     */
    data class RescuedCheck(val dice: DiceExpression, val pool: Pool) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * Once a turn, [dice] more damage on a hit with a Finesse or Ammunition weapon rolled with Advantage, or at a target
     * an ally stands beside, as Sneak Attack's d6s, as many as the rogue's sneakAttackD6 number.
     */
    class SneakAttack(val dice: Amount.Rolled) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Once a turn, [dice] more damage on a hit with a weapon at a creature missing any of its Hit Points, as Colossus Slayer's 1d8. */
    data class WoundedFoeDamage(val dice: DiceExpression) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** The mark its bearer's [spell] leaves deals [dice] in place of the spell's own, as Foe Slayer's d10 for Hunter's Mark. */
    data class MarkDice(val spell: Spell.Id, val dice: DiceExpression) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Proficiency in the saving throws of the [abilities], beside those of its bearer's class, as Slippery Mind's. */
    class SaveProficiency(abilities: Set<Ability>) : Passive {
        val abilities: Set<Ability> = abilities.toSet()

        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** A level of Exhaustion lost as its bearer finishes a Short Rest, as Tireless. */
    data object ShortRestEasesExhaustion : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** The [tactics] it can take with its Bonus Action, as Cunning Action's Dash, Disengage and Hide. */
    class BonusTactics(tactics: Set<Tactic>) : Passive {
        val tactics: Set<Tactic> = tactics.toSet()

        override val summary: PassiveSummary get() = PassiveSummary(bonusTactics = tactics)
    }

    /** A Long Jump by the higher of its Strength and Dexterity scores, as Second-Story Work gives. */
    data object JumpsByDexterity : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** A Climb Speed equal to its Speed, as Second-Story Work gives. */
    data object ClimbSpeed : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Moving through other creatures' spaces by its [passage], as Halfling Nimbleness lets a halfling. */
    data class MovesThrough(val passage: Passage) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** A Swim Speed equal to its Speed, as Roving gives. */
    data object SwimSpeed : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Breathing underwater, as Gift of the Depths lets its warlock. */
    data object WaterBreathing : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * As a Short Rest ends, spent spell slots of level 5 or lower come back, the highest first, while their levels add
     * up to no more than [budget], for a use of the feature counted in [pool], as Arcane Recovery's half the Wizard
     * level rounded up. The use is kept when no slot comes back.
     */
    class SlotRecovery(val budget: Formula, val pool: Pool) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * Martial Arts: while its character wears no armour, holds no Shield and wields only Monk weapons, its Unarmed
     * Strikes and Monk weapons use the better of Strength and Dexterity, and roll at least a die of the sides its [die]
     * scaling number gives (the martialArtsDie of the Monk table), as do its Grapple and Shove DCs.
     */
    data class MartialArts(val die: ScalingKey) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** A cantrip's spell attack that misses still deals half its damage, as the Evoker's Potent Cantrip. */
    data object PotentCantrip : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * What it adds to one cantrip of the class [list], one learned at that class's levels, that makes a spell attack and
     * whose dice come to most over all its beams, the first known of equals: [damage] to its first damage, and [range]
     * feet to a range beyond a touch.
     */
    class CantripRider(val list: ContentId, val damage: Formula?, val range: Formula?) : Passive {
        init {
            require(damage != null || range != null) { "A cantrip rider adds damage, range, or both" }
        }

        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** [bonus] added to checks with [skill], as Thaumaturge's Wisdom modifier, at least 1, on Arcana and Religion. */
    class CheckBonus(val skill: Skill, val bonus: Formula) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Proficiency with the [tools], by their ids, as a feat's Cook's Utensils. */
    class ToolProficiency(tools: Set<ContentId>) : Passive {
        val tools: Set<ContentId> = tools.toSet()

        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Proficiency with every weapon, as Protector's Martial weapon training. */
    data object MartialTraining : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Its attacks [with] these are magical, so a defence held only against nonmagical attacks does not count against them. */
    data class MagicalAttacks(val with: Scope) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING

        /**
         * The attacks made magical: with any weapon, an Unarmed Strike, its natural weapons (its stat block's own
         * attacks), a weapon that fires ammunition, or a bow's arrows.
         */
        enum class Scope { Weapons, UnarmedStrike, NaturalWeapons, Ammunition, BowArrows }
    }

    /**
     * Any Spell Scroll can be read, whoever's list its spell is on: a cantrip or level 1 spell reliably, a higher one
     * after an Intelligence (Arcana) check, as Use Magic Device's Scrolls.
     */
    data object AnyScroll : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Attunement to as many as [count] magic items at once, in place of three, as Use Magic Device's Attunement. */
    data class AttunementSlots(val count: Int) : Passive {
        init {
            require(count >= 1) { "A creature attunes to at least one item, not $count" }
        }

        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** A healing spell cast with a slot heals [bonus] more and the slot's level, as Disciple of Life's 2. */
    class SlotHealing(val bonus: Formula) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * The [spells] always prepared, as the Life Domain's Bless and Cure Wounds from Cleric level 3, or always known, as
     * a tiefling's infernal legacy's Fire Bolt.
     */
    class PreparedSpells(spells: List<Spell>) : Passive {
        val spells: List<Spell> = spells.toList()

        override val summary: PassiveSummary get() = PassiveSummary(preparedSpells = spells)
    }

    /** The [spells] may be cast without a slot, each cast spending a use counted in [pool], as Favored Enemy's Hunter's Mark. */
    class FreeCasts(val pool: Pool, spells: Set<Spell.Id>) : Passive {
        val spells: Set<Spell.Id> = spells.toSet()

        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Training with armour of the [types], as Protector's Heavy armour training. */
    class ArmorTraining(types: Set<Armor.Type>) : Passive {
        val types: Set<Armor.Type> = types.toSet()

        override val summary: PassiveSummary get() = PassiveSummary(armorTraining = types)
    }

    /**
     * Advantage on saving throws of the [abilities], and only while not Incapacitated where [unlessIncapacitated], as
     * Danger Sense's Dexterity saves.
     */
    class SaveAdvantage(abilities: Set<Ability>, val unlessIncapacitated: Boolean) : Passive {
        val abilities: Set<Ability> = abilities.toSet()

        override val summary: PassiveSummary get() = PassiveSummary.NOTHING

        override fun equals(other: Any?): Boolean =
            other is SaveAdvantage && other.abilities == abilities && other.unlessIncapacitated == unlessIncapacitated

        override fun hashCode(): Int = listOf(abilities, unlessIncapacitated).hashCode()

        override fun toString(): String = "SaveAdvantage(abilities=$abilities, unlessIncapacitated=$unlessIncapacitated)"
    }

    /**
     * An attack roll that misses a creature gives its bearer Advantage on its next one against that creature before the end
     * of its next turn, as Studied Attacks.
     */
    data object StudiedAttacks : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Heroic Inspiration as its bearer's turn starts in a fight, where it has none, as Heroic Warrior. */
    data object TurnInspiration : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** Death Saving Throws rolled with Advantage, as Survivor's. */
    data object DeathSaveAdvantage : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** A Death Saving Throw whose d20 shows [from] or higher counts as a 20, as Survivor's 18. */
    data class DeathSaveTwenty(val from: D20Face) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /** [hp] Hit Points regained as its bearer's turn starts while it is Bloodied with at least 1, as Survivor's Heroic Rally. */
    class BloodiedHealing(val hp: Formula) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * A Dexterity save against damage halved on a success takes none on a success and half on a failure, while not
     * Incapacitated, as Evasion.
     */
    data object Evasion : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING
    }

    /**
     * [bonus], worked out from its owner, added to the saving throws of its owner and of each ally within [feet] of it
     * while the owner is not Incapacitated, as Aura of Protection's Charisma modifier (at least 1) within 10 feet; [wider]
     * where a class's level widens it. A creature in several takes only the best.
     */
    class SaveAura(val bonus: Formula, val feet: Int, val wider: Wider?) : Passive {
        override val summary: PassiveSummary get() = PassiveSummary.NOTHING

        /** [feet] instead from [level] in the class whose name is [characterClass], as a Paladin's 30 at level 18. */
        class Wider(val characterClass: String, val level: Int, val feet: Int)
    }
}
