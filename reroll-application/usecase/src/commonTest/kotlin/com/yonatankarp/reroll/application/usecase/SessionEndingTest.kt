package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.THE_ROAD_PAINTED
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What a session says of how the story ends and what it shows, the scene's title among it: the goblin ambush from the
// seed 1, whose road leads back to the village or into the fight and on to the safe road, painted and titled as the
// ambush shows them; its cost from bot-4; the haunted house's hallway from bot-3; and the lighthouse's locked door from
// bot-2.
class SessionEndingTest {
    @Test
    fun `turning back on the road ends the ambush early while checking the treeline carries it on`() {
        // Given
        val expected = setOf(Option.Id("1"))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").endsEarly

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fights one choice ends the ambush but nothing else carries it on so nothing ends it early`() {
        // Given
        val expected = emptySet<Option.Id>()

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").answering("0").endsEarly

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblins cost is the rule systems decision and ends nothing early`() {
        // Given
        val expected = emptySet<Option.Id>()

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0").endsEarly

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hallways choices both lead on so nothing ends the house early`() {
        // Given
        val expected = emptySet<Option.Id>()

        // When
        val actual = aRunOf(HAUNTED_HOUSE, "bot-3").endsEarly

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ended ambush offers nothing to end early`() {
        // Given
        val expected = emptySet<Option.Id>()

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").answering("1").endsEarly

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the safe road is the ending by its own title`() {
        // Given
        val expected = "The Road Is Safe"

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").answering("0", "0").ending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the village writes no title so the ending is its name read as words`() {
        // Given
        val expected = "Village"

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").answering("1").ending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story under way has no ending`() {
        // Given
        val expected: String? = null

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").answering("0").ending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story at a dead end has no ending`() {
        // Given
        val expected: String? = null

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-2").answering("0", "1").ending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the road shows its painting`() {
        // Given
        val expected = THE_ROAD_PAINTED

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").picture

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight shows no painting`() {
        // Given
        val expected: PicturePath? = null

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").answering("0").picture

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight is titled by its own title`() {
        // Given
        val expected = "Ambush"

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").answering("0").sceneTitle

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the road writes no title so its title is its name read as words`() {
        // Given
        val expected = "Road"

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").sceneTitle

        // Then
        assertEquals(expected, actual)
    }
}
