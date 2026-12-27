package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.print.Block
import com.yonatankarp.reroll.ui.print.Printout
import com.yonatankarp.reroll.ui.print.Tally

/**
 * Corin Vale's sheet at camp laid out for paper as D&D's printed sheet lays out a hero's: the head's class, species,
 * background and experience; the abilities by their names; the combat boxes with the hit points apart; the death
 * saves; the saving throws and the attacks that hit as a table; the skills beside them; and the rest of the sheet,
 * the features by name, then the equipment, the other actions and the spells.
 */
fun corinsPrintout(): Printout {
    val corin = THE_PARTY_AT_CAMP.first()
    fun section(title: String) = corin.sections.first { it.title == title }
    val features = section("Features").let { Sheet.Section(it.title, it.layout, it.mark, it.rows.map { feature -> Sheet.Row(feature.label, "") }) }
    val actions = section("Attacks and actions").let { Sheet.Section("Other actions", it.layout, it.mark, it.rows.filter { action -> action.value.isEmpty() }) }
    return Printout(
        corin.title,
        listOf(
            Printout.Field("Class and level", "Wizard 2"),
            Printout.Field("Species", "Human"),
            Printout.Field("Background", "Sage"),
            Printout.Field("Experience", "300 XP"),
        ),
        section("Abilities").rows.zip(ABILITIES) { ability, name -> Sheet.Row(name, ability.value, note = ability.note) },
        listOf(
            Sheet.Row("Armor Class", "12"),
            Sheet.Row("Initiative", "+4"),
            Sheet.Row("Speed", "30", note = "feet"),
            Sheet.Row("Current HP", "14"),
            Sheet.Row("HP maximum", "14"),
            Sheet.Row("Temporary HP", ""),
            Sheet.Row("Hit Dice", "2d6", note = "of 2"),
            Sheet.Row("Proficiency", "+2"),
            Sheet.Row("Passive Perception", "13"),
        ),
        listOf(Tally("Death saves", listOf(Tally.Count("Successes", 3), Tally.Count("Failures", 3)))),
        listOf(
            Block.Section(section("Saving throws")),
            Block.Table(
                "Attacks",
                listOf(Block.Table.Column("Weapon", 3f), Block.Table.Column("To hit", 1.4f), Block.Table.Column("Damage", 4f)),
                listOf(listOf("Shortbow", "+4", "1d6+2 piercing"), listOf("Unarmed Strike", "+1", "0 bludgeoning")),
            ),
        ),
        listOf(Block.Section(section("Skills"))),
        (listOf(features, section("Equipment"), actions) + listOf("Companions' help", "Spellcasting", "Cantrips", "Spells").map(::section))
            .filter { it.rows.isNotEmpty() }.map(Block::Section),
    )
}

private val ABILITIES = listOf("Strength", "Dexterity", "Constitution", "Intelligence", "Wisdom", "Charisma")
