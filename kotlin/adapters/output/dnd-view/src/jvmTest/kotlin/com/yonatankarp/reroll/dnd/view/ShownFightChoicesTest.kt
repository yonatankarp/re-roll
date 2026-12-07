package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The choices drawn on the way through the shipped fights played by the script.

private fun choice(id: String, label: String) = ChoiceGroup.Choice(Option.Id(id), label, null)

private fun Shown.choicesOf(decision: String): List<ChoiceGroup> = asked.first { it.decision == decision }.choices

class ShownFightChoicesTest {
    @Test
    fun `the character is chosen from the pregens each named for what it is`() {
        // Given
        val expected = listOf(
            ChoiceGroup(
                null,
                listOf(
                    choice("srd52:pregen/cleric", "Human Cleric"),
                    choice("srd52:pregen/fighter", "Human Fighter"),
                    choice("srd52:pregen/rogue", "Human Rogue"),
                    choice("srd52:pregen/wizard", "Human Wizard"),
                ),
            ),
        )

        // When
        val actual = shown(ShownFight.RoadsideAsTheCleric).choicesOf("dnd5.5e:chooseCharacter")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clerics first turn is drawn under attacks cantrips actions spells and the rest`() {
        // Given
        val expected = listOf(
            ChoiceGroup(
                "Attacks",
                listOf(
                    choice("weapon:srd52:item/shortbow|roadside:goblin-warrior-1", "Shortbow: Goblin Warrior 1 (unhurt)"),
                    choice("weapon:srd52:item/shortbow|roadside:goblin-warrior-2", "Shortbow: Goblin Warrior 2 (unhurt)"),
                ),
            ),
            ChoiceGroup(
                "Cantrips",
                listOf(
                    choice(
                        "spell:srd52:spell/sacred-flame|roadside:goblin-warrior-1",
                        "Sacred Flame: Goblin Warrior 1 (unhurt)",
                    ),
                    choice(
                        "spell:srd52:spell/sacred-flame|roadside:goblin-warrior-2",
                        "Sacred Flame: Goblin Warrior 2 (unhurt)",
                    ),
                ),
            ),
            ChoiceGroup(
                "Actions",
                listOf(
                    choice("tactic:dash", "Dash (30 ft more this turn)"),
                    choice("tactic:dodge", "Dodge (attacks against you have Disadvantage)"),
                    choice("tactic:disengage", "Disengage (no Opportunity Attacks this turn)"),
                    choice("tactic:study|roadside:goblin-warrior-1", "Study Goblin Warrior 1 (Arcana)"),
                    choice("tactic:study|roadside:goblin-warrior-2", "Study Goblin Warrior 2 (Arcana)"),
                ),
            ),
            ChoiceGroup(
                "Level 1 spells",
                listOf(
                    choice("spell:srd52:spell/bless|pick", "Bless: choose up to 3 targets"),
                    choice("spell:srd52:spell/cure-wounds|player", "Cure Wounds: Dara Wynn (10 HP)"),
                    choice("spell:srd52:spell/healing-word|player", "Healing Word: Dara Wynn (10 HP)"),
                    choice(
                        "spell:srd52:spell/guiding-bolt|roadside:goblin-warrior-1",
                        "Guiding Bolt: Goblin Warrior 1 (unhurt)",
                    ),
                    choice(
                        "spell:srd52:spell/guiding-bolt|roadside:goblin-warrior-2",
                        "Guiding Bolt: Goblin Warrior 2 (unhurt)",
                    ),
                ),
            ),
            ChoiceGroup("Other", listOf(choice("move", "Move (30 ft left)"), choice("pass", "End your turn"))),
        )

        // When
        val actual = shown(ShownFight.RoadsideAsTheCleric).choicesOf("dnd5.5e:turn:player:1:ab0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblins turn names the cleric it can shoot`() {
        // Given
        val expected = listOf(
            ChoiceGroup("Attacks", listOf(choice("monster:1|player", "Shortbow: Dara Wynn (10 HP)"))),
            ChoiceGroup(
                "Actions",
                listOf(
                    choice("tactic:bonus-disengage", "Disengage as a Bonus Action (no Opportunity Attacks this turn)"),
                    choice("tactic:dash", "Dash (30 ft more this turn)"),
                    choice("tactic:dodge", "Dodge (attacks against you have Disadvantage)"),
                ),
            ),
            ChoiceGroup("Other", listOf(choice("move", "Move (30 ft left)"), choice("pass", "End your turn"))),
        )

        // When
        val actual = shown(ShownFight.RoadsideAsTheCleric).choicesOf("dnd5.5e:turn:roadside:goblin-warrior-1:1:ab0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblins turn with no action left is one plain list`() {
        // Given
        val expected = listOf(
            ChoiceGroup(
                null,
                listOf(
                    choice("move", "Move (30 ft left)"),
                    choice("tactic:bonus-disengage", "Disengage as a Bonus Action (no Opportunity Attacks this turn)"),
                    choice("pass", "End your turn"),
                ),
            ),
        )

        // When
        val actual = shown(ShownFight.RoadsideAsTheCleric).choicesOf("dnd5.5e:turn:roadside:goblin-warrior-1:1:b0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the scale mail found is offered to put on before carrying on`() {
        // Given
        val expected = listOf(
            ChoiceGroup(null, listOf(choice("equip:srd52:item/scale-mail", "Equip Scale Mail"), choice("done", "Carry on"))),
        )

        // When
        val actual = shown(ShownFight.RearguardAsTheFighterOnHard).choicesOf("dnd5.5e:found:7:0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every decision of every fight shows each of its options once and no other`() {
        // Given
        val fights = ShownFight.entries.map(::shown)
        val expected = fights.map { fight -> fight.asked.map { it.options.sorted() } }

        // When
        val actual = fights.map { fight -> fight.asked.map { asked -> asked.choices.flatMap { it.choices }.map { it.option }.sorted() } }

        // Then
        assertEquals(expected, actual)
    }
}

private fun List<Option.Id>.sorted(): List<String> = map { it.value }.sorted()
