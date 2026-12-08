package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

class ChoiceGroupTest {
    private val dodge = ChoiceGroup.Choice(Option.Id("dodge"), "Dodge", null)
    private val dash = ChoiceGroup.Choice(Option.Id("dash"), "Dash", null)

    @Test
    fun `a group keeps its choices as they were whatever becomes of the list given`() {
        // Given
        val choices = mutableListOf(dodge)
        val group = ChoiceGroup("Actions", choices)
        val expected = listOf(dodge)

        // When
        choices += dash
        val actual = group.choices

        // Then
        assertEquals(expected, actual)
    }
}
