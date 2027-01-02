package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * What [this] character, built as [build], adds to its Initiative roll: its character's Initiative; in a form, the
 * form's Dexterity modifier and its proficiency bonus for each feature the form keeps that adds it, as Alert; 2 less
 * for each level of Exhaustion.
 */
// shortcut: a form's printed Initiative, where it is higher than its Dexterity modifier, is left out (weaker than
// printed; only four srd52 beasts print one, none a form Wild Shape or Polymorph reaches); upgrade when a form can.
fun Actor.initiativeBonus(build: CharacterBuild, rulebook: Rulebook): Int {
    val initiative = if (form == null) {
        build.initiative
    } else {
        numbers(rulebook).abilities[Ability.Dexterity].modifier + passives.sumOf { if (it.summary.proficiencyToInitiative) build.proficiency else 0 }
    }
    return initiative - d20Penalty
}
