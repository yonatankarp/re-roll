package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the off-hand attack offers: after an attack with a Light weapon, another Light weapon (or a second of the
// same at hand) may attack a foe in reach, swung or, a thrown weapon, thrown, for the Bonus Action, or free once a turn
// with a weapon whose Nick the character mastered. The rogue (or fighter) on 5,5, its action spent, and a goblin warrior beside it on 5,4.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val MOVE_30_FEET = moveOption(30)

/** The off-hand attack at the goblin with the srd52 [weapon], free with Nick when [nick]. */
private fun offHandOption(weapon: String, nick: Boolean = false) = Option(
    Option.Id("tactic:offhand|goblin|weapon:srd52:item/$weapon"),
    "Off-hand weapon:srd52:item/$weapon: goblin (unhurt)" + if (nick) ", with Nick" else "",
)

/** The off-hand throw of the srd52 [weapon] at the goblin, free with Nick when [nick]. */
private fun offHandThrow(weapon: String, nick: Boolean = false) = Option(
    Option.Id("tactic:offhand|goblin|throw:srd52:item/$weapon"),
    "Off-hand throw:srd52:item/$weapon: goblin (unhurt)" + if (nick) ", with Nick" else "",
)

class OffHandOfferTest {
    @Test
    fun `a rogue charmed by the goblin may not attack it off-hand`() {
        // Given
        val charmed = thePlayer(SRD_ROGUE, effects = listOf(given(Condition.Charmed, by = GOBLIN)))
        val expected = listOf(MOVE_30_FEET, PASS)

        // When
        val actual = aPlayerAfterItsAttack(charmed, listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with a second shortsword may attack with it off-hand`() {
        // Given
        val expected = listOf(MOVE_30_FEET, offHandOption("shortsword"), PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with one shortsword and no other light weapon has no off-hand attack`() {
        // Given
        val expected = listOf(MOVE_30_FEET, PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortbow"), SHORTSWORD_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a longsword, no light weapon, is no off-hand weapon`() {
        // Given
        val expected = listOf(MOVE_30_FEET, PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "longsword"), SHORTSWORD_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the shortsword the dagger may attack off-hand, swung or thrown`() {
        // Given
        val expected = listOf(MOVE_30_FEET, offHandOption("dagger"), offHandThrow("dagger"), PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "dagger"), SHORTSWORD_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the dagger the shortsword may attack off-hand`() {
        // Given
        val expected = listOf(MOVE_30_FEET, offHandOption("shortsword"), PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "dagger"), DAGGER_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a thrown dagger either light weapon may attack off-hand`() {
        // Given
        val thrown = Actor.TurnMark.LightAttack(KnownAction.Id.Thrown(srdItem("dagger")))
        val expected = listOf(MOVE_30_FEET, offHandOption("dagger"), offHandThrow("dagger"), offHandOption("shortsword"), PASS)

        // When
        val actual = theRogueAfter(listOf("dagger", "shortsword"), thrown).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no second off-hand attack in a turn`() {
        // Given
        val expected = listOf(MOVE_30_FEET, PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG, OFF_HAND_USED).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent the rogue has no off-hand attack`() {
        // Given
        val expected = listOf(MOVE_30_FEET, PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG, budget = ACTION_AND_BONUS_ACTION_SPENT)
            .offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin out of the shortsword's reach is no off-hand target`() {
        // Given
        val fight = aPlayerAfterItsAttack(
            thePlayer(SRD_ROGUE), listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG, goblinAt = Square(5, 3),
        )
        val expected = listOf(MOVE_30_FEET, PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's second dagger attacks off-hand with nick`() {
        // Given
        val expected = listOf(SECOND_WIND_OPTION, MOVE_30_FEET, offHandOption("dagger", nick = true), offHandThrow("dagger", nick = true), PASS)

        // When
        val actual = theFighterAfter(listOf("dagger", "dagger"), DAGGER_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nick lets the fighter attack off-hand with its bonus action spent`() {
        // Given
        val expected = listOf(MOVE_30_FEET, offHandOption("dagger", nick = true), offHandThrow("dagger", nick = true), PASS)

        // When
        val actual = theFighterAfter(listOf("dagger", "dagger"), DAGGER_SWUNG, budget = ACTION_AND_BONUS_ACTION_SPENT).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nick used and the bonus action spent leave no off-hand attack`() {
        // Given
        val expected = listOf(MOVE_30_FEET, PASS)

        // When
        val actual = theFighterAfter(
            listOf("dagger", "dagger"), DAGGER_SWUNG, NICK_USED, budget = ACTION_AND_BONUS_ACTION_SPENT,
        ).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
