package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.FOG
import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.PACE
import com.yonatankarp.reroll.application.fixtures.PARLOUR
import com.yonatankarp.reroll.application.fixtures.SHORE
import com.yonatankarp.reroll.application.fixtures.STAIRS
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.lighthouse
import com.yonatankarp.reroll.application.fixtures.pace
import com.yonatankarp.reroll.application.fixtures.scene
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.fixtures.theLighthouse
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.start
import kotlin.test.Test
import kotlin.test.assertEquals

class ReplayRunTest {
    @Test
    fun `a run replayed from its start alone comes out as it was played`() {
        // Given
        val expected = aRunOf(LIGHTHOUSE, "bot-0")

        // When
        val actual = ReplayRunService(expected).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run replayed after its answers comes out as it was played`() {
        // Given
        val expected = aRunOf(LIGHTHOUSE, "bot-0").answering("0", "0", "0")

        // When
        val actual = ReplayRunService(expected).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run replayed after climbing the stairs once tells of them as they read on a first visit`() {
        // Given
        val expected = listOf(STAIRS)

        // When
        val actual = ReplayRunService(aRunOf(LIGHTHOUSE, "bot-0").answering("0")).session.told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run replayed to a dead end comes out as it was played`() {
        // Given
        val expected = aRunOf(LIGHTHOUSE, "bot-2").answering("0", "1")

        // When
        val actual = ReplayRunService(expected).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight replayed to a cost the player is asked comes out as it was played`() {
        // Given
        val expected = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "spendLuck")

        // When
        val actual = ReplayRunService(expected).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run started with a setting chosen replays with it`() {
        // Given
        val expected = aRunOf(PARLOUR, "tea", mapOf(PACE to pace("swift")))

        // When
        val actual = ReplayRunService(expected).session

        // Then
        assertEquals(expected, actual)
    }

    private val game = Game(D6System, lighthouse)
    private val table = theLighthouse()
    private val start = Input.Start(emptyMap())
    private val opened = game.start(Seed("bot-0"), start)

    @Test
    fun `a session that was not told what its run told replays to one that was`() {
        // Given
        val untold = BoundSession(
            table, Seed("bot-0"), listOf(LogEntry(start, opened.events)), opened.state, opened.pending, emptyList(),
        )
        val expected = table.start(Seed("bot-0"), emptyMap())

        // When
        val actual = ReplayRunService(untold).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a session whose log lost what its start brought about replays to one whose log has it`() {
        // Given
        val unlogged = BoundSession(
            table, Seed("bot-0"), listOf(LogEntry(start, emptyList())), opened.state, opened.pending,
            listOf(scene(FOG), scene(SHORE)),
        )
        val expected = table.start(Seed("bot-0"), emptyMap())

        // When
        val actual = ReplayRunService(unlogged).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a session that stands where another seed led replays to where its own seed leads`() {
        // Given
        val elsewhere = BoundSession(
            table, Seed("bot-0"), listOf(LogEntry(start, opened.events)), game.start(Seed("bot-1"), start).state,
            opened.pending, listOf(scene(FOG), scene(SHORE)),
        )
        val expected = table.start(Seed("bot-0"), emptyMap())

        // When
        val actual = ReplayRunService(elsewhere).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a session that forgot the decision its run waits on replays to one that waits on it`() {
        // Given
        val forgetful = BoundSession(
            table, Seed("bot-0"), listOf(LogEntry(start, opened.events)), opened.state, null, listOf(scene(FOG), scene(SHORE)),
        )
        val expected = table.start(Seed("bot-0"), emptyMap())

        // When
        val actual = ReplayRunService(forgetful).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run replayed after its answers is the same run`() {
        // Given
        val expected = true

        // When
        val actual = (ReplayRunService(aRunOf(LIGHTHOUSE, "bot-0").answering("0", "0", "0")) as? Replayed.Again)?.same

        // Then
        assertEquals(expected, actual)
    }

    // What a session tells is not the run's, so a session taken up from a save, which has told nothing yet, replays
    // to the same run.
    @Test
    fun `a session that was not told what its run told is the same run played again`() {
        // Given
        val untold = BoundSession(
            table, Seed("bot-0"), listOf(LogEntry(start, opened.events)), opened.state, opened.pending, emptyList(),
        )
        val expected = true

        // When
        val actual = (ReplayRunService(untold) as? Replayed.Again)?.same

        // Then
        assertEquals(expected, actual)
    }

    // Its save keeps what its log says happened, and its seed plays to more, so played again it is another run.
    @Test
    fun `a session whose log lost what its start brought about is not the same run played again`() {
        // Given
        val unlogged = BoundSession(
            table, Seed("bot-0"), listOf(LogEntry(start, emptyList())), opened.state, opened.pending,
            listOf(scene(FOG), scene(SHORE)),
        )
        val expected = false

        // When
        val actual = (ReplayRunService(unlogged) as? Replayed.Again)?.same

        // Then
        assertEquals(expected, actual)
    }
}
