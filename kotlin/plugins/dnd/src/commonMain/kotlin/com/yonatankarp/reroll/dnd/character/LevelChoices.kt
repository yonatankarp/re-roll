package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.progression.Level

/**
 * What [choice] offers this character as it goes up to [level] of [characterClass], in the order offered: the class's subclasses; the spells of its list from level 1 to the highest it has a slot for at
 * that level that the character hasn't answered already; or the skills of the choice the character is proficient in
 * but not yet expert in. An offer can be empty, and the choice is then passed over.
 */
fun CharacterBuild.offered(
    choice: CharacterClass.Choice,
    characterClass: CharacterClass,
    level: Level,
): List<Pick> = when (choice) {
    CharacterClass.Choice.Subclass -> characterClass.subclasses.map(Pick::Subclass)
    CharacterClass.Choice.Spells -> {
        val highest = characterClass.levels.getValue(level).levelsLeft { 0 }.lastOrNull()
        val known = answeredSpells.map { it.id }.toSet()
        characterClass.spellList
            .filter { spell -> !spell.isCantrip && highest != null && spell.level <= highest && spell.id !in known }
            .map(Pick::LearnedSpell)
    }
    is CharacterClass.Choice.Expertise -> choice.from.filter { it in skills && it !in expertise }
        .map(Pick::Expertise)
}
