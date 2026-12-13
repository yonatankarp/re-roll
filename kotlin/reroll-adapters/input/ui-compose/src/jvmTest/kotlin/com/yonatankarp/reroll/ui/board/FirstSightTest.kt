package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.CHIEF_TOKEN
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The plate of the foes the party first sees: their names in a sentence, read out as it shows, and put away by
// Continue or Esc.
@OptIn(ExperimentalTestApi::class)
class FirstSightTest {
    private val warrior = Combat.Fighter.Kind("Goblin Warrior", WARRIOR_TOKEN)
    private val chief = Combat.Fighter.Kind("Goblin Chief", CHIEF_TOKEN)
    private val wolf = Combat.Fighter.Kind("Wolf", WARRIOR_TOKEN)
    private val theGoblinsSeen = theOldRoadOn(Page.of(aWalkInTheFight())).copy(sighted = listOf(warrior, chief))

    @Test
    fun `one kind of foe is named alone`() {
        // Given
        val expected = "Goblin Chief"

        // When
        val actual = namesOf(listOf(chief))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two kinds of foe are named with and between them`() {
        // Given
        val expected = "Goblin Warrior and Goblin Chief"

        // When
        val actual = namesOf(listOf(warrior, chief))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three kinds of foe are named with commas and and before the last`() {
        // Given
        val expected = "Goblin Warrior, Goblin Chief and Wolf"

        // When
        val actual = namesOf(listOf(warrior, chief, wolf))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblins first seen are read out as the plate shows`() = inADesktopWindow {
        // Given
        setContent { aPlay(theGoblinsSeen) }
        val expected = "$FOES_APPEAR: Goblin Warrior and Goblin Chief"

        // When
        val actual = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(expected)))
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief alone first seen is read out as one foe`() = inADesktopWindow {
        // Given
        setContent { aPlay(theGoblinsSeen.copy(sighted = listOf(chief))) }
        val expected = "$A_FOE_APPEARS: Goblin Chief"

        // When
        val actual = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(expected)))
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `continue puts the plate away`() = inADesktopWindow {
        // Given
        var putAway = 0
        setContent { aPlay(theGoblinsSeen, onPutAwayTheSight = { putAway += 1 }) }
        // Pressed, it is also any press that puts the plate away; either way it goes.
        val expected = true

        // When
        onNodeWithText(CONTINUE).performClick()
        waitForIdle()
        val actual = putAway > 0

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc puts the plate away`() = inADesktopWindow {
        // Given
        var putAway = 0
        setContent { aPlay(theGoblinsSeen, onPutAwayTheSight = { putAway += 1 }) }
        val expected = 1

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        val actual = putAway

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a press on the plate puts it away and takes nothing under it`() = inADesktopWindow {
        // Given
        var taken = 0
        setContent {
            aPlay(theGoblinsSeen, onChoose = { taken += 1 }, onWalk = { taken += 1 }, onPickFighter = { taken += 1 })
        }
        val expected = 0

        // When
        // Pressed all over the plate but its Continue, over whatever squares and tokens lie under it.
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("$FOES_APPEAR: Goblin Warrior and Goblin Chief")))
            .performTouchInput { for (across in 1..9) for (down in 1..6) click(percentOffset(across / 10f, down / 10f)) }
        waitForIdle()
        val actual = taken

        // Then
        assertEquals(expected, actual)
    }
}
