package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.fixtures.OpensTrail
import com.yonatankarp.reroll.bot.fixtures.Place
import com.yonatankarp.reroll.bot.fixtures.ReplaysTheSame
import com.yonatankarp.reroll.bot.fixtures.Trail
import com.yonatankarp.reroll.bot.fixtures.inputs
import com.yonatankarp.reroll.bot.fixtures.reported
import com.yonatankarp.reroll.fixtures.play.Answering
import com.yonatankarp.reroll.fixtures.seed.SeedsAfter
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// Resting: a scene's rests and what a sheet lets the player do between choices are never drawn among its choices; only
// a bot asked to rest takes a rest, the last one offered, drawing nothing for it.
class RestingTest {
    // A camp offering two choices, then two rests, then changing gear; resting leads on to the road, as does each choice.
    private val camp = Trail(
        listOf(
            "camp" to Place.Fork(
                listOf("1" to "road", "2" to "road", "rest:short" to "road", "rest:long" to "road", "equip:sword" to "road"),
                rests = setOf("rest:short", "rest:long"),
                actions = setOf("equip:sword"),
            ),
            "road" to Place.Fork(listOf("a" to "end", "b" to "end", "c" to "end")),
            "end" to Place.End(EndReason.Ending),
        ),
    )

    @Test
    fun `a bot asked to rest takes the last rest offered and the next decision draws as if it had drawn nothing`() {
        // Given
        val bot = RandomBot(OpensTrail(camp, SeedsAfter("bot")), Answering, ReplaysTheSame, limit = 300, rest = true)
        val dice = SeededDice(RngState.fromSeed("bot-0:bot"))
        val expected = listOf(inputs("camp" to "rest:long", "road" to "${'a' + dice.below(3)}"))

        // When
        val actual = bot.reported(runs = 1).runs.map { it.inputs }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bot not asked to rest draws only among the choices never a rest nor a change from the sheet`() {
        // Given
        val bot = RandomBot(OpensTrail(camp, SeedsAfter("bot")), Answering, ReplaysTheSame, limit = 300)
        val dice = SeededDice(RngState.fromSeed("bot-0:bot"))
        val expected = listOf(inputs("camp" to "${1 + dice.below(2)}", "road" to "${'a' + dice.below(3)}"))

        // When
        val actual = bot.reported(runs = 1).runs.map { it.inputs }

        // Then
        assertEquals(expected, actual)
    }
}
