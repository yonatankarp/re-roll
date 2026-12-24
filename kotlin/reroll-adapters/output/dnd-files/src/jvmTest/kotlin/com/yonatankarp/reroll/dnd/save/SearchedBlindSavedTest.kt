package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A Search that saw none of the foes that hid, as a save keeps it: read back as it was, and refused as malformed
// without the one who searched.

class SearchedBlindSavedTest {
    @Test
    fun `a blind search reads back as it was`() {
        // Given
        val save = aSaveHolding(events = listOf(DndEvent.SearchedBlind(ActorId.PLAYER)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's blind search reads back as its own`() {
        // Given
        val save = aSaveHolding(events = listOf(DndEvent.SearchedBlind(ActorId("ally"))))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blind search naming no searcher is malformed at it`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.searcher"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith("""{"kind":"dnd5.5e:searchedBlind"}"""))

        // Then
        assertEquals(expected, actual)
    }
}
