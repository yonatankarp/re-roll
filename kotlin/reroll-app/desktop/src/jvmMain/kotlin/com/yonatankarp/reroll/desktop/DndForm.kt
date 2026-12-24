package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.shown.Sheet

/**
 * Where the player keeps D&D's form-fillable character sheet in their content folder. Only its path and its fields'
 * names are the game's; the form is the player's own copy, never bundled or fetched.
 */
const val DND_FORM = "assets/sheets/dnd_5e_charactersheet_formfillable.pdf"

/**
 * D&D's form filled from a hero's [sheet], read by the sections and rows D&D's sheet shows: the hero's name, on both
 * pages, and what the line under it says ([DndHead]), their classes with the subclass, species, background and
 * experience; the combat figures, the hit points' maximum and temporary ones apart; each ability's score and modifier;
 * each saving throw and skill, ticked where proficient; the passive Perception; the first three attacks in the
 * weapon rows and the rest, with the cantrips that hit, in the box below them; the equipment, and the features; and
 * the spellcasting ability, save DC and attack. What the form asks that the sheet does not show is left blank.
 */
fun dndFormFields(sheet: Sheet): FormFields {
    fun rows(title: String) = sheet.sections.firstOrNull { it.title == title }?.rows.orEmpty()
    fun row(title: String, label: String) = rows(title).firstOrNull { it.label == label }
    val text = mutableMapOf<String, String>()
    val ticked = mutableSetOf<String>()
    text["CharacterName"] = sheet.title
    text["CharacterName 2"] = sheet.title
    val head = DndHead.of(sheet.subtitle)
    listOfNotNull(head.classes, head.subclass).joinToString(", ").takeIf { it.isNotEmpty() }?.let { text["ClassLevel"] = it }
    head.species?.let { text["Race "] = it }
    head.background?.let { text["Background"] = it }
    head.experience?.let { text["XP"] = it }
    row(COMBAT, "Hit Points")?.let { hp ->
        text["HPCurrent"] = hp.value
        val (maximum, temporary) = maximumAndTemporary(hp.note)
        maximum.takeIf { it.isNotEmpty() }?.let { text["HPMax"] = it }
        temporary.takeIf { it.isNotEmpty() }?.let { text["HPTemp"] = it }
    }
    COMBAT_FIELDS.forEach { (label, field) -> row(COMBAT, label)?.let { text[field] = it.value } }
    rows("Abilities").forEach { ability ->
        ABILITY_FIELDS[ability.label]?.let { (score, modifier) ->
            ability.note?.let { text[score] = it }
            text[modifier] = ability.value
        }
    }
    listOf("Saving throws" to SAVE_FIELDS, "Skills" to SKILL_FIELDS).forEach { (title, fields) ->
        rows(title).forEach { mark ->
            fields[mark.label]?.let { (field, box) ->
                text[field] = mark.value
                if (mark.marked) ticked += box
            }
        }
    }
    row("Senses", "Passive Perception")?.let { text["Passive"] = it.value }
    // Weapons first, then the cantrips that hit, as a paper sheet lists them; what the three rows can't hold goes below.
    val attacks = (rows("Attacks and actions") + rows("Cantrips")).filter { it.value.isNotEmpty() }
    attacks.zip(WEAPON_FIELDS).forEach { (attack, fields) ->
        val (name, bonus, damage) = fields
        val (toHit, hurt) = columnsOf(attack.value)
        text[name] = attack.label
        text[bonus] = toHit
        text[damage] = hurt
    }
    attacks.drop(WEAPON_FIELDS.size).joinToString("\n") { "${it.label}: ${it.value}" }.takeIf { it.isNotEmpty() }?.let { text["AttacksSpellcasting"] = it }
    rows("Equipment").joinToString("\n") { if (it.value.isEmpty()) it.label else "${it.label} (${it.value})" }
        .takeIf { it.isNotEmpty() }?.let { text["Equipment"] = it }
    (rows("Features") + rows("Granted")).joinToString("\n") { it.label }.takeIf { it.isNotEmpty() }?.let { text["Features and Traits"] = it }
    SPELLCASTING_FIELDS.forEach { (label, field) -> row("Spellcasting", label)?.let { text[field] = it.value } }
    return FormFields(text, ticked)
}

// An attack's summary, such as "+5, 1d6+1 bludgeoning", split into the form's bonus and damage columns; one with no
// bonus before it is all damage.
private fun columnsOf(summary: String): Pair<String, String> {
    val comma = summary.indexOf(", ")
    val bonus = summary.length > 1 && summary[0] in "+-" && summary[1].isDigit()
    return if (bonus && comma > 0) summary.take(comma) to summary.drop(comma + 2) else "" to summary
}

private const val COMBAT = "Combat"

// The form's fields by what they hold, its names as the form spells them, trailing spaces included.
private val COMBAT_FIELDS = listOf(
    "Armor Class" to "AC",
    "Initiative" to "Initiative",
    "Speed" to "Speed",
    "Proficiency" to "ProfBonus",
    "Hit Dice" to "HDTotal",
)

private val ABILITY_FIELDS = mapOf(
    "STR" to ("STR" to "STRmod"),
    "DEX" to ("DEX" to "DEXmod "),
    "CON" to ("CON" to "CONmod"),
    "INT" to ("INT" to "INTmod"),
    "WIS" to ("WIS" to "WISmod"),
    "CHA" to ("CHA" to "CHamod"),
)

private val SAVE_FIELDS = mapOf(
    "Strength" to ("ST Strength" to "Check Box 11"),
    "Dexterity" to ("ST Dexterity" to "Check Box 18"),
    "Constitution" to ("ST Constitution" to "Check Box 19"),
    "Intelligence" to ("ST Intelligence" to "Check Box 20"),
    "Wisdom" to ("ST Wisdom" to "Check Box 21"),
    "Charisma" to ("ST Charisma" to "Check Box 22"),
)

private val SKILL_FIELDS = mapOf(
    "Acrobatics" to ("Acrobatics" to "Check Box 23"),
    "Animal Handling" to ("Animal" to "Check Box 24"),
    "Arcana" to ("Arcana" to "Check Box 25"),
    "Athletics" to ("Athletics" to "Check Box 26"),
    "Deception" to ("Deception " to "Check Box 27"),
    "History" to ("History " to "Check Box 28"),
    "Insight" to ("Insight" to "Check Box 29"),
    "Intimidation" to ("Intimidation" to "Check Box 30"),
    "Investigation" to ("Investigation " to "Check Box 31"),
    "Medicine" to ("Medicine" to "Check Box 32"),
    "Nature" to ("Nature" to "Check Box 33"),
    "Perception" to ("Perception " to "Check Box 34"),
    "Performance" to ("Performance" to "Check Box 35"),
    "Persuasion" to ("Persuasion" to "Check Box 36"),
    "Religion" to ("Religion" to "Check Box 37"),
    "Sleight of Hand" to ("SleightofHand" to "Check Box 38"),
    "Stealth" to ("Stealth " to "Check Box 39"),
    "Survival" to ("Survival" to "Check Box 40"),
)

private val WEAPON_FIELDS = listOf(
    Triple("Wpn Name", "Wpn1 AtkBonus", "Wpn1 Damage"),
    Triple("Wpn Name 2", "Wpn2 AtkBonus ", "Wpn2 Damage "),
    Triple("Wpn Name 3", "Wpn3 AtkBonus  ", "Wpn3 Damage "),
)

private val SPELLCASTING_FIELDS = listOf(
    "Ability" to "SpellcastingAbility 2",
    "Save DC" to "SpellSaveDC  2",
    "Attack" to "SpellAtkBonus 2",
)
