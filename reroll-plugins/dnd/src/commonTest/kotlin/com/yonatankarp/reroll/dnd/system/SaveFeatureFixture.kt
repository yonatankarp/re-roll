package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.Formula

// The heroes' passives that change their saving throws, as SRD 5.2.1 prints them (03-classes.txt): Danger Sense
// (Barbarian level 2, 379-384), Evasion (Rogue level 7, 9202-9208; Monk level 7, 6596-6603) and Aura of Protection
// (Paladin level 6, 7374-7380). Each is given to the level 1 human fighter (Dexterity +1, Wisdom +1, Charisma +0, not
// proficient in either save) as a trait of its species.

/** The level 1 fighter's build, with a trait doing [passives] besides the human's. */
fun aFighterWith(vararg passives: Passive): CharacterBuild = fighterPregen(
    1,
    species = Species(
        HUMAN.id, HUMAN.speed,
        HUMAN.traits + Feature(featureId("tested-trait"), "Tested Trait", passives.toList(), null, emptyList()),
        HUMAN.choices, Size.Medium,
    ),
).built()

/** Danger Sense: Advantage on Dexterity saves unless Incapacitated. */
val DANGER_SENSE = Passive.SaveAdvantage(setOf(Ability.Dexterity), unlessIncapacitated = true)

/** Aura of Protection: the Charisma modifier, at least 1, within 10 feet, 30 from Paladin level 18. */
val AURA_OF_PROTECTION = Passive.SaveAura(
    Formula(0, listOf(Formula.Term.AbilityMod(Ability.Charisma)), 1), 10, Passive.SaveAura.Wider("paladin", 18, 30),
)
