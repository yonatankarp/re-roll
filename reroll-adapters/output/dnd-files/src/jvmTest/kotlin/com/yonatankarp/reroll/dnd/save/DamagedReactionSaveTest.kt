package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import kotlin.test.Test
import kotlin.test.assertEquals

// D&D saves holding a strike back's offer or a spell's saves that no run could have written: damage taken that sets off
// a Reaction is at least 1, and damage rolled is never negative. Each is refused as malformed where it stands.

private const val THE_FRAME = "save.log.0.events.1.frame"

private fun offeringAStrikeBackFor(amount: Int) = aSaveTextWith(
    pushed(
        """{"kind":"dnd5.5e:offerReaction","trigger":{"is":"damaged","bearer":"player","source":"rearguard:goblin-warrior-1","amount":$amount}}""",
    ),
)

private fun savingAgainstRolled(fire: Int) = aSaveTextWith(
    pushed(
        """{"kind":"dnd5.5e:savesAgainst","caster":"player","spell":"srd52:spell/magic-missile","rolled":{"Fire":$fire},""" +
            """"targets":["rearguard:goblin-warrior-1"],"released":[]}""",
    ),
)

class DamagedReactionSaveTest {
    @Test
    fun `an offer to strike back for no damage is malformed at its trigger`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_FRAME.trigger"))

        // When
        val actual = dndJsonSaves.read(offeringAStrikeBackFor(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer to strike back for 1 damage is read`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(offeringAStrikeBackFor(1)) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves against damage rolled below none are malformed at their step`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_FRAME))

        // When
        val actual = dndJsonSaves.read(savingAgainstRolled(-1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves against no damage rolled are read`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(savingAgainstRolled(0)) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }
}
