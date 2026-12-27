package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_ROGUE
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// A character is named for the hero of the pregen it was chosen as, which it keeps whatever its build becomes: here the
// fighter pregen, Hollis Brand, playing the rogue's build.

class PregenNamesTest {
    @Test
    fun `a character chosen as a pregen is named for its hero whatever its build`() {
        // Given
        val playingTheRogue = HOLLIS_CHOSEN.withHollis(build = SRD_ROGUE.build)
        val expected = "Hollis Brand is down!"

        // When
        val actual = told(NarrativeEvent.ActorDowned(ActorId.PLAYER), playingTheRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing a pregen names its hero beside what the build is`() {
        // Given
        val choice = DndEvent.CharacterChosen(ActorId.PLAYER, SRD_ROGUE.build, SRD_ROGUE.equipment, 10, SRD_FIGHTER.id)
        val expected = "You are playing Hollis Brand, a Human Rogue."

        // When
        val actual = told(choice, aNewRun())

        // Then
        assertEquals(expected, actual)
    }
}
