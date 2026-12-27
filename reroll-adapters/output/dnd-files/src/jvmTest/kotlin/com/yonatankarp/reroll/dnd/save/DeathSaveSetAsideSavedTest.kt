package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The other d20 of a Death Saving Throw with Advantage, as a save keeps it beside the one that counted: read back as
// it was, written only where a second die was rolled, read as none where it is absent, and refused where it is no d20.

private const val THE_EVENT = "save.log.0.events.1"

/** A death save's record with [setAside] (its JSON) as the die set aside. */
private fun aDeathSaveSettingAside(setAside: String) =
    aSaveTextWith("""{"kind":"dnd5.5e:deathSaveRolled","actor":"player","counts":15,"total":15,"setAside":$setAside}""")

/** The player's Death Saving Throw with Advantage: 15 counted, the 3 set aside. */
private val A_DEATH_SAVE_WITH_ADVANTAGE = DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.of(15), 15, D20Face.of(3))

/** The player's Death Saving Throw on one die. */
private val A_DEATH_SAVE_ON_ONE_DIE = DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.of(9), 9)

class DeathSaveSetAsideSavedTest {
    @Test
    fun `a death save with a die set aside reads back with the die it set aside`() {
        // Given
        val save = aSaveHolding(events = listOf(A_DEATH_SAVE_WITH_ADVANTAGE))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save with a die set aside writes the face it set aside`() {
        // Given
        val expected = """{"kind":"dnd5.5e:deathSaveRolled","actor":"player","counts":15,"total":15,"setAside":3}"""

        // When
        val actual = theJsonOfTheOneIn(aSaveHolding(events = listOf(A_DEATH_SAVE_WITH_ADVANTAGE)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save on one die writes no die set aside`() {
        // Given
        val expected = """{"kind":"dnd5.5e:deathSaveRolled","actor":"player","counts":9,"total":9}"""

        // When
        val actual = theJsonOfTheOneIn(aSaveHolding(events = listOf(A_DEATH_SAVE_ON_ONE_DIE)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save written with no die set aside reads as one with none`() {
        // Given
        val expected = SaveFormat.Read.Saved(aSaveHolding(events = listOf(A_DEATH_SAVE_WITH_ADVANTAGE.copy(setAside = null))))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith("""{"kind":"dnd5.5e:deathSaveRolled","actor":"player","counts":15,"total":15}"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save setting aside a face no d20 shows is refused as malformed`() {
        // Given
        val expected = listOf(0, 21).map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_EVENT)) }

        // When
        val actual = listOf(0, 21).map { dndJsonSaves.read(aDeathSaveSettingAside("$it")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save setting aside a text or a record is refused as malformed at the die`() {
        // Given
        val expected = listOf("\"3\"", "{}").map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.setAside")) }

        // When
        val actual = listOf("\"3\"", "{}").map { dndJsonSaves.read(aDeathSaveSettingAside(it)) }

        // Then
        assertEquals(expected, actual)
    }
}
