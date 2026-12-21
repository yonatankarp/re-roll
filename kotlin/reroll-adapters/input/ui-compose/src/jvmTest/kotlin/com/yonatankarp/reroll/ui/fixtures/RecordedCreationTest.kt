package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The steps of making a hero as the D&D game showed them, recorded once: an elf wizard built step by step from seed u8b,
// each step read whole where a screen draws it.
class RecordedCreationTest {
    @Test
    fun `the ways in read an answer to the question asked behind one and the answer the other gives at once, each with its picture`() {
        // Given
        val expected = Creation.Question.Answer(
            "Up close", "In the thick of the fight.",
            listOf(
                Creation.Choice(Option.Id("ready:srd52:class/fighter"), "Bruni Ironhold", "Dwarf Fighter. Tough, armored, and good with every weapon.", null, selected = false, recommended = true, icon = Icon.CrossedSwords),
                Creation.Choice(Option.Id("ready:srd52:class/barbarian"), "Grenna Stormhide", "Goliath Barbarian. Shrugs off blows and hits back twice as hard.", null, selected = false, recommended = false, icon = Icon.Axe),
                Creation.Choice(Option.Id("ready:srd52:class/paladin"), "Tamsin Hale", "Human Paladin. A holy knight who guards friends and smites foes.", null, selected = false, recommended = false, icon = Icon.Helm),
            ),
            Icon.SwordAndShield,
        ) to Creation.Door(
            "Build it myself", "Every choice is yours, and each starts on a good one.", Option.Id("build"), emptyList(),
            null, Icon.Anvil,
        )

        // When
        val actual = RecordedView.of("creation-ways-in").creation.doors.drop(1)
            .let { (asking, building) -> asking.question?.answers?.first() to building }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ways in read the question asked behind one`() {
        // Given
        val expected = "How do you like to play?"

        // When
        val actual = RecordedView.of("creation-ways-in").creation.doors[1].question?.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the abilities read each score with the answers that lower and raise it and none past the ends`() {
        // Given
        val expected = Creation.Steppers(
            "Standard array", "Raising one score swaps it with the next.",
            listOf(
                Creation.Steppers.Stepper("Strength", "8 (-1)", "", null, Option.Id("scores:str=10,dex=13,con=14,int=15,wis=12,cha=8")),
                Creation.Steppers.Stepper("Dexterity", "13 (+1)", "", Option.Id("scores:str=8,dex=12,con=14,int=15,wis=13,cha=10"), Option.Id("scores:str=8,dex=14,con=13,int=15,wis=12,cha=10")),
                Creation.Steppers.Stepper("Constitution", "15 (+2)", "14 +1 background", Option.Id("scores:str=8,dex=14,con=13,int=15,wis=12,cha=10"), Option.Id("scores:str=8,dex=13,con=15,int=14,wis=12,cha=10")),
                Creation.Steppers.Stepper("Intelligence", "17 (+3)", "15 +2 background · Key for a Wizard", Option.Id("scores:str=8,dex=13,con=15,int=14,wis=12,cha=10"), null),
                Creation.Steppers.Stepper("Wisdom", "12 (+1)", "", Option.Id("scores:str=8,dex=13,con=14,int=15,wis=10,cha=12"), Option.Id("scores:str=8,dex=12,con=14,int=15,wis=13,cha=10")),
                Creation.Steppers.Stepper("Charisma", "10 (+0)", "", Option.Id("scores:str=10,dex=13,con=14,int=15,wis=12,cha=8"), Option.Id("scores:str=8,dex=13,con=14,int=15,wis=10,cha=12")),
            ),
        )

        // When
        val actual = RecordedView.of("creation-abilities").creation.steppers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the abilities read the hero as it stands beside them`() {
        // Given
        val expected = Creation.Hero(
            "Edric Quill", "Level 1 Elf Wizard · Sage",
            listOf(
                Sheet.Row("HP", "8", null, null, marked = false),
                Sheet.Row("AC", "11", null, null, marked = false),
                Sheet.Row("Speed", "30 ft", null, null, marked = false),
                Sheet.Row("Initiative", "+1", null, null, marked = false),
            ),
            listOf(
                Sheet.Row("STR", "-1", null, "8", marked = false),
                Sheet.Row("DEX", "+1", null, "13", marked = false),
                Sheet.Row("CON", "+2", null, "15", marked = false),
                Sheet.Row("INT", "+3", null, "17", marked = false),
                Sheet.Row("WIS", "+1", null, "12", marked = false),
                Sheet.Row("CHA", "+0", null, "10", marked = false),
            ),
            listOf(
                "Studied a spell for every problem.",
                "Good at Arcana, History, Investigation, Religion, Insight",
                "Spells: Fire Bolt, Ray of Frost, Shocking Grasp, Magic Missile, Shield, Sleep, Thunderwave",
                "Carries Dagger, Light Crossbow, Calligrapher’s Supplies",
            ),
        )

        // When
        val actual = RecordedView.of("creation-abilities").creation.hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the skills read an elfs pick with the one chosen apart from the one suggested`() {
        // Given
        val expected = listOf(
            Creation.Group(
                "Elf: a skill", "Choose 1.", Creation.Group.Layout.Chips,
                listOf(
                    Creation.Choice(Option.Id("pick:species-keen-senses=insight"), "Insight", "Wisdom", null, selected = true, recommended = false),
                    Creation.Choice(Option.Id("pick:species-keen-senses=perception"), "Perception", "Wisdom", null, selected = false, recommended = true),
                    Creation.Choice(Option.Id("pick:species-keen-senses=survival"), "Survival", "Wisdom", null, selected = false, recommended = false),
                ),
                folded = false,
            ),
        )

        // When
        val actual = RecordedView.of("creation-skills").creation.groups.filter { it.title == "Elf: a skill" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the skills read the picks for the story only folded away`() {
        // Given
        val expected = listOf(
            "Wizard: a skill" to false,
            "Wizard: a cantrip" to false,
            "More, for the story only" to true,
            "Wizard: a spell" to false,
            "More, for the story only" to true,
            "Elf: an option" to false,
            "Elf: a skill" to false,
            "Elf: your spellcasting ability for its spells" to false,
        )

        // When
        val actual = RecordedView.of("creation-skills").creation.groups.map { it.title to it.folded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the review reads each thing chosen with the answer that goes back to change it`() {
        // Given
        val expected = listOf(
            Creation.Review("Name", "Edric Quill", Option.Id("at:name")),
            Creation.Review("Species", "Elf", Option.Id("at:species")),
            Creation.Review("Class", "Wizard", Option.Id("at:class")),
            Creation.Review("Background", "Sage", Option.Id("at:background")),
            Creation.Review("Abilities", "STR 8 · DEX 13 · CON 15 · INT 17 · WIS 12 · CHA 10", Option.Id("at:abilities")),
            Creation.Review("Skills", "Arcana, History, Investigation, Religion, Insight, Wis", Option.Id("at:skills")),
            Creation.Review("Spells & picks", "Fire Bolt, Ray of Frost, Shocking Grasp, Magic Missile, Shield, Sleep, Thunderwave, Drow", Option.Id("at:skills")),
        )

        // When
        val actual = RecordedView.of("creation-review").creation.review

        // Then
        assertEquals(expected, actual)
    }
}
