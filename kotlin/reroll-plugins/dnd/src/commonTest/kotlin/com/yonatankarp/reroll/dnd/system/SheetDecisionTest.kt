package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The sheet's one decision: the player's, answered by a change it offers, or by one typed.
class SheetDecisionTest {
    /** A decision as a test compares it: what it asks, and of whom. */
    private data class Asked(val id: String, val actor: ActorId, val prompt: String)

    @Test
    fun `the sheet asks the player to make their hero`() {
        // Given
        val expected = Asked("dnd5.5e:build:player:sheet", ActorId.PLAYER, "Make your hero.")

        // When
        val actual = theSheetDecisionAfter(readyHero(ROGUE)).let { Asked(it.id, it.actor, it.prompt) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answering the sheet runs the change offered under that answer on that sheet`() {
        // Given
        val decision = theSheetDecisionAfter(readyHero(ROGUE))
        val expected = DndFrame.ChangeSheet(theSheetAfter(readyHero(ROGUE)), SheetChange.ChooseSpecies(ORC))

        // When
        val actual = decision.answered(Option.Id("species:${ORC.id}"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a change the sheet doesn't offer, typed, asks the sheet again as it stands`() {
        // Given
        val decision = theSheetDecisionAfter(readyHero(ROGUE))
        val sheet = theSheetAfter(readyHero(ROGUE))
        val expected = DndFrame.ChangeSheet(sheet, SheetChange.Look(sheet.at))

        // When
        val actual = decision.answered(Option.Id("class:nowhere"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy begins the adventure as a ready rogue stands`() {
        // Given
        val decision = theSheetDecisionAfter(readyHero(ROGUE))
        val expected = Option.Id("accept")

        // When
        val actual = THE_RULES_WITH_COMPANIONS.decidePolicy(decision, aNewRun(THE_RULES_WITH_COMPANIONS), noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy begins the adventure as a hero built from nothing stands`() {
        // Given
        val decision = theSheetDecisionAfter(BUILD_YOURSELF)
        val expected = Option.Id("accept")

        // When
        val actual = THE_RULES_WITH_COMPANIONS.decidePolicy(decision, aNewRun(THE_RULES_WITH_COMPANIONS), noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two sheets made the same way are the same, and their decisions too`() {
        // Given
        val expected = theSheetDecisionAfter(readyHero(ROGUE), "species:${ORC.id}")

        // When
        val actual = theSheetDecisionAfter(readyHero(ROGUE), "species:${ORC.id}")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the options name what each change makes`() {
        // Given
        val expected = listOf(
            Option(Option.Id("at:species"), "Go to species"),
            Option(Option.Id("species:srd52:species/orc"), "Species: srd52:species/orc"),
            Option(Option.Id("class:srd52:class/cleric"), "Class: srd52:class/cleric"),
            Option(Option.Id("background:srd52:background/acolyte"), "Background: srd52:background/acolyte"),
            Option(Option.Id("method:pointBuy"), "Buy the scores with points"),
            Option(Option.Id("scores:str=15,dex=8,con=14,int=10,wis=13,cha=12"), "Scores: STR 15, DEX 8, CON 14, INT 10, WIS 13, CHA 12"),
            Option(Option.Id("increase:dex:2,int:1"), "+2 DEX, +1 INT"),
            Option(Option.Id("pick:skills=perception|insight|persuasion|athletics"), "Take Perception, Insight, Persuasion, Athletics"),
        )
        val shown = expected.map { it.id }

        // When
        val actual = theSheetDecisionAfter(readyHero(ROGUE)).options.filter { it.id in shown }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the review offers beginning the adventure, and before it the next part`() {
        // Given
        val expected = listOf(
            Option(Option.Id("next"), "Next"),
            Option(Option.Id("accept"), "Begin the adventure"),
            Option(Option.Id("method:standard"), "Use the standard array"),
        )
        val shown = expected.map { it.id }

        // When
        val actual = theSheetDecisionAfter(BUILD_YOURSELF, "method:pointBuy").options.filter { it.id in shown }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sheets that differ only in a pick are not the same`() {
        // Given
        val expected = theSheetAfter(readyHero(ROGUE))

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "pick:expertise=acrobatics|insight")

        // Then
        assertNotEquals(expected, actual)
    }
}
