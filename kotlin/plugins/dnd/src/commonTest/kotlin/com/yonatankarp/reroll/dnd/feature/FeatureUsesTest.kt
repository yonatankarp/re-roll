package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest
import kotlin.test.Test
import kotlin.test.assertEquals

private val NONE = Formula(0, emptyList(), null)

class FeatureUsesTest {
    @Test
    fun `a feature's uses keep the recharges they were given`() {
        // Given: one use back on a Short Rest, then a Long Rest added after the uses are made
        val recharges = mutableMapOf(Rest.Short to Feature.Uses.Recharge.One)
        val uses = Feature.Uses(Pool.of("second-wind"), NONE, recharges)
        recharges[Rest.Long] = Feature.Uses.Recharge.All
        val expected = mapOf(Rest.Short to Feature.Uses.Recharge.One)

        // When
        val actual = uses.recharges

        // Then
        assertEquals(expected, actual)
    }
}
