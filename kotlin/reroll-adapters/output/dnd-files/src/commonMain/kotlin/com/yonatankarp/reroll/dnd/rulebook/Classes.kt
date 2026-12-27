package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.yaml.ClassEntry
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The classes the rules play, each made once, by id: its features granted at each level, its scaling numbers and
 * what each level asks, its subclasses and its spell list in the content's order, those the rules don't cast yet among
 * them for the story, its tools, each an item, and the spellbook it keeps at each level whose table gives one. A class that names a feature or a tool the rules do not play is not played.
 */
internal class Classes(private val shelf: Shelf, private val feats: Feats) {
    private val made = Made<CharacterClass>()

    /**
     * The classes a hero is made of: of each name, the first the rules play in the content's order, so a class a book
     * of higher precedence prints again is offered as that book has it.
     */
    val offered: List<CharacterClass>
        get() = shelf.classes.values.mapNotNull { entry -> made(entry)?.let { entry.name to it } }.firstOfEachName()

    /** Every class the rules play, offered or not, in the content's order, which a build may name by id. */
    val played: List<CharacterClass> get() = shelf.classes.values.mapNotNull(::made)

    /** The class [id], which [from] names, or null, found, when the rules do not play it. */
    fun characterClass(id: ContentId, from: ContentId): CharacterClass? =
        shelf.classes[id]?.let(::made) ?: shelf.notPlayed(id, from)

    private fun made(entry: ClassEntry): CharacterClass? = made.of(entry.id) { classOf(entry) }

    private fun classOf(entry: ClassEntry): CharacterClass? {
        val grants = entry.levels.filter { it.grants.isNotEmpty() }
            .associate { level -> level.level to level.grants.map { shelf.feature(it, entry.id) ?: return null } }
        val tools = entry.tools.map { tool -> tool.takeIf { it in shelf.equipment } ?: shelf.notPlayed(tool, entry.id) ?: return null }
        return CharacterClass(
            CharacterClass.Id(entry.id),
            entry.hitDie,
            entry.savingThrows.toSet(),
            entry.levels.associate { it.level to it.slots },
            entry.pactMagic,
            entry.weaponTraining,
            entry.armorTraining,
            entry.spellcastingAbility,
            grants,
            entry.levels.filter { it.scaling.isNotEmpty() }.associate { it.level to it.scaling },
            entry.levels.associate { it.level to choicesOf(entry, it, shelf, feats) }.filterValues { it.isNotEmpty() },
            shelf.subclasses.values.filter { it.characterClass == entry.id }.map { subclass ->
                Subclass(
                    Subclass.Id(subclass.id),
                    subclass.name,
                    subclass.grants.mapValues { (_, features) -> features.map { shelf.feature(it, subclass.id) ?: return null } },
                    subclass.edition2014,
                )
            },
            shelf.spells.values.filter { entry.id in it.classes }.mapNotNull { listed -> shelf.listedSpell(listed.id) },
            entry.primaryAbilities,
            tools,
            entry.levels.mapNotNull { level ->
                level.scaling[SPELLBOOK]?.let { size ->
                    level.level to CharacterClass.Spellbook(size, level.scaling[PREPARED_SPELLS] ?: 0)
                }
            }.toMap(),
            entry.focus,
        )
    }
}
