package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertFalse

// Spending Heroic Inspiration takes it away.

class InspirationSpentTest {
    @Test
    fun `spending heroic inspiration leaves the creature without it`() {
        // Given
        val inspired = hero().after(DndEvent.InspirationGranted(HERO))

        // When
        val actual = inspired.after(DndEvent.InspirationSpent(HERO)).heroicInspiration

        // Then
        assertFalse(actual)
    }
}
