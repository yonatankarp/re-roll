package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard companion who touches its foes: with a goblin beside it, it casts Chill Touch, whose 1d10 beats Shocking
// Grasp's 1d8 and a shot at Disadvantage; with the goblin farther off it shoots, or with no bow walks up beside it.
// The touching wizard as the companion on 5,5, a goblin warrior, the player far off on 20,20.

/** The touching wizard as a companion, its spell slots spent unless [slotsLeft], carrying its bow unless [bowless]. */
private fun theTouchingWizard(slotsLeft: Boolean = false, bowless: Boolean = false) = aCompanion(
    pregen = SRD_WIZARD,
    build = A_TOUCHING_WIZARD_BUILD,
    spent = if (slotsLeft) Actor.Spent.Nothing else slotsSpent(1 to 2),
    carrying = if (bowless) items("dagger") else null,
)

private fun casting(key: String) = Option.Id("$key|goblin")

class MeleeSpellPolicyTest {
    @Test
    fun `with its slots spent and a goblin beside it the wizard casts chill touch`() {
        // Given
        val fight = theCompanionAmong(theTouchingWizard(), aGoblin() to Square(5, 4))
        val expected = casting(CAST_CHILL_TOUCH.key)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a slot left and a goblin beside it the wizard casts magic missile rather than chill touch`() {
        // Given
        val fight = theCompanionAmong(theTouchingWizard(slotsLeft = true), aGoblin() to Square(5, 4))
        val expected = casting("spell:srd52:spell/magic-missile")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a slot left and a goblin on 3 hit points beside it the wizard keeps the slot and casts chill touch`() {
        // Given
        val fight = theCompanionAmong(theTouchingWizard(slotsLeft = true), aGoblin(hp = 3) to Square(5, 4))
        val expected = casting(CAST_CHILL_TOUCH.key)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a goblin 10 feet off the wizard shoots it rather than walk up to touch it`() {
        // Given
        val fight = theCompanionAmong(theTouchingWizard(), aGoblin() to Square(5, 3))
        val expected = casting("weapon:srd52:item/shortbow")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no bow and a goblin 10 feet off the wizard moves first`() {
        // Given
        val fight = theCompanionAmong(theTouchingWizard(bowless = true), aGoblin() to Square(5, 3))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no bow and a goblin 10 feet off the wizard walks up beside it`() {
        // Given
        val fight = theCompanionAmong(theTouchingWizard(bowless = true), aGoblin() to Square(5, 3))
        val expected = squareAnswer(Square(4, 4))

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no bow and a goblin 20 feet off the wizard walks up beside it`() {
        // Given
        val fight = theCompanionAmong(theTouchingWizard(bowless = true), aGoblin() to Square(5, 1))
        val expected = squareAnswer(Square(4, 2))

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }
}
