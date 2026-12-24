package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Saves holding a creature preparing what no run could have had it prepare: each is refused as malformed where the
// creature stands, never read; and what a step of preparing is taken for is written by its lower-camel name.

/** Where the wizard stands in a save whose state holds only it. */
private const val THE_WIZARD_SAVED = "save.log.0.events.0.state.system.actors.0"

/** A save whose state holds the wizard as [wizard] has it. */
private fun aSaveOf(wizard: Actor) = dndJsonSaves.write(aSaveHolding(state = DndState(listOf(wizard))))

class DamagedPreparingSaveTest {
    @Test
    fun `a wizard preparing a spell its book does not hold is malformed where it stands`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_WIZARD_SAVED))

        // When
        val actual = dndJsonSaves.read(aSaveOf(theWizard(listOf(SHIELD.id, GUIDING_BOLT.id))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard preparing more spells than its table allows, its book's four and one again, is malformed where it stands`() {
        // Given: its book holds four, all it may prepare at level 1, and the save names one of them twice over
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_WIZARD_SAVED))
        val five = SRD_WIZARD.build.preparedWith(null) + MAGIC_MISSILE.id

        // When
        val actual = dndJsonSaves.read(aSaveOf(theWizard(five)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard naming one prepared spell twice, though within what its table allows, is malformed where it stands`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_WIZARD_SAVED))

        // When
        val actual = dndJsonSaves.read(aSaveOf(theWizard(listOf(SHIELD.id, SHIELD.id))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with no character preparing a spell is malformed where it stands`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_WIZARD_SAVED))

        // When
        val actual = dndJsonSaves.read(aSaveOf(theWizard(listOf(SHIELD.id), build = null)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step of preparing after a long rest is written as longRest, and after a level as levelled`() {
        // Given
        val expected = listOf("levelled", "longRest")

        // When
        val actual = DndFrame.PrepareStep.Reason.entries.map { reason ->
            val json = theJsonOfTheOneIn(aSaveHolding(frames = listOf(DndFrame.PrepareStep(ActorId.PLAYER, reason))))
            Regex("\"reason\":\"([^\"]*)\"").find(json)?.groupValues?.get(1)
        }

        // Then
        assertEquals(expected, actual)
    }
}
