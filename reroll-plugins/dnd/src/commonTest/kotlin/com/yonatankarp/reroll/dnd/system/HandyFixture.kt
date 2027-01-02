package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.state.DndState

/**
 * A run as a made-up fighter at [level] of a made-up folk whose one trait is [feature]: Strength 17, Dexterity 13,
 * Intelligence 8, Wisdom 12, proficient in Athletics, Intimidation, Perception and Survival.
 */
fun aFighterWith(feature: Feature, level: Int = 1): DndState = aRunAs(SRD_FIGHTER).withPlayer { fighter ->
    fighter.copy(
        build = buildOf(
            abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Ability.Strength to 2, Ability.Constitution to 1),
            listOf(level(FIGHTER, skills(Skill.Perception, Skill.Survival))) + levels(FIGHTER, level - 1),
            species = Species(srdSpecies("handy-folk"), 30, listOf(feature)),
        ).built(),
    )
}
