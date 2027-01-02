package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.formula.Numbers

/**
 * What a character's formulas read in a form: its own numbers (proficiency bonus, spell save DC, class levels and
 * scaling), with the form's Strength, Dexterity and Constitution, and its own Intelligence, Wisdom and Charisma where
 * the form keeps its mind ([keepsMind]), else the form's.
 */
internal class FormNumbers(own: Numbers, form: AbilityScores, keepsMind: Boolean) : Numbers by own {
    private val mind = if (keepsMind) own.abilities else form

    override val abilities: AbilityScores = AbilityScores(
        form[Ability.Strength],
        form[Ability.Dexterity],
        form[Ability.Constitution],
        mind[Ability.Intelligence],
        mind[Ability.Wisdom],
        mind[Ability.Charisma],
    )
}
