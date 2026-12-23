package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What a hit with a mastered weapon adds: Sap gives a target still up Disadvantage on its next attack, until the
// attacker's next turn; Vex, on a hit that dealt damage, marks the target, giving the attacker Advantage on its next
// attack against it, until the end of its next turn; neither again while one from the same mastery (for Vex, the
// attacker's on that target) is still unused; Nick adds nothing. The fighter on
// 5,5, who masters its longsword (Sap), shortbow (Vex) and dagger (Nick), and a goblin warrior on 5,4.

private val PLAYER = ActorId.PLAYER
private val NOTHING = emptyList<Occurrence<DndEvent>>()

private fun DndState.mastering(action: KnownAction.Id, dealt: Int) =
    TACTIC_RULES.runFrame(DndFrame.MasteryHit(PLAYER, action, GOBLIN, dealt), this, noDice()).events

private fun theFighterAnd(goblin: Actor = aGoblin(), fighter: Actor = thePlayer(SRD_FIGHTER)) =
    anArena(fighter to Square(5, 5), goblin to Square(5, 4))

class MasteryHitTest {
    @Test
    fun `the longsword's sap gives the goblin disadvantage on its next attack`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, sappedBy(PLAYER))))

        // When
        val actual = theFighterAnd().mastering(LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sap needs no damage dealt`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, sappedBy(PLAYER))))

        // When
        val actual = theFighterAnd().mastering(LONGSWORD, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sap does nothing to a goblin dropped by the hit`() {
        // Given
        val expected = NOTHING

        // When
        val actual = theFighterAnd(aGoblin(hp = 0)).mastering(LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already sapped by anyone is not sapped again`() {
        // Given
        val expected = NOTHING

        // When
        val actual = theFighterAnd(aGoblin(effects = listOf(sappedBy(ALLY)))).mastering(LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin sapped among other effects is not sapped again`() {
        // Given
        val goblin = aGoblin(effects = listOf(aDeafness(), sappedBy(PLAYER), aDeafness(ActorId("another-deafener"))))
        val expected = NOTHING

        // When
        val actual = theFighterAnd(goblin).mastering(LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shortbow's vex marks the goblin for the fighter's next attack until the end of its next turn`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, vexing(PLAYER))))

        // When
        val actual = theFighterAnd().mastering(SHORTBOW, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `vex plays on a hit that dealt only 1 damage`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, vexing(PLAYER))))

        // When
        val actual = theFighterAnd().mastering(SHORTBOW, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `vex needs damage dealt`() {
        // Given
        val expected = NOTHING

        // When
        val actual = theFighterAnd().mastering(SHORTBOW, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `vex plays even on a hit that dropped the goblin`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, vexing(PLAYER))))

        // When
        val actual = theFighterAnd(aGoblin(hp = 0)).mastering(SHORTBOW, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter's vex is still unused on, after another effect, gains no second`() {
        // Given
        val goblin = aGoblin(effects = listOf(aDeafness(), vexing(PLAYER)))
        val expected = NOTHING

        // When
        val actual = theFighterAnd(goblin).mastering(SHORTBOW, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin vexed by another creature still takes the fighter's vex`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, vexing(PLAYER))))

        // When
        val actual = theFighterAnd(aGoblin(effects = listOf(vexing(ALLY)))).mastering(SHORTBOW, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dagger's nick adds nothing to a hit`() {
        // Given
        val fighter = thePlayer(SRD_FIGHTER).copy(inventory = Actor.Inventory(listOf(srdItem("dagger")), emptyList()))
        val expected = NOTHING

        // When
        val actual = theFighterAnd(fighter = fighter).mastering(DAGGER, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no mastery plays once the fight is over`() {
        // Given
        val over = DndState(listOf(thePlayer(SRD_FIGHTER), aGoblin()))
        val expected = NOTHING

        // When
        val actual = over.mastering(LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no mastery plays on a goblin gone from the run`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(GOBLIN_2) to Square(5, 4))
        val expected = NOTHING

        // When
        val actual = fight.mastering(LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }
}
