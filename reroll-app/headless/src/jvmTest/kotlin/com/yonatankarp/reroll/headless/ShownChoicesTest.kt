package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// What a rule system's view draws as the choices must be the decision's options, each once and no other: a view that
// dropped or invented one would show the player a list that answers otherwise. Checked on every screen of every case
// the corpus lists, d6 and D&D alike, on the session each screen shows.
class ShownChoicesTest {
    @Test
    fun `the session checked after each command waits on the decision its screen shows`() {
        // Given
        val steps = watchedCases.flatMap { watched ->
            watched.played.mapIndexedNotNull { step, (played, session) -> played.screenOrNull()?.let { Triple(watched.named(step), it, session) } }
        }
        val expected = steps.map { (named, screen, _) -> named to screen.decision }

        // When
        val actual = steps.map { (named, _, session) -> named to session?.pending?.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every screen of every case draws each option the decision offers once as a choice a rest or a change from a sheet and no other`() {
        // Given
        val screens = watchedCases.flatMap { watched ->
            watched.played.mapIndexedNotNull { step, (_, session) ->
                session?.let { watched.named(step) to it }
            }
        }
        val expected = screens.map { (named, session) -> named to session.pending?.options.orEmpty().map { it.id.value }.sorted() }

        // When
        val actual = screens.map { (named, session) ->
            val drawn = session.choices.flatMap { it.choices }.map { it.option } + session.rests.map { it.option } + session.actions.map { it.option }
            named to drawn.map { it.value }.sorted()
        }

        // Then
        assertEquals(expected, actual)
    }
}
