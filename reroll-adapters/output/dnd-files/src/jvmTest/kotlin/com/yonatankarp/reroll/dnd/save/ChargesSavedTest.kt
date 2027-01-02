package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A charged item's charges as a save keeps them: the charges each copy a creature carries has left, written only while
// one has spent some, and the copy a cast or an item used up names, written only past the first. A save holding charges
// no run could leave is refused as malformed.

/** The charges of the cleric's two humming wands, the first having spent one, as a save writes them. */
private const val THE_WANDS_CHARGES = """"charges":{"a:item/humming-wand":[6,7]}"""

/** The second copy of a wand, as a save names it. */
private const val THE_SECOND_COPY = """"copy":1"""

/** A save of the dying cleric carrying two humming wands and a mace, having spent [spent] from the wands. */
private fun aSaveOfTwoWands(spent: List<Int> = listOf(1, 0)): DndSave = aSaveHolding(
    state = DndState(
        listOf(
            theDyingCleric(
                SRD_CLERIC.id, items = listOf(A_HUMMING_WAND, A_HUMMING_WAND, srdItem("mace")),
                chargesSpent = mapOf(A_HUMMING_WAND to spent).filterValues { it.any { charges -> charges > 0 } },
            ),
        ),
    ),
)

/** The save of two wands with [THE_WANDS_CHARGES] written as [charges]. */
private fun twoWandsWith(charges: String): SavedText {
    val text = dndJsonSaves.write(aSaveOfTwoWands()).text
    require(text.split(THE_WANDS_CHARGES).size == 2) { "The save writes the wands' charges once" }
    return SavedText(text.replace(THE_WANDS_CHARGES, charges))
}

/** A save waiting on the player's turn offering to cast from its second humming wand. */
private val A_TURN_CASTING_FROM_THE_SECOND_WAND = aSaveHolding(
    resumes = listOf(
        TurnOf(ActorId.PLAYER, listOf(TurnChoice.Read(A_HUMMING_WAND, "Humming Wand", TurnChoice.Cast.Aim.LowestHitPoints, 1), TurnChoice.Pass)),
    ),
)

private fun malformed(read: SaveFormat.Read<*, *, *, *, *>): Boolean = (read as? SaveFormat.Read.Unreadable)?.flaw is SaveFlaw.Malformed

class ChargesSavedTest {
    @Test
    fun `the charges each wand has left are written with the creature`() {
        // Given
        val expected = true

        // When
        val actual = dndJsonSaves.write(aSaveOfTwoWands()).text.contains(THE_WANDS_CHARGES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `wands that have spent nothing write no charges`() {
        // Given
        val expected = false

        // When
        val actual = dndJsonSaves.write(aSaveOfTwoWands(listOf(0, 0))).text.contains(""""charges"""")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature's charges spent read back as they were`() {
        // Given
        val save = aSaveOfTwoWands(listOf(0, 4))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn casting from the second wand reads back with its copy`() {
        // Given
        val expected = SaveFormat.Read.Saved(A_TURN_CASTING_FROM_THE_SECOND_WAND)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(A_TURN_CASTING_FROM_THE_SECOND_WAND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `charges no run could leave are refused as malformed`() {
        // Given
        val charges = listOf(
            // Both wands full, which keeps no entry.
            """"charges":{"a:item/humming-wand":[7,7]}""",
            // A count for one of the two wands carried.
            """"charges":{"a:item/humming-wand":[6]}""",
            // A count for three.
            """"charges":{"a:item/humming-wand":[6,7,7]}""",
            // More than the wand's seven.
            """"charges":{"a:item/humming-wand":[8,7]}""",
            // Fewer than none.
            """"charges":{"a:item/humming-wand":[-1,7]}""",
            // An item with no charges, carried.
            """"charges":{"srd52:item/mace":[0]}""",
        )
        val expected = charges.map { true }

        // When
        val actual = charges.map { malformed(dndJsonSaves.read(twoWandsWith(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a first copy written where none is written for it is refused as malformed`() {
        // Given
        val saves = listOf(aSaveHolding(events = listOf(DndEvent.ItemUsed(ActorId.PLAYER, A_HUMMING_WAND, 1))), A_TURN_CASTING_FROM_THE_SECOND_WAND)
        val expected = saves.map { true }

        // When
        val actual = saves.map { save ->
            val text = dndJsonSaves.write(save).text
            require(text.split(THE_SECOND_COPY).size == 2) { "The save writes the second copy once" }
            malformed(dndJsonSaves.read(SavedText(text.replace(THE_SECOND_COPY, """"copy":0"""))))
        }

        // Then
        assertEquals(expected, actual)
    }
}
