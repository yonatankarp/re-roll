package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A sheet drawn for a decision keeps what the decision has no part in: the hero's portrait and the next fight.
class AnsweringSheetTest {
    @Test
    fun `answering keeps the sheets picture and next fight`() {
        // Given
        val expected = Sheet(
            ActorId("hero"), "Hero", null, emptyList(), emptyList(),
            nextFight = listOf("Ready"), picture = PicturePath.parse("books/assets/a/hero.webp"),
        )

        // When
        val actual = expected.answering(null)

        // Then
        assertEquals(expected, actual)
    }
}
