package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.theSkirmish
import kotlin.test.Test
import kotlin.test.assertEquals

// What the rule system draws above the choices in a skirmish: the treasure card, and the fight's turn order, each
// fighter by its name, side, turn and words, one dying told so apart from them, and the turn asked in the view's words.
class DrawnTest {
    private val Played.screen: Screen
        get() = when (this) {
            is Played.Shown -> screen
            is Played.Stopped -> error("Stopped: $said")
        }

    private fun playedInTheSkirmish(): Screen = aBlackBox(Opening(theSkirmish())).playedAfterAStart().last().screen

    @Test
    fun `a card above the choices is shown by its title lines and footer`() {
        // Given
        val expected = Screen.Card("Found", listOf("12 gp", "A rope"), "Purse: 12 gp")

        // When
        val actual = playedInTheSkirmish().card

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn is asked in the words the view draws it in not by the ids the rules ask it by`() {
        // Given
        val expected = "Round 2: Wren's turn (9 HP)."

        // When
        val actual = playedInTheSkirmish().prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight is shown in turn order with each fighters side turn and words`() {
        // Given
        val expected = Screen.Fight(
            "Initiative, round 2",
            listOf(
                Screen.Combatant("Wren", Combat.Side.Ally, active = true, listOf("HP 9 of 12"), status = null),
                Screen.Combatant("Goblin", Combat.Side.Enemy, active = false, listOf("Bloodied", "prone"), status = null),
                Screen.Combatant("Hollis", Combat.Side.Ally, active = false, listOf("HP 0 of 10", "dying"), Screen.Status.Dying),
            ),
        )

        // When
        val actual = playedInTheSkirmish().combat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the contract writes the card and the fight under shown after the choices that end early`() {
        // Given
        val expected = """"endsEarly":[],"card":{"title":"Found","lines":["12 gp","A rope"],"footer":"Purse: 12 gp"},""" +
            """"combat":{"title":"Initiative, round 2","combatants":[{"name":"Wren","side":"Ally","active":true,"details":["HP 9 of 12"],"status":null},""" +
            """{"name":"Goblin","side":"Enemy","active":false,"details":["Bloodied","prone"],"status":null},""" +
            """{"name":"Hollis","side":"Ally","active":false,"details":["HP 0 of 10","dying"],"status":"dying"}]},"party""""

        // When
        val written = playedInTheSkirmish().json().toString()
        val actual = written.substring(written.indexOf("\"endsEarly\""), written.indexOf("\"party\"") + "\"party\"".length)

        // Then
        assertEquals(expected, actual)
    }
}
