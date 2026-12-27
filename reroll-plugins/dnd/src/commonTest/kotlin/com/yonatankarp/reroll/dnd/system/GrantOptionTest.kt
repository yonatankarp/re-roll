package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A story granting the player's character a character option, as a supernatural gift.

private val A_BLESSING = requireNotNull(ContentId.parse("test:supernatural-gift/blessing-of-the-forest"))
private val A_CHARM = requireNotNull(ContentId.parse("test:supernatural-gift/charm-of-heroism"))

class GrantOptionTest {
    @Test
    fun `the player's character is granted the option`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY, SRD_ROGUE))
        val expected = listOf(Occurrence.Own(DndEvent.OptionGranted(ActorId.PLAYER, A_BLESSING)))

        // When
        val actual = run.applying(DndEffect.GrantOption(A_BLESSING)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is granted before the player has a character`() {
        // Given
        val run = aNewRun()
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = run.applying(DndEffect.GrantOption(A_BLESSING)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the options granted are kept in the order granted`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(A_BLESSING, A_CHARM)

        // When
        val blessed = run.after(run.applying(DndEffect.GrantOption(A_BLESSING)).events)
        val actual = blessed.after(blessed.applying(DndEffect.GrantOption(A_CHARM)).events).player.granted

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grant names the option it grants`() {
        // Given
        val expected = listOf(A_BLESSING)

        // When
        val actual = DndEffect.GrantOption(A_BLESSING).references

        // Then
        assertEquals(expected, actual)
    }
}
