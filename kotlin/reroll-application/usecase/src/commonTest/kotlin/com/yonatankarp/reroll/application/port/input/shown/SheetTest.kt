package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

class SheetTest {
    private val hitPoints = Sheet.Row("HP", "12/12")
    private val armour = Sheet.Row("AC", "18")

    @Test
    fun `a sheet keeps its figures as they were whatever becomes of the list given`() {
        // Given
        val figures = mutableListOf(hitPoints)
        val sheet = Sheet(ActorId.PLAYER, "Sera", null, figures, emptyList())
        val expected = listOf(hitPoints)

        // When
        figures += armour
        val actual = sheet.summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet keeps its tags as they were whatever becomes of the list given`() {
        // Given
        val tags = mutableListOf("Poisoned")
        val sheet = Sheet(ActorId.PLAYER, "Sera", null, emptyList(), tags)
        val expected = listOf("Poisoned")

        // When
        tags += "Prone"
        val actual = sheet.tags

        // Then
        assertEquals(expected, actual)
    }
}
