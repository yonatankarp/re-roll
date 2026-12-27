package com.yonatankarp.reroll.run.start

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.fixtures.HouseRules
import com.yonatankarp.reroll.run.fixtures.caravan
import com.yonatankarp.reroll.run.fixtures.omens
import com.yonatankarp.reroll.run.fixtures.pace
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

private fun weather(option: String) = SystemSetting.Id("weather") to Option.Id(option)

private fun settingsAgreedOn(chosen: Map<SystemSetting.Id, Option.Id>, system: HouseRules = HouseRules()) =
    Game(system, caravan()).opening(Seed("oasis"), chosen).state.system.settings

// The house rules have two settings: the pace (slow, steady or swift; steady unless chosen) and the omens (none or
// some; none unless chosen).
class OpeningSettingsTest {
    @Test
    fun `each setting is played at its default when nothing is chosen`() {
        // Given
        val expected = mapOf(pace("steady"), omens("none"))

        // When
        val actual = settingsAgreedOn(emptyMap())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a setting is played with the option chosen for it`() {
        // Given
        val expected = mapOf(
            mapOf(pace("swift")) to mapOf(pace("swift"), omens("none")),
            mapOf(omens("some")) to mapOf(pace("steady"), omens("some")),
            mapOf(pace("slow"), omens("some")) to mapOf(pace("slow"), omens("some")),
        )

        // When
        val actual = expected.keys.associateWith(::settingsAgreedOn)

        // Then
        assertEquals(expected, actual)
    }

    // A gallop is no pace, and swift is a pace and not an omen.
    @Test
    fun `an option that is not the settings own is played as its default`() {
        // Given
        val expected = mapOf(
            mapOf(pace("gallop")) to mapOf(pace("steady"), omens("none")),
            mapOf(omens("swift")) to mapOf(pace("steady"), omens("none")),
        )

        // When
        val actual = expected.keys.associateWith(::settingsAgreedOn)

        // Then
        assertEquals(expected, actual)
    }

    // The house rules have no weather.
    @Test
    fun `a choice for a setting the rule system does not have is dropped`() {
        // Given
        val expected = mapOf(
            mapOf(weather("rain")) to mapOf(pace("steady"), omens("none")),
            mapOf(pace("swift"), omens("some"), weather("rain")) to mapOf(pace("swift"), omens("some")),
        )

        // When
        val actual = expected.keys.associateWith(::settingsAgreedOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system with no settings is set up with none whatever is chosen`() {
        // Given
        val expected = emptyMap<SystemSetting.Id, Option.Id>()

        // When
        val actual = settingsAgreedOn(mapOf(pace("swift")), HouseRules(settings = emptyList()))

        // Then
        assertEquals(expected, actual)
    }
}
