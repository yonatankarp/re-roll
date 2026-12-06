package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.AT_THE_SHORE
import com.yonatankarp.reroll.application.fixtures.CHEERED_IN
import com.yonatankarp.reroll.application.fixtures.COST
import com.yonatankarp.reroll.application.fixtures.FIGHT
import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.LIT
import com.yonatankarp.reroll.application.fixtures.LOCKED
import com.yonatankarp.reroll.application.fixtures.ON_THE_STAIRS
import com.yonatankarp.reroll.application.fixtures.QUIET_HARBOUR
import com.yonatankarp.reroll.application.fixtures.ROAD
import com.yonatankarp.reroll.application.fixtures.SAFE_ROAD
import com.yonatankarp.reroll.application.fixtures.SHORE_AGAIN
import com.yonatankarp.reroll.application.fixtures.STAIRS
import com.yonatankarp.reroll.application.fixtures.STAIRS_AGAIN
import com.yonatankarp.reroll.application.fixtures.Screen
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.aSceneScreen
import com.yonatankarp.reroll.application.fixtures.anEndScreen
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.choice
import com.yonatankarp.reroll.application.fixtures.screen
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionAnswerTest {
    private fun costOf(foe: String) = Screen(
        ROAD, emptyList(), "d6:cost:roadside:$foe", ActorId.PLAYER, COST,
        listOf(choice("spendLuck", "Spend your luck"), choice("takeTime", "Take your time")), null,
    )

    @Test
    fun `climbing the stairs shows them as they read on a first visit`() {
        // Given
        val expected = aSceneScreen("stairs", STAIRS, listOf(STAIRS), *ON_THE_STAIRS)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-0").answering("0").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `coming back down to the shore tells of the tide risen since the first visit`() {
        // Given
        val expected = aSceneScreen("shore", SHORE_AGAIN, listOf(SHORE_AGAIN), *AT_THE_SHORE)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-0").answering("0", "0").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `climbing the stairs again shows them as they read on a second visit`() {
        // Given
        val expected = aSceneScreen("stairs", STAIRS_AGAIN, listOf(STAIRS_AGAIN), *ON_THE_STAIRS)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-0").answering("0", "0", "0").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lighting the lamp ends the adventure at the lamp with nothing left to decide`() {
        // Given
        val expected = anEndScreen(LIT, EndReason.Ending)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-0").answering("0", "0", "0", "1").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp that will not light leaves the party at a locked door with no way on`() {
        // Given
        val expected = anEndScreen(LOCKED, EndReason.DeadEnd)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-2").answering("0", "1").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rowing back with luck to spare tells of the fishermen cheering the party in`() {
        // Given
        val expected = anEndScreen(CHEERED_IN, EndReason.Ending)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-3").answering("1").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rowing back without luck to spare tells of a quiet harbour`() {
        // Given
        val expected = anEndScreen(QUIET_HARBOUR, EndReason.Ending)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-2").answering("1").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `checking the treeline puts the cost of the first goblin to the player on the road`() {
        // Given
        val expected = costOf("d6-base:foe/goblin")

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending luck on the first goblin puts the cost of the chief to the player`() {
        // Given
        val expected = costOf("goblin-ambush:foe/chief")

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "spendLuck").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking time over the first goblin puts its cost to the player again`() {
        // Given
        val expected = costOf("d6-base:foe/goblin")

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking time over the chief brings the party to the fight`() {
        // Given
        val expected = aSceneScreen("fight", FIGHT, listOf(FIGHT), choice("0", "Drive them off"))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "spendLuck", "takeTime").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `driving the goblins off ends the adventure on the safe road`() {
        // Given
        val expected = anEndScreen(SAFE_ROAD, EndReason.Ending)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "spendLuck", "takeTime", "0").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each answer is logged with the decision it answers after the start`() {
        // Given
        val expected = listOf(
            Input.Start(emptyMap()),
            Input.Answer("scene:road", Option.Id("0")),
            Input.Answer("d6:cost:roadside:d6-base:foe/goblin", Option.Id("spendLuck")),
            Input.Answer("d6:cost:roadside:goblin-ambush:foe/chief", Option.Id("takeTime")),
            Input.Answer("scene:fight", Option.Id("0")),
        )

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "spendLuck", "takeTime", "0").inputs

        // Then
        assertEquals(expected, actual)
    }
}
