package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// What each companion thinks of the player's choices, as a save holds it.
class ApprovalSavedTest {
    @Test
    fun `a run where no companion's approval has moved writes none`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(theDyingCleric(pregen = null))))
        val expected = false

        // When
        val actual = "\"approval\"" in dndJsonSaves.write(save).text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run keeping one companion's approval twice is refused at the state`() {
        // Given
        val damaged = everyStateWithTheWizardsApprovalGivenTo(THE_THIEF.id.value)
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(damaged)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion who died after approving keeps its approval in a save`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_THIEF, THE_WIZARD), approval = mapOf(THE_WIZARD.id to -1)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save keeping the player's own approval is refused at the state`() {
        // Given
        val damaged = everyStateWithTheWizardsApprovalGivenTo("player")
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(damaged)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save keeping a monster's approval is refused at the state`() {
        // Given
        val damaged = everyStateWithTheWizardsApprovalGivenTo(THE_GOBLIN.value)
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(damaged)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save keeping the approval of someone not in the run is refused at the state`() {
        // Given
        val damaged = everyStateWithTheWizardsApprovalGivenTo("stranger")
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(damaged)

        // Then
        assertEquals(expected, actual)
    }
}

/** The wizard's approval, as a save of every kind of state writes it, beside the thief's under "ally". */
private const val THE_WIZARDS_APPROVAL = """"actor":"wizard","by":-1"""

/** Where a save holds its run's state. */
private const val THE_STATE = "save.log.0.events.0.state.system"

/** A save of every kind of state, the wizard's approval kept under [actor] in its place. */
private fun everyStateWithTheWizardsApprovalGivenTo(actor: String): SavedText {
    val text = dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text
    return SavedText(text.replace(THE_WIZARDS_APPROVAL, THE_WIZARDS_APPROVAL.replace("wizard", actor)))
}
