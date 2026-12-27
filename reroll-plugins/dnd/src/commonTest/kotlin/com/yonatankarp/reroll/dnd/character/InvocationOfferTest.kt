package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.THAUMATURGY
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import kotlin.test.Test
import kotlin.test.assertEquals

// The Eldritch Invocations a warlock is offered: those it hasn't taken whose prerequisite it meets, in the order listed.

/** A made-up cantrip, 120 feet: one dart of 1d4 Force at a foe, no roll. */
private val A_DART_CANTRIP = Spell(
    testSpellId("dart"), Spell.Level.of(0), 120,
    Spell.Resolution.Automatic.Darts(
        Spell.Targets.Darts(1),
        Damage(Amount(Amount.Rolled(DiceExpression.of("1d4"), null), null), DamageType.Force),
    ),
)

/** A made-up cantrip, a touch: one of the caster's side is rid of Poisoned, no roll. */
private val A_CURING_CANTRIP = Spell(
    testSpellId("cure-poison"), Spell.Level.of(0), 5,
    Spell.Resolution.Automatic.Gives(
        Spell.Side.Allies, Spell.Targets.Creatures(1), Spell.Resolution.Automatic.Cure(setOf(Condition.Poisoned)),
    ),
)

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
    fun `a cantrip of darts dealing damage without a roll meets agonizing blast's prerequisite but not repelling blast's`() {
        // Given
        val expected = listOf(TAKING_AGONIZING_BLAST, TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(2, cantrips = listOf(A_DART_CANTRIP))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip giving without a roll and dealing no damage meets no cantrip prerequisite`() {
        // Given
        val expected = listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(2, cantrips = listOf(A_CURING_CANTRIP))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip the rules don't cast meets no cantrip prerequisite`() {
        // Given
        val expected = listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = offeredAt(2, cantrips = listOf(THAUMATURGY))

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

    @Test
    fun `a fire bolt learned at a sorcerer level meets no warlock cantrip prerequisite`() {
        // Given
        val build = buildOf(levels = listOf(level(SORCERER, spells(FIRE_BOLT)), level(WARLOCK))).built()
        val expected = listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)

        // When
        val actual = build.offered(invocations, WARLOCK, Level.of(2), emptyMap())

        // Then
        assertEquals(expected, actual)
    }
}
