package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.application.port.input.play.Trial
import com.yonatankarp.reroll.application.port.input.play.TryChoice
import com.yonatankarp.reroll.bot.fixtures.Place
import com.yonatankarp.reroll.bot.fixtures.Trail
import com.yonatankarp.reroll.bot.fixtures.ranWith
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

class VisitLimitTest {
    @Test
    fun `a scene is kept clear of its ending for twenty visits and no more`() {
        // Given
        var trials = 0
        val counting = TryChoice { _, option -> (if (option.value == "end") Trial.Ends else Trial.GoesOn).also { trials++ } }
        val trail = Trail(listOf("start" to Place.Fork(listOf("end" to "fell", "loop" to "start")), "fell" to Place.End(EndReason.Ending)))

        // When
        ranWith("1", "trail", "--avoid-endings", trails = mapOf("trail" to trail), tryChoice = counting)

        // Then
        assertEquals(40, trials)
    }
}
