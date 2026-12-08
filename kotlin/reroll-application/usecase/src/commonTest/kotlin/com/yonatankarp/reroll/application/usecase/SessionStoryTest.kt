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

// The goblin ambush from bot-4, shown through the chronicle's words for d6, and the haunted house from bot-3, where
// talking to the caretaker leads to the cellar door and forcing its lock seals the doors.
class SessionStoryTest {
    private val hallway = "The hallway smells of cold ash and old roses."
    private val door = "The door is warm to the touch, and something knocks back."
    private val sealed = "Every door in the house clicks shut at once."

    @Test
    fun `a run started has told the scene it starts in`() {
        // Given
        val expected = listOf(scene(ROAD))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").story

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the story keeps every line since the start the systems words among them`() {
        // Given
        val expected = listOf(
            scene(ROAD),
            said("The fight at roadside begins"),
            said("Luck goes from 0 to -1"),
            said("d6-base:foe/goblin falls"),
            said("goblin-ambush:foe/chief falls"),
            said("The fight at roadside is over"),
            scene(FIGHT),
            said("Luck goes from -1 to 0"),
            scene(SAFE_ROAD),
        )

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck", "0").story

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that tells nothing leaves the story as it was`() {
        // Given
        val expected = listOf(scene(ROAD), said("The fight at roadside begins"))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime").story

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up again from its save tells its whole story again`() {
        // Given
        val keeping = Keeping()
        SaveRunService(keeping.chest)(keeping.aRunOf(HAUNTED_HOUSE, "bot-3").answering("1"), "kept")
        val expected = listOf(scene(hallway), scene(door))

        // When
        val actual = LoadRunService(keeping.shelf, keeping.chest)(SaveName(HAUNTED_HOUSE, "kept")).session.story

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up again goes on with its story from where it was saved`() {
        // Given
        val keeping = Keeping()
        SaveRunService(keeping.chest)(keeping.aRunOf(HAUNTED_HOUSE, "bot-3").answering("1"), "kept")
        val loaded = LoadRunService(keeping.shelf, keeping.chest)(SaveName(HAUNTED_HOUSE, "kept")).session
        val expected = listOf(scene(hallway), scene(door), scene(sealed))

        // When
        val actual = loaded.answering("0").story

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run played again tells the story it told as it was played`() {
        // Given
        val played = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck")
        val expected = played.story

        // When
        val actual = ReplayRunService(played).session.story

        // Then
        assertEquals(expected, actual)
    }
}
