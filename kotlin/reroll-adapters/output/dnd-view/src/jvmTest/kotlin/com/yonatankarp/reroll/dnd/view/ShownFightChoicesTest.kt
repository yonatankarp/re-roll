package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The choices drawn on the way through the shipped fights played by the script.

private fun choice(id: String, label: String, detail: String? = null) = ChoiceGroup.Choice(Option.Id(id), label, detail)

private fun text(entry: String) = SHIPPED_TEXTS.getValue(entry)

private const val SHORTBOW = "+2 to hit, 1d6 piercing damage on a hit."
private val SACRED_FLAME = "DC 13 DEX save, 1d8 radiant damage on a failure.\n\n${text("srd52:spell/sacred-flame")}"
private val GUIDING_BOLT = "+5 to hit, 4d6 radiant damage on a hit.\n\nEach slot level above 1 adds 1d6 damage.\n\n" +
    text("srd52:spell/guiding-bolt")
private const val DASH = "Gain extra movement equal to your Speed for the rest of this turn."
private const val DODGE =
    "Until your next turn, attacks against you have Disadvantage and you have Advantage on Dexterity saving throws."
private const val DISENGAGE = "Your movement doesn't provoke Opportunity Attacks for the rest of this turn."
private const val STUDY =
    "A check to recall what you know about a creature. On a DC 15 success you learn its AC and what damage it resists."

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
    fun `the clerics first turn is drawn under attacks cantrips actions spells and the rest each with its small print`() {
        // Given
        val expected = listOf(
            ChoiceGroup(
                "Attacks",
                listOf(
                    choice("weapon:srd52:item/shortbow|roadside:goblin-warrior-1", "Shortbow: Goblin Warrior 1 (unhurt)", SHORTBOW),
                    choice("weapon:srd52:item/shortbow|roadside:goblin-warrior-2", "Shortbow: Goblin Warrior 2 (unhurt)", SHORTBOW),
                ),
            ),
            ChoiceGroup(
                "Cantrips",
                listOf(
                    choice(
                        "spell:srd52:spell/sacred-flame|roadside:goblin-warrior-1",
                        "Sacred Flame: Goblin Warrior 1 (unhurt)",
                        SACRED_FLAME,
                    ),
                    choice(
                        "spell:srd52:spell/sacred-flame|roadside:goblin-warrior-2",
                        "Sacred Flame: Goblin Warrior 2 (unhurt)",
                        SACRED_FLAME,
                    ),
                ),
            ),
            ChoiceGroup(
                "Actions",
                listOf(
                    choice("tactic:dash", "Dash (30 ft more this turn)", DASH),
                    choice("tactic:dodge", "Dodge (attacks against you have Disadvantage)", DODGE),
                    choice("tactic:disengage", "Disengage (no Opportunity Attacks this turn)", DISENGAGE),
                    choice("tactic:study|roadside:goblin-warrior-1", "Study Goblin Warrior 1 (Arcana)", STUDY),
                    choice("tactic:study|roadside:goblin-warrior-2", "Study Goblin Warrior 2 (Arcana)", STUDY),
                ),
            ),
            ChoiceGroup(
                "Level 1 spells",
                listOf(
                    choice(
                        "spell:srd52:spell/bless|pick",
                        "Bless: choose up to 3 targets",
                        "No roll needed.\n\nEach slot level above 1 adds 1 target.\n\n${text("srd52:spell/bless")}",
                    ),
                    choice(
                        "spell:srd52:spell/cure-wounds|player",
                        "Cure Wounds: Dara Wynn (10 HP)",
                        "No roll needed.\n\nEach slot level above 1 adds 2d8 healing.\n\n${text("srd52:spell/cure-wounds")}",
                    ),
                    choice(
                        "spell:srd52:spell/healing-word|player",
                        "Healing Word: Dara Wynn (10 HP)",
                        "No roll needed.\n\nEach slot level above 1 adds 2d4 healing.\n\n${text("srd52:spell/healing-word")}",
                    ),
                    choice(
                        "spell:srd52:spell/guiding-bolt|roadside:goblin-warrior-1",
                        "Guiding Bolt: Goblin Warrior 1 (unhurt)",
                        GUIDING_BOLT,
                    ),
                    choice(
                        "spell:srd52:spell/guiding-bolt|roadside:goblin-warrior-2",
                        "Guiding Bolt: Goblin Warrior 2 (unhurt)",
                        GUIDING_BOLT,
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
    fun `a goblins turn names the cleric it can shoot and how hard its shortbow hits`() {
        // Given
        val expected = listOf(
            ChoiceGroup(
                "Attacks",
                listOf(choice("monster:1|player", "Shortbow: Dara Wynn (10 HP)", "+4 to hit, 1d6+2 piercing damage on a hit.")),
            ),
            ChoiceGroup(
                "Actions",
                listOf(
                    choice("tactic:bonus-disengage", "Disengage as a Bonus Action (no Opportunity Attacks this turn)"),
                    choice("tactic:dash", "Dash (30 ft more this turn)", DASH),
                    choice("tactic:dodge", "Dodge (attacks against you have Disadvantage)", DODGE),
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
