package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// Attunement ends at death, so no run saves a dead creature still attuned: such a save is refused as malformed where
// the creature stands, and the same creature dead and attuned to nothing reads back as it was.

/** Where the cleric stands in a save whose state holds only it. */
private const val THE_CLERIC_SAVED = "save.log.0.events.0.state.system.actors.0"

private val A_RING = listOf(srdItem("ring-of-protection"))

/** The dying cleric dead of a third failed Death Saving Throw, attuned to [attuned]. */
private fun theDeadCleric(attuned: List<ContentId>) =
    theDyingCleric(pregen = null, attuned = attuned, deathSaves = Actor.DeathSaves(0, Actor.DeathSaves.MOST))

class DamagedAttunementSaveTest {
    @Test
    fun `a dead hero still attuned to a ring is malformed where it stands`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_CLERIC_SAVED))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(theDeadCleric(A_RING))))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead hero attuned to nothing reads back as it was`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(theDeadCleric(emptyList()))))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero dead of a sixth level of exhaustion still attuned to a ring is malformed where it stands`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_CLERIC_SAVED))
        val exhausted = theDyingCleric(pregen = null, attuned = A_RING, exhaustion = Actor.Exhaustion.of(6))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(exhausted)))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slain goblin still attuned to a ring is malformed where it stands`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.0.state.system.actors.1"))
        val slain = Actor(
            THE_GOBLIN, Actor.Side.Enemy, 0, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(A_RING, emptyList()), null, false, Monster.Id(GOBLIN_WARRIOR),
            attuned = A_RING,
        )

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(theDeadCleric(emptyList()), slain)))))

        // Then
        assertEquals(expected, actual)
    }
}
