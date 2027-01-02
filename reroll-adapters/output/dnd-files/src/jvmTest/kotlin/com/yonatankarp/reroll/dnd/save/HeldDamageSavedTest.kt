package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The damage Undead Fortitude held off a creature, as a save keeps it beside the Hit Points the damage took: read back
// as it was, written only where some was held off, and refused where it is below none.

private const val THE_EVENT = "save.log.0.events.1"

private val ZOMBIE = ActorId("zombie")

/** 8 Slashing damage to the zombie, none of it taking a Hit Point, all of it held off. */
private val ALL_OF_IT_HELD = DndEvent.Damaged(ZOMBIE, 0, critical = false, massive = false, type = DamageType.Slashing, held = 8)

class HeldDamageSavedTest {
    @Test
    fun `damage held off reads back as it was`() {
        // Given
        val save = aSaveHolding(events = listOf(ALL_OF_IT_HELD))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage held off writes what was held off after the rest`() {
        // Given
        val expected = """{"kind":"dnd5.5e:damaged","actor":"zombie","amount":0,"critical":false,"massive":false,"type":"Slashing","held":8}"""

        // When
        val actual = theJsonOfTheOneIn(aSaveHolding(events = listOf(ALL_OF_IT_HELD)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage held off below none, which the rules refuse, is malformed at the event`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_EVENT))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith("""{"kind":"dnd5.5e:damaged","actor":"zombie","amount":0,"critical":false,"massive":false,"held":-1}"""),
        )

        // Then
        assertEquals(expected, actual)
    }
}
