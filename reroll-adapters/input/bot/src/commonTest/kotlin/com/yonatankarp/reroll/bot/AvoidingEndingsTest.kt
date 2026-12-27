package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.application.port.input.play.Trial
import com.yonatankarp.reroll.application.port.input.play.TryChoice
import com.yonatankarp.reroll.bot.fixtures.Place
import com.yonatankarp.reroll.bot.fixtures.Trail
import com.yonatankarp.reroll.bot.fixtures.ranWith
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AvoidingEndingsTest {
    private val ending = TryChoice { _, option -> if (option.value.startsWith("end")) Trial.Ends else Trial.GoesOn }

    private fun played(vararg ways: Pair<String, String>, flag: Boolean = true): List<String> {
        val trail = Trail(
            listOf(
                "start" to Place.Fork(ways.toList()),
                "fell" to Place.End(EndReason.Ending),
                "home" to Place.End(EndReason.Ending),
            ),
        )
        val flags = listOfNotNull("--avoid-endings".takeIf { flag }, "--rests").toTypedArray()
        return ranWith("50", "trail", *flags, trails = mapOf("trail" to trail), tryChoice = ending).out
    }

    @Test
    fun `an ending is taken only without the flag while another choice goes on`() {
        // When
        val avoided = played("end" to "fell", "go" to "home")
        val taken = played("end" to "fell", "go" to "home", flag = false)

        // Then
        assertTrue(avoided.any { it.contains("\"home\":50") } && avoided.none { it.contains("\"fell\"") }, "$avoided")
        assertTrue(taken.any { it.contains("\"fell\"") }, "$taken")
    }

    @Test
    fun `an ending is taken when every choice ends the adventure`() {
        // When
        val actual = played("end1" to "fell", "end2" to "home")

        // Then
        assertEquals("  Failures: 0", actual.last())
    }

    @Test
    fun `a loop only an ending leaves ends once the scene has been decided in too often`() {
        // When
        val actual = played("end" to "fell", "loop" to "start")

        // Then
        assertTrue(actual.any { it.contains("\"fell\":50") }, "$actual")
        assertEquals("  Failures: 0", actual.last())
    }
}
