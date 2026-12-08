package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.PACE
import com.yonatankarp.reroll.application.fixtures.PARLOUR
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.pace
import com.yonatankarp.reroll.application.fixtures.theShelf
import com.yonatankarp.reroll.application.port.input.content.Offered
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsForTest {
    @Test
    fun `an adventure under the house rules offers the pace with its options and steady chosen`() {
        // Given
        val expected = listOf(
            Triple(PACE, "Pace", listOf("slow" to "Slow", "steady" to "Steady", "swift" to "Swift") to pace("steady")),
        )

        // When
        val actual = SettingsForService(theShelf())(PARLOUR).settings.map {
            Triple(it.id, it.label, it.options.map { option -> option.id.value to option.label } to it.default)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure under d6 offers no settings`() {
        // Given
        val expected = emptyList<SystemSetting>()

        // When
        val actual = SettingsForService(theShelf())(LIGHTHOUSE).settings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be opened offers nothing and says why`() {
        // Given
        val expected = listOf(Issue("lighthouse", "scenes.yaml", "unknown scene \"attic\""))
        val shelf = Shelf(LIGHTHOUSE to Opened.Refused(expected))

        // When
        val actual = when (val offered = SettingsForService(shelf)(LIGHTHOUSE)) {
            is Offered.Refused -> offered.issues
            is Offered.Settings -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the settings are read from the adventure asked for`() {
        // Given
        val shelf = theShelf()
        val expected = listOf(PARLOUR)

        // When
        SettingsForService(shelf)(PARLOUR)
        val actual = shelf.opened

        // Then
        assertEquals(expected, actual)
    }

    private val Offered.settings: List<SystemSetting>
        get() = when (this) {
            is Offered.Settings -> settings
            is Offered.Refused -> error("Refused: $issues")
        }
}
