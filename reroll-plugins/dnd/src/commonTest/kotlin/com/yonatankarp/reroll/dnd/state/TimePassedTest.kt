package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Time passing outside a fight, as the party goes on to another scene: what lingers for hours runs down by them.

private val PLAYER = ActorId.PLAYER

/** A Blinded a foe left, lingering for [hours] past its fight. */
private fun blindedFor(hours: Int) = conditionFrom(Condition.Blinded).copy(lingers = ActiveEffect.Lingers.Hours(hours))

private fun aPartyUnder(vararg effects: ActiveEffect) = DndState(listOf(fighter(PLAYER, effects = effects.toList())))

private fun DndState.lingering(): List<Int?> =
    actors.getValue(PLAYER).effects.map { (it.lingers as? ActiveEffect.Lingers.Hours)?.hours }

class TimePassedTest {
    @Test
    fun `an hour passing runs a lingering effect down and ends one with an hour left`() {
        // Given
        val party = aPartyUnder(blindedFor(3), blindedFor(1))
        val expected = listOf<Int?>(2)

        // When
        val actual = party.after(DndEvent.TimePassed(1)).lingering()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three hours passing end an effect lingering for three and leave one lingering for five two hours`() {
        // Given
        val party = aPartyUnder(blindedFor(3), blindedFor(5))
        val expected = listOf<Int?>(2)

        // When
        val actual = party.after(DndEvent.TimePassed(3)).lingering()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going on to another scene passes an hour while an effect lingers for hours`() {
        // Given
        val party = aPartyUnder(blindedFor(2))
        val expected = listOf<DndEvent>(DndEvent.TimePassed(1))

        // When
        val actual = THE_RULES.sceneEntered(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going on to another scene passes no time the rules count while nothing lingers`() {
        // Given
        val party = aPartyUnder(conditionFrom(Condition.Blinded))
        val expected = emptyList<DndEvent>()

        // When
        val actual = THE_RULES.sceneEntered(party)

        // Then
        assertEquals(expected, actual)
    }
}
