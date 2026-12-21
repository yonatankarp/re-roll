package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.FIGHT
import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.ROAD
import com.yonatankarp.reroll.application.fixtures.SAFE_ROAD
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.said
import com.yonatankarp.reroll.application.fixtures.scene
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.port.input.save.SaveName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The goblin ambush from bot-4, shown through the chronicle's words for d6: checking the treeline starts the fight at
// the roadside, taking time asks the goblin's cost again, spending the luck there is fells the goblin and the chief
// and ends the fight before the story cuts to the arrows, and driving them off gains luck on the way to the safe road.
class SessionLinesTest {
    private val door = "The door is warm to the touch, and something knocks back."
    private val footsteps = "Slow footsteps cross the floor above, though the house has no upstairs."

    @Test
    fun `a run started tells of the scene it starts in`() {
        // Given
        val expected = listOf(scene(ROAD))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `checking the treeline tells of the fight beginning in the systems words`() {
        // Given
        val expected = listOf(said("The fight at roadside begins"))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking time over the cost tells nothing`() {
        // Given
        val expected = emptyList<Any>()

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending luck tells of it against the luck there was and of each foe falling before the scene it leads to`() {
        // Given
        val expected = listOf(
            said("Luck goes from 0 to -1"),
            said("d6-base:foe/goblin falls"),
            said("goblin-ambush:foe/chief falls"),
            said("The fight at roadside is over"),
            scene(FIGHT),
        )

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `driving the goblins off tells of the luck gained before the safe road`() {
        // Given
        val expected = listOf(said("Luck goes from -1 to 0"), scene(SAFE_ROAD))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck", "0").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the system says is not told among the scenes`() {
        // Given
        val expected = listOf(FIGHT)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck").told

        // Then
        assertEquals(expected, actual)
    }

    // The rising dread fires the footsteps' beat at the cellar door from bot-3, and a check of d6 is rolled on the way.
    @Test
    fun `trying the cellar door as the dread rises tells of the door and then of the footsteps`() {
        // Given
        val expected = listOf(scene(door), scene(footsteps))

        // When
        val actual = aRunOf(HAUNTED_HOUSE, "bot-3").answering("0").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run played again tells what its last answer told`() {
        // Given
        val played = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck")
        val expected = played.lines

        // When
        val actual = ReplayRunService(played).session.lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up again from its save has told nothing`() {
        // Given
        val keeping = Keeping()
        SaveRunService(keeping.chest)(keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck"), "kept")
        val expected = emptyList<Any>()

        // When
        val actual = LoadRunService(keeping.shelf, keeping.chest)(SaveName(GOBLIN_AMBUSH, "kept")).session.lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up again from its save is not the session that told its lines`() {
        // Given
        val keeping = Keeping()
        val expected = keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck")
        SaveRunService(keeping.chest)(expected, "kept")

        // When
        val actual = LoadRunService(keeping.shelf, keeping.chest)(SaveName(GOBLIN_AMBUSH, "kept")).session

        // Then
        assertNotEquals(expected, actual)
    }
}
