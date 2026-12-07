package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * What [choice] offers this character as it goes up to [level] of [characterClass], in the order offered, every answer
 * given so far counted, those of the level too: the class's subclasses; the cantrips of its list, or its spells from
 * level 1 to the highest it has a slot for at that level, the character hasn't answered already; the skills of the
 * choice it isn't proficient in, or for expertise, those it is proficient in and was not expert in at an earlier level;
 * the [weapons] the class is proficient with whose mastery it hasn't taken; the choice's fighting styles it hasn't
 * taken; or the feature's variants it hasn't picked. An offer can be empty, and the choice is then passed over.
 */
fun CharacterBuild.offered(
    choice: CharacterClass.Choice,
    characterClass: CharacterClass,
    level: Level,
    weapons: Map<ContentId, Weapon>,
): List<Pick> {
    val known = answeredSpells.map { it.id }.toSet()
    return when (choice) {
        CharacterClass.Choice.Subclass -> characterClass.subclasses.map(Pick::Subclass)
        is CharacterClass.Choice.Cantrips -> characterClass.spellList
            .filter { spell -> spell.isCantrip && spell.id !in known }
            .map(Pick::LearnedSpell)
        is CharacterClass.Choice.Spells -> {
            val highest = characterClass.levels.getValue(level).levelsLeft { 0 }.lastOrNull()
            characterClass.spellList
                .filter { spell -> !spell.isCantrip && highest != null && spell.level <= highest && spell.id !in known }
                .map(Pick::LearnedSpell)
        }
        is CharacterClass.Choice.Skills -> choice.from.filter { it !in skills }.map(Pick::Proficiency)
        is CharacterClass.Choice.Expertise -> choice.from.filter { it in skills && it !in earlierExpertise }
            .map(Pick::Expertise)
        is CharacterClass.Choice.WeaponMastery -> weapons
            .filter { (item, weapon) -> characterClass.weaponTraining.covers(weapon) && item !in masteredWeapons }
            .keys.map(Pick::Mastery)
        is CharacterClass.Choice.FightingStyle -> choice.feats.filter { style -> feats.none { it.id == style.id } }
            .map(Pick::FightingStyle)
        is CharacterClass.Choice.Variant -> choice.feature.variants.filter { it !in pickedVariants }.map(Pick::Variant)
    }
}
