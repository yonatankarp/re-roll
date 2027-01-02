package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A turn offering to throw a vial, as a save keeps it: the thrower, the vial, its name and the creature it is aimed at.

/** A save waiting on the player's turn offering to throw the stinging vial at the goblin. */
private val A_TURN_THROWING_THE_VIAL = aSaveHolding(
    resumes = listOf(
        TurnOf(
            ActorId.PLAYER,
            listOf(
                TurnChoice.UseItem(ActorId.PLAYER, A_STINGING_VIAL, "Stinging Vial", TurnChoice.Cast.Aim.At(THE_GOBLIN, TurnChoice.Use.Looks.HitPoints(7))),
                TurnChoice.Pass,
            ),
        ),
    ),
)

/** How the throw's aim is written. */
private val AIMED_AT_THE_GOBLIN = """"aim":{"is":"at","target":"${THE_GOBLIN.value}","looks":{"is":"hitPoints","hp":7}}"""

class ItemThrownSavedTest {
    @Test
    fun `a turn throwing a vial reads back as it was`() {
        // Given
        val expected = SaveFormat.Read.Saved(A_TURN_THROWING_THE_VIAL)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(A_TURN_THROWING_THE_VIAL))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a throw aimed at anything but one creature is refused as malformed`() {
        // Given
        val text = dndJsonSaves.write(A_TURN_THROWING_THE_VIAL).text
        require(text.split(AIMED_AT_THE_GOBLIN).size == 2) { "The save writes the throw's aim once" }
        val expected = true

        // When
        val read = dndJsonSaves.read(SavedText(text.replace(AIMED_AT_THE_GOBLIN, """"aim":{"is":"lowestHitPoints"}""")))
        val actual = (read as? SaveFormat.Read.Unreadable)?.flaw is SaveFlaw.Malformed

        // Then
        assertEquals(expected, actual)
    }
}
