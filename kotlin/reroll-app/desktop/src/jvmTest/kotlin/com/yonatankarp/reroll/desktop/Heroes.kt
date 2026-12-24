package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * Ash, or a fighter [name]d otherwise, of the SRD, the note under their [hitPoints] as given, on a sheet as D&D shows one: hit points, armour class and the rest of the combat
 * figures, two abilities, two saving throws and two skills, one of each proficient, the passive Perception, four
 * attacks of which three hit, the gear and the features.
 */
fun ashsSheet(name: String = "Ash", hitPoints: String = "of 20"): Sheet = Sheet(
    ActorId.PLAYER, name, "Human Fighter 2 · Soldier · Level 2, 300 XP", emptyList(), emptyList(),
    listOf(
        Sheet.Section(
            "Combat", Sheet.Section.Layout.Boxes, null,
            listOf(
                Sheet.Row("Hit Points", "14", note = hitPoints),
                Sheet.Row("Armor Class", "16"),
                Sheet.Row("Speed", "30", note = "feet"),
                Sheet.Row("Initiative", "+2"),
                Sheet.Row("Proficiency", "+2"),
                Sheet.Row("Hit Dice", "2d10", note = "of 2"),
            ),
        ),
        Sheet.Section("Abilities", Sheet.Section.Layout.Shields, null, listOf(Sheet.Row("STR", "+1", note = "13"), Sheet.Row("DEX", "+2", note = "15"))),
        Sheet.Section(
            "Equipment", Sheet.Section.Layout.List, null,
            listOf(Sheet.Row("Gold", "40 gp"), Sheet.Row("Scimitar", "Equipped"), Sheet.Row("Potion of Healing", "")),
        ),
        Sheet.Section(
            "Saving throws", Sheet.Section.Layout.Marks, "proficient",
            listOf(Sheet.Row("Strength", "+3", marked = true), Sheet.Row("Dexterity", "+2")),
        ),
        Sheet.Section(
            "Skills", Sheet.Section.Layout.Marks, "proficient",
            listOf(Sheet.Row("Athletics", "+3", note = "STR", marked = true), Sheet.Row("Stealth", "+2", note = "DEX")),
        ),
        Sheet.Section("Senses", Sheet.Section.Layout.List, null, listOf(Sheet.Row("Passive Perception", "13"))),
        Sheet.Section(
            "Attacks and actions", Sheet.Section.Layout.List, null,
            listOf(
                Sheet.Row("Scimitar", "+4, 1d6+2 slashing"),
                Sheet.Row("Second Wind", ""),
                Sheet.Row("Shortbow", "+4, 1d6+2 piercing"),
                Sheet.Row("Unarmed Strike", "+3, 2 bludgeoning"),
                Sheet.Row("Javelin", "+3, 1d6+1 piercing"),
            ),
        ),
        Sheet.Section("Features", Sheet.Section.Layout.List, null, listOf(Sheet.Row("Second Wind", "In play"), Sheet.Row("Weapon Mastery", "In play"))),
    ),
)

/** A sheet as long as a wizard's at camp, its lists running past one printed page. */
fun aLongSheet(): Sheet = Sheet(
    ActorId.PLAYER, "Corin Vale", "Human Wizard 2 · Sage · Level 2, 300 XP", emptyList(), emptyList(),
    (1..4).map { list -> Sheet.Section("List $list", Sheet.Section.Layout.List, null, (1..30).map { Sheet.Row("Line $it of list $list", "+$it") }) },
)
