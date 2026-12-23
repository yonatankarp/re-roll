package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.print.Block
import com.yonatankarp.reroll.ui.print.Printout
import com.yonatankarp.reroll.ui.print.Tally

/**
 * A D&D hero's [sheet] laid out as D&D's printed sheet, read by the sections and rows D&D's sheet shows. The head: the
 * hero's name, their class and level with the subclass, species, background and experience, and how they stand
 * (dying, concentrating) where they do. The band: the six abilities down their column, by their full names; the armour
 * class, initiative and speed, the current hit points, their maximum and the temporary ones, the hit dice, proficiency
 * and passive Perception as boxes; the death saves to tick by hand; the saving throws, and the attacks that hit as a
 * table of weapon, bonus and damage; and the skills beside them. Then the features by name, the equipment with how much
 * is carried after it, the other actions, and the rest of the sheet's sections that hold rows, in the
 * sheet's order. A combat figure the sheet holds that a printed sheet has no box for gets a box after the others.
 */
fun dndPrintout(sheet: Sheet): Printout {
    val sections = sheet.sections.associateBy { it.title }
    fun rows(title: String) = sections[title]?.rows.orEmpty()
    fun row(title: String, label: String) = rows(title).firstOrNull { it.label == label }
    val head = DndHead.of(sheet.subtitle)
    val fields = listOfNotNull(
        listOfNotNull(head.classes, head.subclass).joinToString(", ").takeIf { it.isNotEmpty() }?.let { Printout.Field("Class and level", it) },
        head.species?.let { Printout.Field("Species", it) },
        head.background?.let { Printout.Field("Background", it) },
        head.experience?.let { Printout.Field("Experience", "$it XP") },
        sheet.tags.takeIf { it.isNotEmpty() }?.let { Printout.Field("Condition", it.joinToString(", ")) },
    )
    val hitPoints = row(COMBAT, "Hit Points")
    val (maximum, temporary) = maximumAndTemporary(hitPoints?.note)
    val known = COMBAT_BOXES.toSet() + "Hit Points"
    val boxes = listOfNotNull(
        row(COMBAT, "Armor Class"),
        row(COMBAT, "Initiative"),
        row(COMBAT, "Speed"),
        hitPoints?.let { Sheet.Row("Current HP", it.value) },
        hitPoints?.let { Sheet.Row("HP maximum", maximum) },
        hitPoints?.let { Sheet.Row("Temporary HP", temporary) },
        row(COMBAT, "Hit Dice"),
        row(COMBAT, "Proficiency"),
        row(SENSES, PASSIVE),
    ) + rows(COMBAT).filter { it.label !in known }
    val (attacks, actions) = rows(ACTIONS).partition { bonusOf(it.value) != null }
    val attackTable = Block.Table(
        "Attacks",
        listOf(Block.Table.Column("Weapon", WEAPON_SHARE), Block.Table.Column("To hit", BONUS_SHARE), Block.Table.Column("Damage", DAMAGE_SHARE)),
        attacks.map { attack -> listOf(attack.label, bonusOf(attack.value).orEmpty(), attack.value.substringAfter(", ")) },
    ).takeIf { attacks.isNotEmpty() }
    val carried = rows(EQUIPMENT).filter { it.label != CARRYING } +
        listOfNotNull(row(EQUIPMENT, CARRYING)?.let { Sheet.Row("${it.value} carried", "") })
    val laidOut = setOf(COMBAT, ABILITIES, SAVES, SKILLS, ACTIONS, EQUIPMENT, FEATURES)
    val others = sheet.sections.filter { it.title !in laidOut }.map { section ->
        if (section.title == SENSES) section.with(rows = section.rows.filter { it.label != PASSIVE }) else section
    }
    // A feature is printed by its name; whether it is in play is the game's to say as it goes.
    val features = sections[FEATURES]?.let { it.with(rows = it.rows.map { feature -> Sheet.Row(feature.label, "") }) }
    val equipment = sections[EQUIPMENT]?.with(rows = carried)
    val otherActions = sections[ACTIONS]?.with(title = "Other actions", rows = actions)
    val listed = { section: Sheet.Section? -> section?.takeIf { it.rows.isNotEmpty() }?.let(Block::Section) }
    return Printout(
        name = sheet.title,
        fields = fields,
        abilities = rows(ABILITIES).map { ability -> Sheet.Row(ABILITY_NAMES[ability.label] ?: ability.label, ability.value, note = ability.note) },
        boxes = boxes,
        tallies = listOf(Tally("Death saves", listOf(Tally.Count("Successes", DEATH_SAVES), Tally.Count("Failures", DEATH_SAVES)))),
        beside = listOfNotNull(sections[SAVES]?.let(Block::Section), attackTable),
        aside = listOfNotNull(sections[SKILLS]?.let(Block::Section)),
        rest = listOfNotNull(listed(features), listed(equipment), listed(otherActions)) + others.mapNotNull(listed),
    )
}

// The hit points' maximum and the temporary ones, of the note under them, "of 20, +3 temp"; blank where it has none.
private fun maximumAndTemporary(note: String?): Pair<String, String> {
    val parts = note?.removePrefix("of ")?.split(", +").orEmpty()
    return parts.getOrElse(0) { "" } to parts.getOrElse(1) { "" }.removeSuffix(" temp")
}

// The section with its [title] and [rows] in place of its own.
private fun Sheet.Section.with(title: String = this.title, rows: List<Sheet.Row>): Sheet.Section = Sheet.Section(title, layout, mark, rows)

// An attack's bonus to hit, "+5" of "+5, 1d6+1 bludgeoning"; none where the summary does not start with one.
private fun bonusOf(summary: String): String? =
    summary.substringBefore(", ", "").takeIf { it.length > 1 && it[0] in "+-" && it.drop(1).all(Char::isDigit) }

private const val COMBAT = "Combat"
private const val ABILITIES = "Abilities"
private const val SAVES = "Saving throws"
private const val SKILLS = "Skills"
private const val SENSES = "Senses"
private const val PASSIVE = "Passive Perception"
private const val ACTIONS = "Attacks and actions"
private const val EQUIPMENT = "Equipment"
private const val FEATURES = "Features"
private const val CARRYING = "Carrying"
private const val DEATH_SAVES = 3
private const val WEAPON_SHARE = 3f
private const val BONUS_SHARE = 1.4f
private const val DAMAGE_SHARE = 4f

private val COMBAT_BOXES = listOf("Armor Class", "Initiative", "Speed", "Hit Dice", "Proficiency")

private val ABILITY_NAMES = mapOf(
    "STR" to "Strength",
    "DEX" to "Dexterity",
    "CON" to "Constitution",
    "INT" to "Intelligence",
    "WIS" to "Wisdom",
    "CHA" to "Charisma",
)
