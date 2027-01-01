package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.named
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.theWardedCamp
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// At the warded camp a sheet's row lets the companion cast a ward between the scene's choices: the rule system labels
// it by its ids, and the screen shows it, and takes it, in the words its view draws it in.
class SheetActionsTest {
    private val camp = theWardedCamp()

    private val Played.screen: Screen
        get() = when (this) {
            is Played.Shown -> screen
            is Played.Stopped -> error("Stopped: $said")
        }

    @Test
    fun `a sheet's action is shown after the choices in the words the view draws it in`() {
        // Given
        val expected = listOf(Option(Option.Id("sleep"), "Sleep"), Option(Option.Id("cast:wren:ward"), "Wren: cast Mage Armor"))

        // When
        val actual = aBlackBox(Opening(camp)).playedAfterAStart().last().screen.choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet's action is taken by the words the view draws it in`() {
        // Given
        val expected = Played.Shown(camp.screenAt("camp", listOf("The fire is low.")), null)

        // When
        val actual = aBlackBox(Opening(camp)).playedAfterAStart(named("Wren: cast Mage Armor")).last()

        // Then
        assertEquals(expected, actual)
    }
}
