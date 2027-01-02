package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The face a Death Saving Throw's d20 showed where it counts as a 20, as a save keeps it: read back as it was, written
// only where it differs from what it counts as, and refused where it is that face, above it or no d20's.

private const val THE_EVENT = "save.log.0.events.1"

private val AN_18_COUNTING_AS_20 = DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.TWENTY, 20, natural = D20Face.of(18))

private val A_TWENTY = DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.TWENTY, 20)

/** A death save's record that counts as 19 with [natural] (its JSON) as the face its die showed. */
private fun aDeathSaveShowing(natural: String) =
    aSaveTextWith("""{"kind":"dnd5.5e:deathSaveRolled","actor":"player","counts":19,"total":19,"natural":$natural}""")

class DeathSaveNaturalSavedTest {
    @Test
    fun `a death save that counts as a 20 reads back with the 18 its die showed`() {
        // Given
        val save = aSaveHolding(events = listOf(AN_18_COUNTING_AS_20))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save writes the face its die showed only where it counts as another`() {
        // Given
        val expected = listOf(
            """{"kind":"dnd5.5e:deathSaveRolled","actor":"player","counts":20,"total":20,"natural":18}""",
            """{"kind":"dnd5.5e:deathSaveRolled","actor":"player","counts":20,"total":20}""",
        )

        // When
        val actual = listOf(AN_18_COUNTING_AS_20, A_TWENTY).map { theJsonOfTheOneIn(aSaveHolding(events = listOf(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die showing the face it counts as, one above it or none of a d20's is refused as malformed`() {
        // Given
        val expected = listOf(19, 20, 0, 21).map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_EVENT)) }

        // When
        val actual = listOf(19, 20, 0, 21).map { dndJsonSaves.read(aDeathSaveShowing("$it")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die showing a text is refused as malformed at the die`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.natural"))

        // When
        val actual = dndJsonSaves.read(aDeathSaveShowing("\"18\""))

        // Then
        assertEquals(expected, actual)
    }
}
