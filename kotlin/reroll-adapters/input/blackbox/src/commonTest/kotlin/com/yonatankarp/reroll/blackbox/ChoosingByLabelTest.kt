package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.aPassLabelled
import com.yonatankarp.reroll.blackbox.fixtures.named
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import kotlin.test.Test
import kotlin.test.assertEquals

// A label is named with the spaces and line ends around the text dropped, and in any case, as a player types it.
class ChoosingByLabelTest {
    private val pass = aPassLabelled("Climb the pass")

    private fun climbed(label: String = "Climb the pass") = Played.Shown(aPassLabelled(label).screenAt("inn", listOf("The inn is warm.")), null)

    private fun stillAtThePass(label: String = "Climb the pass") =
        Played.Shown(aPassLabelled(label).screenAt("pass", emptyList()), Refusal.NotAChoice)

    @Test
    fun `spaces line ends and a byte order mark around the text are dropped`() {
        // Given
        val texts = listOf(
            "\u00A0Climb the pass\u00A0", "\uFEFFClimb the pass", "\u3000Climb the pass\u2028",
            "\t\n\u000B\u000C\r Climb the pass \u2029",
        )
        val expected = texts.map { climbed() }

        // When
        val actual = texts.map { aBlackBox(Opening(pass)).playedAfterAStart(named(it)).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `control characters and spaces of no width around the text are kept`() {
        // Given
        val texts = listOf("\u001CClimb the pass", "\u200BClimb the pass", "\u0085Climb the pass", "\u180EClimb the pass")
        val expected = texts.map { stillAtThePass() }

        // When
        val actual = texts.map { aBlackBox(Opening(pass)).playedAfterAStart(named(it)).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a label written with spaces around it keeps them so no text names it`() {
        // Given
        val label = " Climb the pass"
        val expected = listOf(stillAtThePass(label), stillAtThePass(label))

        // When
        val actual = listOf(" Climb the pass", "climb the pass").map {
            aBlackBox(Opening(aPassLabelled(label))).playedAfterAStart(named(it)).last()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a capital sigma at the end of a word is named in its final small form`() {
        // Given
        val label = "ΟΔΟΣ"
        val expected = listOf(climbed(label), stillAtThePass(label))

        // When
        val actual = listOf("οδος", "οδοσ").map { aBlackBox(Opening(aPassLabelled(label))).playedAfterAStart(named(it)).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a capital dotted i is named as a small i with its dot above`() {
        // Given
        val label = "İstanbul"
        val expected = listOf(climbed(label), stillAtThePass(label))

        // When
        val actual = listOf("i\u0307stanbul", "istanbul").map {
            aBlackBox(Opening(aPassLabelled(label))).playedAfterAStart(named(it)).last()
        }

        // Then
        assertEquals(expected, actual)
    }
}
