package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Pack Tactics is read from its passives and plays, telling nothing; one that prints none has none.
class MonsterPackTacticsReadTest {
    @Test
    fun `pack tactics is read and tells nothing`() {
        // Given
        val expected = true to emptyList<NotPlayedYet>()

        // When
        val actual = aMonsterWith("passives: [{ kind: packTactics }]").let { it.monster.packTactics to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block without pack tactics has none`() {
        // Given
        val expected = false

        // When
        val actual = aMonsterWith("passives: []").monster.packTactics

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each stat block the srd ships with pack tactics reads it and none is told of it`() {
        // Given: the srd52 monsters file writes 18 packTactics passives
        val expected = 18 to emptyList<NotPlayedYet>()

        // When
        val read = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
        val actual = read.count { it.monster.packTactics } to
            read.flatMap { it.notPlayed }.filter { it.piece == "packTactics" }

        // Then
        assertEquals(expected, actual)
    }
}
