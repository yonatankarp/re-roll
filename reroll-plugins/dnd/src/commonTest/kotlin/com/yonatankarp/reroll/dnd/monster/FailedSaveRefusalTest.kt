package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// What a stat block's failed save may leave together: a maximum is lowered by damage the save deals, later damage comes
// alone, a Speed of 0 is held with a condition every failure gives, and a second failure needs a save made again.

private val NECROTIC = listOf(printed("1d8", null, DamageType.Necrotic))
private val LATER = Monster.Save.Rider.DamageAtItsTurnEnd(DiceExpression.of("2d4"), DamageType.Acid)
private val CHARMED = Monster.Afflict(Condition.Charmed, Monster.Lasting.Minutes(1))

private fun refusalOf(damage: List<Damage>, afflicts: List<Monster.Afflict>, vararg riders: Monster.Save.Rider): String? =
    assertFailsWith<IllegalArgumentException> {
        Monster.Save(Ability.Wisdom, Dc.of(13), damage, halved = false, afflicts, riders = riders.toList())
    }.message

class FailedSaveRefusalTest {
    @Test
    fun `a maximum lowered by a save that deals no damage is refused`() {
        // Given
        val expected = "Only a save that deals damage lowers a maximum by it"

        // When
        val actual = refusalOf(emptyList(), listOf(CHARMED), Monster.Save.Rider.LowersItsMaxHp)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `later damage beside a condition, or beside a lowered maximum, is refused`() {
        // Given
        val expected = List(2) { "A failed save that deals damage later leaves nothing else" }

        // When
        val actual = listOf(
            refusalOf(NECROTIC, listOf(CHARMED), LATER),
            refusalOf(NECROTIC, emptyList(), LATER, Monster.Save.Rider.LowersItsMaxHp),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a speed of 0 held with a condition not given, or given only on some failures, is refused`() {
        // Given
        val expected = List(2) { "A failed save holds a creature still only with a condition it gives on every failure" }

        // When
        val actual = listOf(
            refusalOf(NECROTIC, emptyList(), Monster.Save.Rider.HeldStill(Condition.Charmed)),
            refusalOf(NECROTIC, listOf(CHARMED.copy(failedBy = 5)), Monster.Save.Rider.HeldStill(Condition.Charmed)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second failure of a save not made again is refused`() {
        // Given
        val expected = "Only a save made again has a second failure"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            CHARMED.copy(worse = Monster.Afflict.Worse(Condition.Petrified, Monster.Lasting.Minutes(1)))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
