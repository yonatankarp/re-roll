package com.yonatankarp.reroll.application.content

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.PARLOUR
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.theLighthouse
import kotlin.test.Test
import kotlin.test.assertEquals

class ListAdventuresTest {
    private val ready = Opened.Ready(theLighthouse())

    @Test
    fun `the adventures are listed by id whatever order the shelf holds them in`() {
        // Given
        val shelf = Shelf(LIGHTHOUSE to ready, GOBLIN_AMBUSH to ready, PARLOUR to ready, HAUNTED_HOUSE to ready)
        val expected = listOf(GOBLIN_AMBUSH, HAUNTED_HOUSE, LIGHTHOUSE, PARLOUR)

        // When
        val actual = ListAdventures(shelf)()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure the shelf holds last is listed first when its id comes first`() {
        // Given
        val shelf = Shelf(PARLOUR to ready, LIGHTHOUSE to ready, HAUNTED_HOUSE to ready, GOBLIN_AMBUSH to ready)
        val expected = listOf(GOBLIN_AMBUSH, HAUNTED_HOUSE, LIGHTHOUSE, PARLOUR)

        // When
        val actual = ListAdventures(shelf)()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `listing the adventures reads the shelf once`() {
        // Given
        val shelf = Shelf(LIGHTHOUSE to ready, PARLOUR to ready)
        val expected = 1

        // When
        ListAdventures(shelf)()
        val actual = shelf.listed

        // Then
        assertEquals(expected, actual)
    }
}
