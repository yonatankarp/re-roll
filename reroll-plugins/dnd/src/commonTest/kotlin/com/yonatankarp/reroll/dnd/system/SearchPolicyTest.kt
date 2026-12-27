package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The rules' policy searches, for a monster or the party alike, when it has nothing to attack: after escaping a grapple
// and before a Dash with the action. On ground of 100 by 100, the foes beyond every attack's range, with dice that fail
// the test if the policy draws one.

private val PLAYER = ActorId.PLAYER
private val SEARCH = TurnChoice.Search.option.id
private val DASH = dashOption().id
private val MOVE = moveOption(0).id
private val WIDE = openGround(100, 100)
private val FAR = Square(90, 90)

private fun theRogue(hidden: Boolean) = thePlayer(SRD_ROGUE, effects = if (hidden) hiding(PLAYER, 19) else emptyList())

private fun aGoblinFacing(rogue: Actor, goblin: Actor = aGoblin()) =
    anArena(goblin to FAR, rogue to Square(5, 5), terrain = WIDE)

/** A companion with nothing to hand on 6,6 beside the fighter on 5,5, its turn, facing [foes]. */
private fun aBareHandedCompanionFacing(vararg foes: Pair<Actor, Square>, player: Actor = thePlayer(SRD_FIGHTER)) =
    anArena(anAlly() to Square(6, 6), player to Square(5, 5), *foes, terrain = WIDE)

private fun aHiddenGoblin(id: ActorId = GOBLIN) = aGoblin(id, effects = hiding(id))

class SearchPolicyTest {
    @Test
    fun `a goblin with no movement left searches for the rogue that hid`() {
        // Given
        val fight = aGoblinFacing(theRogue(hidden = true)).havingMoved(30)
        val expected = SEARCH

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no movement left dashes when the rogue is in sight`() {
        // Given
        val fight = aGoblinFacing(theRogue(hidden = false)).havingMoved(30)
        val expected = DASH

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that may hide with its bonus action hides before searching`() {
        // Given
        val blinded = thePlayer(SRD_ROGUE, effects = hiding(PLAYER, 19) + given(Condition.Blinded, by = GOBLIN))
        val fight = aGoblinFacing(blinded).havingMoved(30)
        val expected = BONUS_HIDE_OPTION.id

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with movement left walks toward the rogue that hid rather than search`() {
        // Given
        val fight = aGoblinFacing(theRogue(hidden = true))
        val expected = MOVE

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held by a dying companion escapes the grapple before searching`() {
        // Given
        val held = aGoblin(effects = listOf(grappledBy(ALLY)))
        val fight = anArena(
            held to FAR, aDyingCompanion(ALLY) to Square(90, 89), theRogue(hidden = true) to Square(5, 5), terrain = WIDE,
        ).havingMoved(30)
        val expected = escapeOption(ALLY, 13, source = "tactic:grapple").id

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with no movement left searches for the goblin that hid`() {
        // Given
        val fight = aBareHandedCompanionFacing(aHiddenGoblin() to FAR).havingMoved(30)
        val expected = SEARCH

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with no movement left dashes when the goblin is in sight`() {
        // Given
        val fight = aBareHandedCompanionFacing(aGoblin() to FAR).havingMoved(30)
        val expected = DASH

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with movement left walks toward the goblin that hid rather than search`() {
        // Given
        val fight = aBareHandedCompanionFacing(aHiddenGoblin() to FAR)
        val expected = MOVE

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion beside a goblin in sight strikes it rather than search for the one that hid`() {
        // Given
        val fight =
            aBareHandedCompanionFacing(aGoblin() to Square(6, 7), aHiddenGoblin(GOBLIN_2) to FAR).havingMoved(30)
        val expected = Option.Id("unarmed-strike|${GOBLIN.value}")

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion makes the dying player stable before searching`() {
        // Given
        val fight =
            aBareHandedCompanionFacing(aHiddenGoblin() to FAR, player = thePlayer(SRD_FIGHTER, hp = 0)).havingMoved(30)
        val expected = stabiliseOption(PLAYER).id

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
