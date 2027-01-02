package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.Spell

/** What an effect changes about the creature it is on, other than giving it a condition. */
sealed interface Modifier {
    /** What it adds to the numbers its creature's effects fold together. */
    val summary: ModifierSummary

    /** It regains no Hit Points while the effect lasts. */
    data object NoHealing : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** It makes no Opportunity Attacks while the effect lasts. */
    data object NoOpportunityAttacks : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** The next attack roll against it has Advantage, whoever makes it, and ends the effect. */
    data object OpenToTheNextAttack : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Its checks have Advantage while the effect lasts. */
    data object AdvantageOnChecks : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Its next attack roll has Advantage, and ends the effect. */
    data object AdvantageOnItsNextAttack : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /**
     * The next attack roll the effect's caster makes against it has Advantage, and ends the effect, as Vex leaves; other
     * attackers gain nothing.
     */
    data object Vexed : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Its next attack roll has Disadvantage, and ends the effect. */
    data object DisadvantageOnItsNextAttack : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Its speed is 10 feet less, however many such effects are on it. */
    data object Slowed : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** It can take no Reactions while the effect lasts, whatever Reaction it has left. */
    data object NoReactions : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** On its turn it can take either an action or a Bonus Action, not both, and no second action. */
    data object OneActionOrBonusAction : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Its speed is half what it would be, rounded down, however many such effects are on it. */
    data object HalfSpeed : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /**
     * Outlined in light, as Faerie Fire leaves: attack rolls against it by a creature that sees it have Advantage, and it
     * can't benefit from being Invisible.
     */
    data object Outlined : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** It can't move: its speed is 0 while the effect lasts. */
    data object CannotMove : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Halted by a command: on its turn it takes no action or Bonus Action and does not move; it may still react. */
    data object Halted : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /**
     * On the caster of a spell that roughens the ground: the ground of a cube [side] feet across aimed at [at] (the
     * square a cube is aimed at, as the grid lays it out) is Difficult Terrain for every creature while the effect lasts.
     */
    data class RoughGround(val at: Square, val side: Int) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /**
     * On the caster of a spell of [level] that sheds [glow], or on the bearer of a light it holds burning, with no level
     * since no magic makes it: from [at], the square it was cast on, or from wherever its bearer stands when there is
     * none, while the effect lasts. A light held in hand that burns fuel, as a lamp, has [fuelLeft] hours of it left;
     * null for any other.
     */
    data class Lit(val glow: Glow, val at: Square?, val level: Spell.Level?, val fuelLeft: Int? = null) : Modifier {
        init {
            require(fuelLeft == null || fuelLeft >= 1) { "A light burning fuel has an hour or more of it left, not $fuelLeft" }
            require(fuelLeft == null || (at == null && level == null)) { "Only a light held in hand burns fuel" }
        }

        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Its rolls of one kind add the [bonus]'s dice while the effect lasts. */
    data class Adds(val bonus: RollBonus) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary(rolls = bonus)
    }

    /** While it wears no armour, its Armor Class is [base] plus its Dexterity modifier, if that is better. */
    data class ArmorClassBase(val base: Int) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary(armorClassBase = base)
    }

    /** Its Armor Class is [bonus] higher while the effect lasts, once however many such effects one source leaves. */
    data class ArmorClassBonus(val bonus: Int) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary(armorClassBonus = bonus)
    }

    /**
     * Its Hit Point maximum is [bonus] higher while the effect lasts, or lower where [bonus] is below zero, once however
     * many such effects one source leaves.
     */
    data class MaxHpBonus(val bonus: Int) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary(maxHpBonus = bonus)
    }

    /** At the end of its turn it takes [dice] of [type], and the effect ends. */
    data class DamageAtTurnEnd(val dice: DiceExpression, val type: DamageType) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /**
     * Each hit the effect's caster lands on it with an attack roll deals [dice] of [type] more while the effect lasts,
     * once however many such effects one source leaves, as a mark does.
     */
    data class Marked(val dice: DiceExpression, val type: DamageType) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /**
     * Each hit its attacks with weapons (not its Unarmed Strike) land deals [dice] of [type] more while the effect
     * lasts, once however many such effects one source leaves, as Divine Favor gives.
     */
    data class Favored(val dice: DiceExpression, val type: DamageType) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Its checks of [ability] have Disadvantage while the effect lasts, as Hex leaves. */
    data class DisadvantageOnChecksWith(val ability: Ability) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** It has Resistance to damage of [type] while the effect lasts. */
    data class Resists(val type: DamageType) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary(resists = type)
    }

    /**
     * Its weapon attacks made with [ability] deal [bonus] more damage on their first damage while the effect lasts, once
     * however many such effects one source leaves.
     */
    data class DamageBonus(val ability: Ability, val bonus: Int) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Its checks of [ability] have Advantage while the effect lasts. */
    data class AdvantageOnChecksWith(val ability: Ability) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** Its saving throws of [ability] have Advantage while the effect lasts. */
    data class AdvantageOnSavesWith(val ability: Ability) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /**
     * It is in the form of [monster]'s stat block while the effect lasts, keeping of its own what it [keeps]: one at a
     * time. The form ends when the creature is Incapacitated where it ends [untilIncapacitated], and once it has no
     * Temporary Hit Points left where it ends [untilNoTempHp]; any it has left vanish as the form ends where they
     * [tempHpVanish], as every form that ends with none left does.
     */
    class Form(
        val monster: Monster.Id,
        keeps: Set<Kept>,
        val untilIncapacitated: Boolean = false,
        val untilNoTempHp: Boolean = false,
        val tempHpVanish: Boolean = false,
    ) : Modifier {
        val keeps: Set<Kept> = keeps.toSet()

        init {
            require(!untilNoTempHp || tempHpVanish) { "A form that ends with no Temporary Hit Points left makes them vanish" }
        }

        override val summary: ModifierSummary get() = ModifierSummary.NOTHING

        override fun equals(other: Any?): Boolean = other is Form && other.monster == monster && other.keeps == keeps &&
            other.untilIncapacitated == untilIncapacitated && other.untilNoTempHp == untilNoTempHp && other.tempHpVanish == tempHpVanish

        override fun hashCode(): Int = listOf(monster, keeps, untilIncapacitated, untilNoTempHp, tempHpVanish).hashCode()

        override fun toString(): String =
            "Form(monster=$monster, keeps=$keeps, untilIncapacitated=$untilIncapacitated, untilNoTempHp=$untilNoTempHp, tempHpVanish=$tempHpVanish)"
    }

    /** It can't cast spells while the effect lasts. */
    data object NoSpells : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /** The attack rolls of its spells of [characterClass] have Advantage while the effect lasts, as Innate Sorcery's. */
    data class AdvantageOnSpellAttacksOf(val characterClass: CharacterClass.Id) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /**
     * The save DC of its spells of [characterClass] is [bonus] higher while the effect lasts, as Innate Sorcery's, once
     * however many such effects one source leaves.
     */
    data class SpellSaveDcBonusFor(val characterClass: CharacterClass.Id, val bonus: Int) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING
    }

    /**
     * It succeeded on a save that spares it, while the effect lasts, from what [of] names: checked before that save is
     * forced on it again.
     */
    data class ImmuneAfterSave(val of: Of) : Modifier {
        override val summary: ModifierSummary get() = ModifierSummary.NOTHING

        /** What a save it succeeded on spares it from. */
        sealed interface Of {
            /** The stat block action printed at [place] of the effect's own caster, as "this mummy's Dreadful Glare". */
            data class Giver(val place: Int) : Of {
                init {
                    require(place >= 0) { "A printed action's place counts from 0, not $place" }
                }
            }

            /** The action printed at [place] of any creature of stat block [monster], as "the Chilling Gaze of all yetis". */
            data class Kin(val monster: Monster.Id, val place: Int) : Of {
                init {
                    require(place >= 0) { "A printed action's place counts from 0, not $place" }
                }
            }

            /** Spell [spell], whoever casts it, as Imprisonment. */
            data class Spell(val spell: com.yonatankarp.reroll.dnd.spellcasting.Spell.Id) : Of
        }
    }
}
