package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Magic Resistance is read from its passives and plays, telling nothing; one that prints none has none.
class MonsterMagicResistanceReadTest {
    @Test
    fun `magic resistance is read and tells nothing while a stat block without it has none`() {
        // Given
        val expected = listOf(true to emptyList<NotPlayedYet>(), false to emptyList())

        // When
        val actual = listOf("passives: [{ kind: magicResistance }]", "passives: []").map { passives ->
            aMonsterWith(passives).let { it.monster.magicResistance to it.notPlayed }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each stat block the srd ships with magic resistance reads it and none is told of it`() {
        // Given
        val expected = 35 to emptyList<NotPlayedYet>()

        // When
        val read = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
        val actual = read.count { it.monster.magicResistance } to
            read.flatMap { it.notPlayed }.filter { it.piece == "magicResistance" }

        // Then
        assertEquals(expected, actual)
    }
}
