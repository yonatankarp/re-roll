package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * What [choice] offers this character as it goes up to [level] of [characterClass], in the order offered, every answer
 * given so far counted, those of the level too: the class's subclasses; the cantrips of its list, or its spells from
 * level 1 to the highest it has a slot for at that level, the character hasn't answered already, those that act first,
 * the rules casting them or not; the skills of the choice it isn't proficient in, or for expertise, those it is
 * proficient in and has no expertise in yet, at any level; the [weapons] the class is proficient with whose mastery it
 * hasn't taken, those without Ammunition for a melee choice; the choice's fighting styles it hasn't taken and may take
 * ([mayTake]); the
 * general feats it may take and hasn't taken, a repeatable one taken or not; the abilities of a feat's increase below
 * 20, in the abilities' order; the
 * feature's variants it hasn't picked; the invocations it hasn't taken whose prerequisite it meets at [level] with the
 * spells learned at the class's own levels; or the spells of the choice's own list it hasn't learned, those that act
 * first. An offer can be empty, and the choice is then passed over.
 */
fun CharacterBuild.offered(
    choice: CharacterClass.Choice,
    characterClass: CharacterClass,
    level: Level,
    weapons: Map<ContentId, Weapon>,
): List<Pick> {
    val known = learnedSpells.map { it.id }.toSet()
    return when (choice) {
        CharacterClass.Choice.Subclass -> characterClass.subclasses.map(Pick::Subclass)
        is CharacterClass.Choice.Cantrips ->
            characterClass.spellList
                .filter { spell -> spell.level.isCantrip && spell.id !in known }
                .actingFirst()
                .map(Pick::LearnedSpell)
        is CharacterClass.Choice.Spells -> {
            val highest = characterClass.levels.getValue(level).levelsLeft { 0 }.lastOrNull()
            characterClass.spellList
                .filter { spell ->
                    !spell.level.isCantrip && highest != null && spell.level <= highest && spell.id !in known
                }
                .actingFirst()
                .map(Pick::LearnedSpell)
        }
        is CharacterClass.Choice.Skills -> choice.from.filter { it !in skills }.map(Pick::Proficiency)
        is CharacterClass.Choice.Expertise -> choice.from.filter { it in skills && it !in expertise }
            .map(Pick::Expertise)
        is CharacterClass.Choice.WeaponMastery ->
            weapons
                .filter { (item, weapon) ->
                    characterClass.weaponTraining.covers(weapon) && item !in masteredWeapons &&
                        !(choice.melee && Weapon.Property.Ammunition in weapon.properties)
                }
                .keys.map(Pick::Mastery)
        is CharacterClass.Choice.FightingStyle -> choice.feats.filter { style -> feats.none { it.id == style.id } && mayTake(style) }
            .map(Pick::FightingStyle)
        is CharacterClass.Choice.GeneralFeat -> choice.feats.filter { feat -> (feat.repeatable || feat !in feats) && mayTake(feat) }
            .map(Pick::GeneralFeat)
        is CharacterClass.Choice.AbilityIncrease ->
            choice.feat.abilityIncrease.sorted().filter { abilities[it].value < INCREASE_CAP }
                .map(Pick::Increase)
        is CharacterClass.Choice.Variant -> choice.feature.variants.filter { it !in pickedVariants }.map(Pick::Variant)
        is CharacterClass.Choice.Invocations -> {
            val had = features.map { it.id }.toSet()
            val ofClass = spellsAnsweredAt(characterClass.id)
            val classSpells = learnedSpells.filter { it.id in ofClass }
            choice.from
                .filter { it.feature.id !in had && it.prerequisite.metBy(level, had, classSpells) }
                .map(Pick::Invocation)
        }
        is CharacterClass.Choice.SpellsFrom -> choice.from.filter { it.id !in known }.actingFirst().map(Pick::LearnedSpell)
    }
}

/** The highest score a level's feat raises an ability to. */
private const val INCREASE_CAP = 20

// The spells that act come first, each kind in the list's order, so those only told are offered last.
private fun List<ListedSpell>.actingFirst(): List<ListedSpell> = filter { it.acts } + filterNot { it.acts }
