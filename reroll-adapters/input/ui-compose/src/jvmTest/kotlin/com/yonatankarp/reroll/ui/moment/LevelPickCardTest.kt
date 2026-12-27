package com.yonatankarp.reroll.ui.moment

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import com.yonatankarp.reroll.ui.audio.Sting
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_LEVELLED
import com.yonatankarp.reroll.ui.fixtures.THE_PLAYER_LEVELLED
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCamp
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevelPicked
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theLevelBeingPicked
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The "Level up!" card while the player picks their level's choices: the companions done, the player choosing, each
// read out by its word, and the level's sting heard once across the picks.
@OptIn(ExperimentalTestApi::class)
class LevelPickCardTest {
    @Test
    fun `each companion done is read out as done and the player as choosing`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(theLevelBeingPicked()) } }
        val expected = listOf(3, 1)

        // When
        val actual = listOf(", done", ", choosing").map { onAllNodesWithContentDescription(it, substring = true).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's row reads what they are choosing and then that they are`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(theLevelBeingPicked()) } }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription("Corin Vale reaches level 2, Wizard · choosing a skill, choosing").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's card with no pick under way reads no step`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(THE_PARTY_LEVELLED) } }
        val expected = listOf(0, 0)

        // When
        val actual = listOf(", done", ", choosing").map { onAllNodesWithContentDescription(it, substring = true).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the level's sting is heard once across its first pick, the next and the level taken`() {
        // Given
        val walks = listOf(
            aWalkAtTheCamp(),
            aWalkAtTheLevelPicked(theLevelBeingPicked()).copy(taken = 1),
            aWalkAtTheLevelPicked(theLevelBeingPicked("a spell", nth = 1), "level-up-spell").copy(taken = 2),
            aWalkAtTheCamp().copy(card = THE_PLAYER_LEVELLED, taken = 3),
        )
        val expected = listOf(Sting.LevelUp)

        // When
        val actual = walks.zipWithNext().flatMap { (before, after) -> Sting.between(before, after, begun = false) }.filter { it == Sting.LevelUp }

        // Then
        assertEquals(expected, actual)
    }
}
