package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Band
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Figures
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Odds
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The choices drawn on the way through the shipped fights played by the script.

private fun choice(id: String, label: String, detail: String? = null, figures: Figures? = null, band: Band? = null) =
    ChoiceGroup.Choice(Option.Id(id), label, detail, figures, band)

private fun text(entry: String) = SHIPPED_TEXTS.getValue(entry)

private val SHORTBOW = Figures("Shortbow", "80/320 ft", Odds.Bonus(2), "1d6 piercing")
private val SACRED_FLAME = text("srd52:spell/sacred-flame")
private val SACRED_FLAMES = Figures("Sacred Flame", "60 ft", Odds.Save(13, "Dex"), "1d8 radiant")
private val GUIDING_BOLT = "Each slot level above 1 adds 1d6 damage.\n\n${text("srd52:spell/guiding-bolt")}"
private val GUIDING_BOLTS = Figures("Guiding Bolt", "120 ft", Odds.Bonus(5), "4d6 radiant")

/** [this] row aimed at the roadside's goblin warrior [number], as its label names it among rows alike. */
private fun Figures.at(number: Int) = copy(aim = "Goblin Warrior $number (unhurt)")
private const val DASH = "Gain extra movement equal to your Speed for the rest of this turn."
private const val DODGE =
    "Until your next turn, attacks against you have Disadvantage and you have Advantage on Dexterity saving throws."
private const val DISENGAGE = "Your movement doesn't provoke Opportunity Attacks for the rest of this turn."
private const val STUDY =
    "A check to recall what you know about a creature. On a success you learn its AC and what damage it resists."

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

    // Dara Wynn's odds, from her sheet: the shortbow's +2 against a goblin's AC 15 hits on 8 in 20, Guiding Bolt's +5 on 11,
    // a goblin's Dexterity save of +2 against her DC 13 fails on 10, and her Arcana of +2 (Thaumaturge) meets DC 15 on 8:
    // each from 40 in 100 to 60, even odds.
    @Test
    fun `the clerics first turn is drawn under attacks cantrips actions spells and the rest each with its small print`() {
        // Given
        val expected = listOf(
            ChoiceGroup(
                "Attacks",
                listOf(
                    choice("weapon:srd52:item/shortbow|roadside:goblin-warrior-1", "Shortbow: Goblin Warrior 1 (unhurt)", figures = SHORTBOW.at(1), band = Band.EvenOdds),
                    choice("weapon:srd52:item/shortbow|roadside:goblin-warrior-2", "Shortbow: Goblin Warrior 2 (unhurt)", figures = SHORTBOW.at(2), band = Band.EvenOdds),
                ),
            ),
            ChoiceGroup(
                "Cantrips",
                listOf(
                    choice(
                        "spell:srd52:spell/sacred-flame|roadside:goblin-warrior-1",
                        "Sacred Flame: Goblin Warrior 1 (unhurt)",
                        SACRED_FLAME,
                        SACRED_FLAMES.at(1),
                        Band.EvenOdds,
                    ),
                    choice(
                        "spell:srd52:spell/sacred-flame|roadside:goblin-warrior-2",
                        "Sacred Flame: Goblin Warrior 2 (unhurt)",
                        SACRED_FLAME,
                        SACRED_FLAMES.at(2),
                        Band.EvenOdds,
                    ),
                ),
            ),
            ChoiceGroup(
                "Actions",
                listOf(
                    choice("tactic:dash", "Dash (30 ft more this turn)", DASH),
                    choice("tactic:dodge", "Dodge (attacks against you have Disadvantage)", DODGE),
                    choice("tactic:disengage", "Disengage (no Opportunity Attacks this turn)", DISENGAGE),
                    choice("tactic:study|roadside:goblin-warrior-1", "Study Goblin Warrior 1 (Arcana)", STUDY, band = Band.EvenOdds),
                    choice("tactic:study|roadside:goblin-warrior-2", "Study Goblin Warrior 2 (Arcana)", STUDY, band = Band.EvenOdds),
                ),
            ),
            ChoiceGroup(
                "Level 1 spells",
                listOf(
                    choice(
                        "spell:srd52:spell/bless|pick",
                        "Bless: choose up to 3 targets",
                        "Each slot level above 1 adds 1 target.\n\n${text("srd52:spell/bless")}",
                        Figures("Bless", "30 ft"),
                    ),
                    choice(
                        "spell:srd52:spell/cure-wounds|player",
                        "Cure Wounds: Dara Wynn (10 HP)",
                        "Each slot level above 1 adds 2d8 healing.\n\n${text("srd52:spell/cure-wounds")}",
                        Figures("Cure Wounds", "Touch", null, "2d8+3 healing"),
                    ),
                    choice(
                        "spell:srd52:spell/healing-word|player",
                        "Healing Word: Dara Wynn (10 HP)",
                        "Each slot level above 1 adds 2d4 healing.\n\n${text("srd52:spell/healing-word")}",
                        Figures("Healing Word", "60 ft", null, "2d4+3 healing"),
                    ),
                    choice(
                        "spell:srd52:spell/guiding-bolt|roadside:goblin-warrior-1",
                        "Guiding Bolt: Goblin Warrior 1 (unhurt)",
                        GUIDING_BOLT,
                        GUIDING_BOLTS.at(1),
                        Band.EvenOdds,
                    ),
                    choice(
                        "spell:srd52:spell/guiding-bolt|roadside:goblin-warrior-2",
                        "Guiding Bolt: Goblin Warrior 2 (unhurt)",
                        GUIDING_BOLT,
                        GUIDING_BOLTS.at(2),
                        Band.EvenOdds,
                    ),
                ),
                "2 slots",
            ),
            ChoiceGroup("Other", listOf(choice("move", "Move (30 ft left)"), choice("pass", "End your turn"))),
        )

        // When
        val actual = shown(ShownFight.RoadsideAsTheCleric).choicesOf("dnd5.5e:turn:player:1:ab0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblins turn names the cleric it can shoot and how hard its shortbow hits but not its bonus to hit`() {
        // Given
        val expected = listOf(
            ChoiceGroup(
                "Attacks",
                listOf(choice("monster:1|player", "Shortbow: Dara Wynn (10 HP)", figures = Figures("Shortbow", "80/320 ft", null, "1d6+2 piercing"))),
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
