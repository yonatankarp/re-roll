package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.lighthouse
import com.yonatankarp.reroll.application.fixtures.scene
import com.yonatankarp.reroll.application.fixtures.theLighthouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.start
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SessionEqualityTest {
    private val game = Game(D6System, lighthouse)
    private val table = theLighthouse()
    private val start = Input.Start(emptyMap())
    private val opened = game.start(Seed("bot-0"), start)
    private val session = BoundSession(
        table, Seed("bot-0"), listOf(LogEntry(start, opened.events)), opened.state, opened.pending, listOf(scene("told")),
    )

    @Test
    fun `two runs of one table from one seed are the same session`() {
        // Given
        val expected = table.start(Seed("bot-0"), emptyMap())

        // When
        val actual = table.start(Seed("bot-0"), emptyMap())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a session differs from one of another table`() {
        // Given
        val expected = session

        // When
        val actual = session.copy(table = theLighthouse())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a session differs from one of another seed`() {
        // Given
        val expected = session

        // When
        val actual = session.copy(seed = Seed("bot-1"))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a session differs from one with another log`() {
        // Given
        val expected = session

        // When
        val actual = session.copy(log = emptyList())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a session differs from one whose run stands elsewhere`() {
        // Given
        val expected = session

        // When
        val actual = session.copy(state = game.start(Seed("bot-1"), start).state)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a session differs from one that waits on nothing`() {
        // Given
        val expected = session

        // When
        val actual = session.copy(waiting = null)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a session differs from one told something else`() {
        // Given
        val expected = session

        // When
        val actual = session.copy(lines = listOf(scene("told otherwise")))

        // Then
        assertNotEquals(expected, actual)
    }
}
