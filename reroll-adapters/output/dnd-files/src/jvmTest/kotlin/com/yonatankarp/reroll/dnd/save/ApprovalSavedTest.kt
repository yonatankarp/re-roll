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
        val text = dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text
        val damaged = SavedText(text.replace(THE_WIZARDS_APPROVAL, THE_WIZARDS_APPROVAL.replace("wizard", "ally")))
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.0.state.system"))

        // When
        val actual = dndJsonSaves.read(damaged)

        // Then
        assertEquals(expected, actual)
    }
}

/** The wizard's approval, as a save of every kind of state writes it, beside the thief's under "ally". */
private const val THE_WIZARDS_APPROVAL = """"actor":"wizard","by":-1"""
