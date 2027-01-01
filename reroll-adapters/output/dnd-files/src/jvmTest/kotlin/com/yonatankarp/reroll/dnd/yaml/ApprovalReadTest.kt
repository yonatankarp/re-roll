package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.system.DndEffect
import kotlin.test.Test
import kotlin.test.assertEquals

// What a story's approval reads as, and what the author is told when it is written wrong.
class ApprovalReadTest {
    @Test
    fun `an approval moves by what is written, below 0 a disapproval`() {
        // Given
        val expected: List<DndEffect> = listOf(DndEffect.Approval(1), DndEffect.Approval(-2))

        // When
        val actual = doing("dnd5.5e:approval", "{ by: 1 }").parts().effects + doing("dnd5.5e:approval", "{ by: -2 }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an approval moves by a whole number other than 0`() {
        // Given
        val expected = listOf(
            "dnd5.5e:approval.by: not written in any way allowed here",
            "dnd5.5e:approval.by: must be a whole number",
            "dnd5.5e:approval.by: missing, expected a number",
        )

        // When
        val actual = listOf("{ by: 0 }", "{ by: 1.5 }", "{}").flatMap { doing("dnd5.5e:approval", it).told() }

        // Then
        assertEquals(expected, actual)
    }
}
