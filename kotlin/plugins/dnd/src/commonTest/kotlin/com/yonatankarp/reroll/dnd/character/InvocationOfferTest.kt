package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.LIGHT
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import kotlin.test.Test
import kotlin.test.assertEquals

// The Eldritch Invocations a warlock is offered: those it hasn't taken whose prerequisite it meets, in the order listed.
class InvocationOfferTest {
    private val invocations = CharacterClass.Choice.Invocations(
        1,
        listOf(TAKING_AGONIZING_BLAST, TAKING_ELDRITCH_MIND, TAKING_REPELLING_BLAST, TAKING_PACT_OF_THE_BLADE, TAKING_THIRSTING_BLADE),
    )

    // A warlock of one level, knowing [cantrips] (or other spells) and having taken [taken], offered the invocations as it goes up to [goingUpTo].
    private fun offeredAt(goingUpTo: Int, cantrips: List<ListedSpell> = emptyList(), taken: List<Invocation> = emptyList()): List<Pick> {
        val answers = listOfNotNull(cantrips.takeIf { it.isNotEmpty() }?.let(CharacterBuild.Answer::Spells)) +
            taken.map(CharacterBuild.Answer::Invocation)
        return buildOf(levels = listOf(level(WARLOCK, *answers.toTypedArray()))).built()
            .offered(invocations, WARLOCK, Level.of(goingUpTo), emptyMap())
    }

    @Test
    fun `a warlock going up to its first level is offered the invocations that need nothing`() {
        // Given
        val expected = listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation taken is not offered again`() {
        // Given
        val expected = listOf(TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(1, taken = listOf(TAKING_ELDRITCH_MIND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip dealing damage on a failed save meets agonizing blast's prerequisite but not repelling blast's`() {
        // Given
        val expected = listOf(TAKING_AGONIZING_BLAST, TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(2, cantrips = listOf(SACRED_FLAME))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip dealing damage with an attack roll meets both blasts' prerequisites`() {
        // Given
        val expected = listOf(TAKING_AGONIZING_BLAST, TAKING_ELDRITCH_MIND, TAKING_REPELLING_BLAST, TAKING_PACT_OF_THE_BLADE)
            .map(Pick::Invocation)

        // When
        val actual = offeredAt(2, cantrips = listOf(FIRE_BOLT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip the rules don't cast meets no cantrip prerequisite`() {
        // Given
        val expected = listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(2, cantrips = listOf(LIGHT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation needing another is offered once that one is taken`() {
        // Given
        val expected = listOf(TAKING_ELDRITCH_MIND, TAKING_THIRSTING_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(5, taken = listOf(TAKING_PACT_OF_THE_BLADE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation needing another is not offered without it`() {
        // Given
        val expected = listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warlock below an invocation's level is not offered it, though it knows the cantrip it needs`() {
        // Given
        val expected = listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(1, cantrips = listOf(FIRE_BOLT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell of a higher level meets no cantrip prerequisite`() {
        // Given
        val expected = listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(2, cantrips = listOf(GUIDING_BOLT))

        // Then
        assertEquals(expected, actual)
    }
}
