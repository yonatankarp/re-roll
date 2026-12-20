package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.yaml.seen
import kotlin.test.Test
import kotlin.test.assertEquals

// The ranger of a run of the goblin ambush has Favored Enemy at its first level: Hunter's Mark always prepared, cast
// without a slot with its uses, two at the first level, all back on a Long Rest.
class ShippedFavoredEnemyTest {
    @Test
    fun `favored enemy casts hunter's mark with its uses`() {
        // Given
        val expected = listOf<Any>(
            listOf("srd52:spell/hunter-s-mark"),
            "free casts" to (Pool.of("favored-enemy") to setOf("srd52:spell/hunter-s-mark")),
        )

        // When
        val ranger = goblinAmbushRulebook.classes.single { it.id.toString() == "srd52:class/ranger" }
        val actual = seen(ranger.grantsAt(Level.of(1)).single { it.id.toString() == "srd52:feature/favored-enemy" }).passives

        // Then
        assertEquals(expected, actual)
    }
}
