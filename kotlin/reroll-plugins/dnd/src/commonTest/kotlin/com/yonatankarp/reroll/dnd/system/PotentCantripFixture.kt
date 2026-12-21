package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Medicine
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.EVOKER
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.subclass
import com.yonatankarp.reroll.dnd.character.wizardPregenWith
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// Potent Cantrip: an Evoker's cantrip that misses its spell attack still deals half its damage. The wizard pregen
// answering the Evoker on 5,5, a goblin warrior (Armor Class 15) 20 feet off on 5,1, a natural 2 missing it.

val CAST_RAY_OF_FROST = KnownAction.Id.Cast(RAY_OF_FROST.id)

/** The wizard pregen at [level], 3 to 5, answering the Evoker at level 3, with Heroic Inspiration if [inspired]. */
fun anEvoker(level: Int = 3, inspired: Boolean = false): Actor =
    thePlayer(SRD_WIZARD).copy(build = wizardPregenWith(EVOKER, level).built(), heroicInspiration = inspired)

/** The cleric pregen's first level, then three Wizard levels answering the Evoker: Guiding Bolt, a levelled spell. */
fun aClericTurnedEvoker(): Actor = thePlayer(SRD_CLERIC).copy(
    build = buildOf(
        abilityScores(13, 10, 14, 8, 15, 12), ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
        listOf(
            level(
                CLERIC, skills(Medicine, Persuasion), spells(SACRED_FLAME), spells(BLESS, CURE_WOUNDS, HEALING_WORD, GUIDING_BOLT),
                skills(Perception), feats(ALERT),
            ),
            level(WIZARD),
            level(WIZARD),
            level(WIZARD, subclass(EVOKER)),
        ),
    ).built(),
)

/** [caster] on 5,5 facing a goblin warrior with [hp] Hit Points 20 feet off on 5,1. */
fun facingAGoblin(caster: Actor, hp: Int = 10): DndState = anArena(caster to Square(5, 5), aGoblin(hp = hp) to Square(5, 1))
