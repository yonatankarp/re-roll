package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.fixtures.OpensNothing
import com.yonatankarp.reroll.bot.fixtures.OpensTrail
import com.yonatankarp.reroll.bot.fixtures.ReplaysTheSame
import com.yonatankarp.reroll.bot.fixtures.TRAIL
import com.yonatankarp.reroll.bot.fixtures.aCrossroadsTo
import com.yonatankarp.reroll.bot.fixtures.aLineOfForks
import com.yonatankarp.reroll.bot.fixtures.reported
import com.yonatankarp.reroll.bot.fixtures.scene
import com.yonatankarp.reroll.fixtures.play.Answering
import com.yonatankarp.reroll.fixtures.seed.SeedsAfter
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TestingAnAdventureTest {
    @Test
    fun `each run starts the adventure from the next seed with no setting chosen`() {
        // Given
        val opens = OpensTrail(aLineOfForks(2), SeedsAfter("night"))
        val bot = RandomBot(opens, Answering, ReplaysTheSame, limit = 300)
        val noSettings = emptyMap<SystemSetting.Id, Option.Id>()
        val expected = listOf("night-0", "night-1", "night-2").map(::Seed) to List(3) { TRAIL to noSettings }

        // When
        val actual = bot.reported(runs = 3).runs.map { it.seed } to opens.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene no way leads to is reported unvisited after every run`() {
        // Given
        val expected = listOf(scene("unseen"))

        // When
        val actual = aBotOnTheCrossroads().reported(runs = 2).unvisited

        // Then
        assertEquals(expected, actual)
    }

    private fun aBotOnTheCrossroads() =
        RandomBot(OpensTrail(aCrossroadsTo(EndReason.Ending), SeedsAfter("bot")), Answering, ReplaysTheSame, limit = 300)

    @Test
    fun `an adventure that cannot be opened is refused for what is wrong with it as told`() {
        // Given
        val issues = listOf(Issue("trail", "scenes.yaml", "Unknown scene \"gate\""), Issue("trail", null, "No ending"))
        val told = listOf(issues, issues.reversed(), issues.drop(1))
        val expected = told

        // When
        val actual = told.map { said ->
            when (val tested = RandomBot(OpensNothing(said), Answering, ReplaysTheSame, limit = 300).test(TRAIL, runs = 2)) {
                is Tested.Refused -> tested.issues
                is Tested.Reported -> emptyList()
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bot cannot answer fewer than no decisions`() {
        // Given
        val expected = "A bot can't answer -1 decisions"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            RandomBot(OpensNothing(emptyList()), Answering, ReplaysTheSame, limit = -1)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bot tests an adventure in one run or more`() {
        // Given
        val bot = aBotOnTheCrossroads()
        val expected = listOf("A bot can't test an adventure in 0 runs", "A bot can't test an adventure in -1 runs") to 1

        // When
        val refused = listOf(0, -1).map { runs -> assertFailsWith<IllegalArgumentException> { bot.test(PluginId.of("trail"), runs) }.message }
        val actual = refused to bot.reported(runs = 1).runs.size

        // Then
        assertEquals(expected, actual)
    }
}
