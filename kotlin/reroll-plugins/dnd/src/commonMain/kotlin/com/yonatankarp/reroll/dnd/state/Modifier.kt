package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus

/** What an effect changes about the creature it is on, other than giving it a condition. */
sealed interface Modifier {
    /** It regains no Hit Points while the effect lasts. */
    data object NoHealing : Modifier

    /** It makes no Opportunity Attacks while the effect lasts. */
    data object NoOpportunityAttacks : Modifier

    /** The next attack roll against it has Advantage, whoever makes it, and ends the effect. */
    data object OpenToTheNextAttack : Modifier

    /** Its checks have Advantage while the effect lasts. */
    data object AdvantageOnChecks : Modifier

    /** Its next attack roll has Advantage, and ends the effect. */
    data object AdvantageOnItsNextAttack : Modifier

    /** Its next attack roll has Disadvantage, and ends the effect. */
    data object DisadvantageOnItsNextAttack : Modifier

    /** Its speed is 10 feet less, however many such effects are on it. */
    data object Slowed : Modifier

    /** It can't move: its speed is 0 while the effect lasts. */
    data object CannotMove : Modifier

    /** Halted by a command: on its turn it takes no action or Bonus Action and does not move; it may still react. */
    data object Halted : Modifier

    /** Its rolls of one kind add the [bonus]'s dice while the effect lasts. */
    data class Adds(val bonus: RollBonus) : Modifier

    /** While it wears no armour, its Armor Class is [base] plus its Dexterity modifier, if that is better. */
    data class ArmorClassBase(val base: Int) : Modifier

    /** Its Armor Class is [bonus] higher while the effect lasts, once however many such effects one source leaves. */
    data class ArmorClassBonus(val bonus: Int) : Modifier

    /** Its Hit Point maximum is [bonus] higher while the effect lasts, once however many such effects one source leaves. */
    data class MaxHpBonus(val bonus: Int) : Modifier

    /** At the end of its turn it takes [dice] of [type], and the effect ends. */
    data class DamageAtTurnEnd(val dice: DiceExpression, val type: DamageType) : Modifier

    /**
     * Each hit the effect's caster lands on it with an attack roll deals [dice] of [type] more while the effect lasts,
     * once however many such effects one source leaves, as a mark does.
     */
    data class Marked(val dice: DiceExpression, val type: DamageType) : Modifier

    /** It has Resistance to damage of [type] while the effect lasts. */
    data class Resists(val type: DamageType) : Modifier

    /**
     * Its weapon attacks made with [ability] deal [bonus] more damage on their first damage while the effect lasts, once
     * however many such effects one source leaves.
     */
    data class DamageBonus(val ability: Ability, val bonus: Int) : Modifier

    /** Its checks of [ability] have Advantage while the effect lasts. */
    data class AdvantageOnChecksWith(val ability: Ability) : Modifier

    /** Its saving throws of [ability] have Advantage while the effect lasts. */
    data class AdvantageOnSavesWith(val ability: Ability) : Modifier

    /** It can't cast spells while the effect lasts. */
    data object NoSpells : Modifier

    /** The attack rolls of its spells of [characterClass] have Advantage while the effect lasts, as Innate Sorcery's. */
    data class AdvantageOnSpellAttacksOf(val characterClass: CharacterClass.Id) : Modifier

    /**
     * The save DC of its spells of [characterClass] is [bonus] higher while the effect lasts, as Innate Sorcery's, once
     * however many such effects one source leaves.
     */
    data class SpellSaveDcBonusFor(val characterClass: CharacterClass.Id, val bonus: Int) : Modifier
}
