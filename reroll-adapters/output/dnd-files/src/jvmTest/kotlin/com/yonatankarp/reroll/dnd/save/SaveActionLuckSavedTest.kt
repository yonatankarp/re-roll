package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.Luck
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The Luck Point a hero is asked about before a stat block's save action (#310 follow-up): the offer's roll is the
// monster's own turn step, stored in a save and read back as it was, before and after the point is chosen.

/** The goblin's save action printed second, forced on the player. */
private val THE_SAVE_ACTION = DndFrame.TakeAction(
    THE_GOBLIN, TurnChoice.Use(KnownAction.Id.Printed(1), ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(9)),
)

class SaveActionLuckSavedTest {
    @Test
    fun `a luck offer before a monster's save action reads back as it was`() {
        // Given
        val save = aSaveHolding(resumes = listOf(LuckOffer(ActorId.PLAYER, Passive.Lucky.Test.Save, THE_SAVE_ACTION, 2)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndSaves.read(dndSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster's save action with the point spent reads back with its mark`() {
        // Given
        val save = aSaveHolding(frames = listOf(THE_SAVE_ACTION.lucked(Luck.Spent)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndSaves.read(dndSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }
}
