package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.beatFired
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.sceneId
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The director's turn where a story of the ford stands, with the player's luck and the die answering [die]: the
 * beat that fires with the scene it cuts to, or none, and each count the die was asked to roll below.
 */
private class Directed(
    val story: String,
    val luck: Int?,
    val die: Int,
    fires: Pair<String, String>?,
    val asked: List<Int>,
) {
    val name = "$story, luck $luck, die $die"
    val came = when (fires) {
        null -> Came(null, emptyList(), emptyList())
        else -> Came(null, listOf(beatFired(fires.first)), listOf(sceneId(fires.second)))
    }
}

private fun directed(story: String, luck: Int?, die: Int, fires: Pair<String, String>?, asked: List<Int>) =
    Directed(story, luck, die, fires, asked)

// "the director" rows of oracle-story8.ts, as it prints them for Kotlin: for each story, every answer the die can
// give. The storm weighs 2, the toll 1 (while nobody has fought), luck 3 (with luck of 2 or more), late 1 (once the
// flood is at 2).
private val DIRECTED = listOf(
    // <directed>
    directed("nowhere", null, 0, null, emptyList()),
    directed("on the bank", null, 0, "storm" to "squall", listOf(3)),
    directed("on the bank", null, 1, "storm" to "squall", listOf(3)),
    directed("on the bank", null, 2, "toll" to "tollgate", listOf(3)),
    directed("on the bank", 1, 0, "storm" to "squall", listOf(3)),
    directed("on the bank", 1, 1, "storm" to "squall", listOf(3)),
    directed("on the bank", 1, 2, "toll" to "tollgate", listOf(3)),
    directed("on the bank", 2, 0, "storm" to "squall", listOf(6)),
    directed("on the bank", 2, 1, "storm" to "squall", listOf(6)),
    directed("on the bank", 2, 2, "toll" to "tollgate", listOf(6)),
    directed("on the bank", 2, 3, "luck" to "shrine", listOf(6)),
    directed("on the bank", 2, 4, "luck" to "shrine", listOf(6)),
    directed("on the bank", 2, 5, "luck" to "shrine", listOf(6)),
    directed("shut in", null, 0, "storm" to "squall", listOf(2)),
    directed("shut in", null, 1, "storm" to "squall", listOf(2)),
    directed("shut in", 2, 0, "storm" to "squall", listOf(5)),
    directed("shut in", 2, 1, "storm" to "squall", listOf(5)),
    directed("shut in", 2, 2, "luck" to "shrine", listOf(5)),
    directed("shut in", 2, 3, "luck" to "shrine", listOf(5)),
    directed("shut in", 2, 4, "luck" to "shrine", listOf(5)),
    directed("flooded", null, 0, "storm" to "squall", listOf(4)),
    directed("flooded", null, 1, "storm" to "squall", listOf(4)),
    directed("flooded", null, 2, "toll" to "tollgate", listOf(4)),
    directed("flooded", null, 3, "late" to "camp", listOf(4)),
    directed("flooded", 3, 0, "storm" to "squall", listOf(7)),
    directed("flooded", 3, 1, "storm" to "squall", listOf(7)),
    directed("flooded", 3, 2, "toll" to "tollgate", listOf(7)),
    directed("flooded", 3, 3, "luck" to "shrine", listOf(7)),
    directed("flooded", 3, 4, "luck" to "shrine", listOf(7)),
    directed("flooded", 3, 5, "luck" to "shrine", listOf(7)),
    directed("flooded", 3, 6, "late" to "camp", listOf(7)),
    directed("storm passed", null, 0, "toll" to "tollgate", listOf(1)),
    directed("storm passed", 2, 0, "toll" to "tollgate", listOf(4)),
    directed("storm passed", 2, 1, "luck" to "shrine", listOf(4)),
    directed("storm passed", 2, 2, "luck" to "shrine", listOf(4)),
    directed("storm passed", 2, 3, "luck" to "shrine", listOf(4)),
    directed("storm and toll passed", null, 0, null, emptyList()),
    directed("storm and toll passed", 2, 0, "luck" to "shrine", listOf(3)),
    directed("storm and toll passed", 2, 1, "luck" to "shrine", listOf(3)),
    directed("storm and toll passed", 2, 2, "luck" to "shrine", listOf(3)),
    directed("everything passed", 2, 0, null, emptyList()),
    directed("on the far bank", null, 0, "storm" to "squall", listOf(3)),
    directed("on the far bank", null, 1, "storm" to "squall", listOf(3)),
    directed("on the far bank", null, 2, "toll" to "tollgate", listOf(3)),
    directed("on the road", null, 0, null, emptyList()),
    directed("on the road", 2, 0, null, emptyList()),
    // </directed>
)

// Every expected value is what runDirector in engine/story/runtime.ts gives for the ford of Ford.kt.
class DirectorTest {
    // Of the beats that have not fired and whose condition holds, in the order written, the die picks one by
    // weight: it is rolled once, below the sum of their weights, and each beat takes as many of its answers as it
    // weighs. The beat is said to have fired and its scene is entered. Nowhere, in an ending, and where no beat is
    // left that can fire, nothing happens and the die is not rolled.
    @Test
    fun `the director cuts to one of the beats that can fire the heavier the likelier`() {
        // Given
        val ford = ford()
        val stories = fordStories()
        val expected = DIRECTED.associate { it.name to (it.came to it.asked) }

        // When
        val actual = DIRECTED.associate { row ->
            val dice = LoadedDice(row.die)
            val result = ford.run(StoryFrame.Director, stories.getValue(row.story), d6Rules(row.luck), dice)
            row.name to (came(result) to dice.asked)
        }

        // Then
        assertEquals(expected, actual)
    }

    // "lost" row: findScene throws `Unknown scene cave`.
    @Test
    fun `the director has no turn in a scene the adventure lacks`() {
        // Given
        val ford = ford()
        val lost = fordStories().getValue("lost")
        val expected = "Unknown scene cave"

        // When
        val actual = refusal { ford.run(StoryFrame.Director, lost, d6Rules(), LoadedDice(0)) }

        // Then
        assertEquals(expected, actual)
    }
}
