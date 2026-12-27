package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.Luck
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The Luck Point a hero is asked about before the save a Legendary Action forces (#310): the offer's roll is the
// Legendary moment itself, stored in a save and read back as it was, before and after the point is chosen, and a
// moment marked with no Luck there is is refused as malformed.

private fun aMomentLucked(luck: String) = aSaveTextWith(
    pushed("""{"kind":"dnd5.5e:legendaryMoment","after":"rearguard:goblin-warrior-1","luck":"$luck"}"""),
)

class LegendaryLuckSavedTest {
    @Test
    fun `a luck offer before a legendary action's save reads back as it was`() {
        // Given
        val save = aSaveHolding(resumes = listOf(LuckOffer(ActorId.PLAYER, Passive.Lucky.Test.Save, LEGENDARY_LUCKY, 2)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndSaves.read(dndSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary moment with the point declined reads back with its mark`() {
        // Given
        val save = aSaveHolding(frames = listOf(LEGENDARY_LUCKY.lucked(Luck.Declined)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndSaves.read(dndSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary moment marked with no luck there is is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.luck"))

        // When
        val actual = dndJsonSaves.read(aMomentLucked("Lucky"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary moment with the point spent is read`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(aMomentLucked("Spent")) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }
}
