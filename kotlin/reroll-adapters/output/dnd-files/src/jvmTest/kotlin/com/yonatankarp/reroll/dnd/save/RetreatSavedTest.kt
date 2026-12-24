package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

// What an encounter's monsters were as the party ran from its fight, as a save keeps it until a Long Rest: read back as
// it was, written only when the party has run from some fight, and refused as malformed where it could not have been:
// a monster standing on no Hit Points or exhausted to death, or listed as both standing and still to arrive.

private val THE_CHIEF = ActorId("rearguard:chief-1")

/** The rearguard as the party ran from it: the goblin standing on 3 Hit Points, the chief still to arrive. */
private val THE_RETREAT = Retreat(
    mapOf(THE_GOBLIN to Retreat.Foe(3, 0, Actor.Spent.Nothing, emptyList(), Actor.Exhaustion.of(0))),
    setOf(THE_CHIEF),
)

/** The JSON of the party running from the rearguard as [THE_RETREAT] says, with [from] replaced by [to]. */
private fun theRetreatWith(from: String, to: String) =
    aSaveTextWith(theJsonOfTheOneIn(aSaveHolding(events = listOf(DndEvent.Retreated(THE_REARGUARD, THE_RETREAT)))).replace(from, to))

private const val THE_RETREAT_AT = "save.log.0.events.1.retreat"

class RetreatSavedTest {
    @Test
    fun `a state keeping how the party left the rearguard reads back as it was`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF), retreats = mapOf(THE_REARGUARD to THE_RETREAT)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a state the party ran from no fight in writes no retreats`() {
        // Given
        val expected = false

        // When
        val actual = "\"retreats\"" in dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF)))).text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin left standing on no hit points, on negative temporary ones or exhausted to death is malformed at it`() {
        // Given
        val atTheGoblin = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_RETREAT_AT.standing.${THE_GOBLIN.value}"))
        val table = listOf(
            Triple("\"hp\":3", "\"hp\":0", atTheGoblin),
            Triple("\"tempHp\":0", "\"tempHp\":-1", atTheGoblin),
            Triple("\"exhaustion\":0", "\"exhaustion\":6", atTheGoblin),
        )
        val expected = table.map { it.third }

        // When
        val actual = table.map { (saved, damaged, _) -> dndJsonSaves.read(theRetreatWith(saved, damaged)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin both standing and still to arrive is malformed at the retreat`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_RETREAT_AT))

        // When
        val actual = dndJsonSaves.read(theRetreatWith("\"toArrive\":[\"${THE_CHIEF.value}\"]", "\"toArrive\":[\"${THE_GOBLIN.value}\"]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief listed twice as still to arrive is malformed at the retreat`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_RETREAT_AT))

        // When
        val actual = dndJsonSaves.read(theRetreatWith("\"toArrive\":[\"${THE_CHIEF.value}\"]", "\"toArrive\":[\"${THE_CHIEF.value}\",\"${THE_CHIEF.value}\"]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party running from the roadside reads back as run from the roadside`() {
        // Given
        val save = aSaveHolding(events = listOf(DndEvent.Retreated(Encounter.Id("roadside"), THE_RETREAT)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }
}
