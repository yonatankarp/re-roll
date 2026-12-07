package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.built
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.hallWith
import com.yonatankarp.reroll.story.fixtures.scene
import com.yonatankarp.reroll.story.fixtures.sceneId
import kotlin.test.Test
import kotlin.test.assertEquals

class AdventureScenesTest {
    @Test
    fun `an adventure names its scenes in the order it lists them`() {
        // Given
        val house = hallWith()
        val withoutTheCellar = listOf(scene("hall", choice(goto("attic"))), scene("attic"))
        val listings = listOf(house, house.reversed(), listOf(house[1], house[0], house[2]), withoutTheCellar)
        val expected = listOf(
            listOf("hall", "attic", "cellar"),
            listOf("cellar", "attic", "hall"),
            listOf("attic", "hall", "cellar"),
            listOf("hall", "attic"),
        ).map { names -> names.map(::sceneId) }

        // When
        val actual = listings.map { built(adventure(scenes = it)).sceneIds }

        // Then
        assertEquals(expected, actual)
    }
}
