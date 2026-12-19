package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// Whose entries win when plugins print the same name.

private val PLAYERS_HANDBOOK = PluginId.of("phb")
private val MONSTER_MANUAL = PluginId.of("monster-manual")
private val DUNGEON_MASTERS_GUIDE = PluginId.of("dmg")
private val SRD = PluginId.of("srd52")
private val XANATHARS_GUIDE = PluginId.of("xge")

class PrecedenceTest {
    @Test
    fun `the players handbook ranks first`() {
        // Given
        val expected = 0

        // When
        val actual = precedence(PLAYERS_HANDBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monster manual ranks second`() {
        // Given
        val expected = 1

        // When
        val actual = precedence(MONSTER_MANUAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dungeon masters guide ranks third`() {
        // Given
        val expected = 2

        // When
        val actual = precedence(DUNGEON_MASTERS_GUIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book the rules do not name ranks after the leading books`() {
        // Given
        val expected = 3

        // When
        val actual = precedence(XANATHARS_GUIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd ranks last`() {
        // Given
        val expected = 4

        // When
        val actual = precedence(SRD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `books met in any order rank the leading books first and the srd last`() {
        // Given
        val met = listOf(SRD, XANATHARS_GUIDE, DUNGEON_MASTERS_GUIDE, PLAYERS_HANDBOOK, MONSTER_MANUAL)
        val expected = listOf(PLAYERS_HANDBOOK, MONSTER_MANUAL, DUNGEON_MASTERS_GUIDE, XANATHARS_GUIDE, SRD)

        // When
        val actual = met.sortedBy(::precedence)

        // Then
        assertEquals(expected, actual)
    }
}
