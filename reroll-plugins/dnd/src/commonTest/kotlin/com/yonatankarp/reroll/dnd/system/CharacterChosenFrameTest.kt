package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a frame gave, as a test compares it. */
private data class Ran(val events: List<Occurrence<DndEvent>>, val next: List<Next<DndFrame, DndResume>>)

private fun choosing(pregen: Pregen): Ran {
    val result = THE_RULES.runFrame(DndFrame.CharacterChosen(pregen), aNewRun(), noDice())
    return Ran(result.events, result.next)
}

class CharacterChosenFrameTest {
    @Test
    fun `choosing the fighter gives the player its build and gear at its full 12 hit points, as its hero`() {
        // Given
        val gear = listOf("longsword", "shortbow", "chain-mail", "shield").map(::srdItem)
        val chosen = DndEvent.CharacterChosen(ActorId.PLAYER, SRD_FIGHTER.build, gear, 12, SRD_FIGHTER.id, "Hollis Brand")
        val expected = Ran(listOf(Occurrence.Own(chosen)), emptyList())

        // When
        val actual = choosing(SRD_FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing the wizard starts it at its full 8 hit points`() {
        // Given
        val gear = listOf("dagger", "shortbow", "arcane-focus").map(::srdItem)
        val chosen = DndEvent.CharacterChosen(ActorId.PLAYER, SRD_WIZARD.build, gear, 8, SRD_WIZARD.id, "Corin Vale")
        val expected = Ran(listOf(Occurrence.Own(chosen)), emptyList())

        // When
        val actual = choosing(SRD_WIZARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the rogue is chosen the player plays it with its gear at 10 hit points`() {
        // Given
        val gear = listOf("shortsword", "shortbow", "leather-armor", "thieves-tools").map(::srdItem)
        val expected = aPlayerWithNoCharacter().copy(
            build = SRD_ROGUE.build,
            pregen = SRD_ROGUE.id,
            hp = 10,
            inventory = Actor.Inventory(gear, emptyList()),
            name = "Nell Tanner",
        )

        // When
        val actual = aRunAs(SRD_ROGUE).player

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen that names no hero is chosen under its own name`() {
        // Given
        val expected = "Human Fighter"
        val unnamed = Pregen(SRD_FIGHTER.id, SRD_FIGHTER.name, SRD_FIGHTER.build, SRD_FIGHTER.equipment)

        // When
        val actual = THE_RULES.runFrame(DndFrame.CharacterChosen(unnamed), aNewRun(), noDice()).events
            .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.CharacterChosen>().single().name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the cleric is chosen the player is at 10 hit points`() {
        // Given
        val expected = 10

        // When
        val actual = aRunAs(SRD_CLERIC).player.hp

        // Then
        assertEquals(expected, actual)
    }
}
