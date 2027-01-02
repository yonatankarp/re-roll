package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the party's tactics make of a stinging vial thrown by the fighter pregen (DC 11) at a goblin warrior of 20 Hit
// Points beside it, made up with a defence or a save.

private val PLAYER = ActorId.PLAYER

private val THE_THROW = TurnChoice.UseItem(PLAYER, A_STINGING_VIAL, "Stinging Vial", TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)))

private fun facing(goblin: ContentId): DndState = anArena(
    carrying(thePlayer(SRD_FIGHTER), A_STINGING_VIAL) to Square(5, 5), aGoblin(hp = 20, statBlock = goblin) to Square(5, 4),
)

private fun DndState.worthOfTheThrow(): Double? = Judge(this, actors.getValue(PLAYER), FLASK_RULEBOOK).worth(actors.getValue(PLAYER), THE_THROW)

class FlaskWorthTest {
    @Test
    fun `a vial thrown at a goblin it can hurt is worth something`() {
        // Given
        val fight = facing(GOBLIN_WARRIOR)
        val expected = true

        // When
        val actual = checkNotNull(fight.worthOfTheThrow()) > 0.0

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vial thrown at a goblin immune to acid is worth nothing`() {
        // Given
        val fight = facing(testMonster("acid-immune"))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheThrow()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vial's worth is the goblin's share of the seven it fails to save against two times in five, less the vial`() {
        // Given: the goblin's +2 fails DC 11 on a d20 of 1 to 8, and 2d6 deals 7 on average, so 2.8 of its 20 Hit
        // Points. The goblin, the only foe, deals 4.0425 a round as the tactics reckon it, so a point of its Hit Points
        // is worth 4.0425 / 20; the fighter's own round, with only its Unarmed Strike, is worth 2.31 of them.
        val fight = facing(GOBLIN_WARRIOR)
        val goblinsRound = 4.0425
        val fightersRound = 2.31
        val hurt = 2.8 / 20 * goblinsRound
        val theVial = Judge.AN_ITEM * goblinsRound / 20 * fightersRound
        val expected = hurt - theVial

        // When
        val actual = checkNotNull(fight.worthOfTheThrow())

        // Then
        assertEquals(expected, actual, absoluteTolerance = 1e-9)
    }

    @Test
    fun `a vial thrown at a goblin proficient in dexterity saves is a long shot`() {
        // Given
        val fight = facing(testMonster("dexterity-saving"))
        val expected = Odds.LongShot

        // When
        val actual = fight.oddsOf(fight.actors.getValue(PLAYER), THE_THROW, FLASK_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
