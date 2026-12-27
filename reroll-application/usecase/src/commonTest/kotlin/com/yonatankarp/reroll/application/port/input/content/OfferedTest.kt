package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlin.test.Test
import kotlin.test.assertEquals

class OfferedTest {
    private fun aSetting(id: String) = SystemSetting(SystemSetting.Id(id), id, listOf(Option(Option.Id("on"), "On")), Option.Id("on"))

    @Test
    fun `the settings offered are kept when the callers list changes`() {
        // Given
        val pace = aSetting("pace")
        val settings = mutableListOf(pace)
        val offered = Offered.Settings(settings)
        val expected = listOf(pace)

        // When
        settings += aSetting("omens")
        val actual = offered.settings

        // Then
        assertEquals(expected, actual)
    }
}
