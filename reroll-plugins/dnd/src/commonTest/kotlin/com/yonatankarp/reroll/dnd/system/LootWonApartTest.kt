package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.damaged
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import kotlin.test.Test
import kotlin.test.assertEquals

// The rearguard's loot, 30 gold pieces, a Potion of Healing, a Ring of Protection and scale mail, won in the rearguard's
// fight for those the story set apart. Won by the player's character apart, it is where the loot is, so it takes it at
// once; won by its ally apart, the loot lies where the ally won it until no living member is left apart.

private val PLAYER = ActorId.PLAYER

/** The fighter and its ally, a fighter too, with [apart] set apart. */
private fun theFighterAndItsAllyWith(apart: ActorId): DndState = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY)).withApart(apart)

/** A run as the rules leave it after a step, and the frames they run next. */
private class AfterApart(val run: DndState, val next: List<DndFrame>)

/** This run once those apart have beaten the rearguard's fight for them, the goblin and the chief each downed by a blow. */
private fun DndState.rearguardWonApart(): AfterApart {
    val fight = fighting(REARGUARD_APART, "start-0").afterAll(damaged(REARGUARD_GOBLIN, 100), damaged(REARGUARD_CHIEF, 100))
    val ended = THE_RULES.runFrame(DndFrame.CheckCombatEnd, fight, noDice())
    return AfterApart(fight.after(ended.events), ended.next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame })
}

/** This run once the story brings [who] back, and the frames the rules run next. */
private fun DndState.rejoining(who: ActorId): AfterApart {
    val rejoined = THE_RULES.applyEffect(DndEffect.Rejoin(who), this, noDice())
    return AfterApart(after(rejoined.events), rejoined.next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame })
}

/** What the player's character carries and the party's purse. */
private fun DndState.carriedAndPurse(): Pair<List<ContentId>, Coins> = Pair(actors.getValue(PLAYER).inventory.items, gold)

/** The gear steps among [frames], each as what it offers to put on: its gold and its items. */
private fun gearSteps(frames: List<DndFrame>) = frames.filterIsInstance<DndFrame.GearStep>().map { Pair(it.gold, it.items) }

private val THE_REARGUARD_HELD = DndState.Held(REARGUARD_LOOT.gold, REARGUARD_LOOT.items, listOf(srdItem("scale-mail")))

class LootWonApartTest {
    @Test
    fun `the loot the player's character wins alone apart is carried at once`() {
        // Given
        val apart = theFighterAndItsAllyWith(PLAYER)
        val (carried, purse) = apart.carriedAndPurse()
        val expected = Pair(carried + REARGUARD_LOOT.items, purse + REARGUARD_LOOT.gold)

        // When
        val actual = apart.rearguardWonApart().run.carriedAndPurse()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot the player's character wins alone apart starts its gear step at once`() {
        // Given
        val expected = listOf(Pair(REARGUARD_LOOT.gold, REARGUARD_LOOT.items))

        // When
        val actual = gearSteps(theFighterAndItsAllyWith(PLAYER).rearguardWonApart().next)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot the player's character wins alone apart is not held`() {
        // Given
        val expected = null

        // When
        val actual = theFighterAndItsAllyWith(PLAYER).rearguardWonApart().run.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot the ally wins alone apart is held whole, with no gear step`() {
        // Given
        val expected = Pair(THE_REARGUARD_HELD, emptyList<Pair<Coins, List<ContentId>>>())

        // When
        val won = theFighterAndItsAllyWith(ALLY).rearguardWonApart()
        val actual = Pair(won.run.held, gearSteps(won.next))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot the ally wins alone apart arrives as it rejoins, to choose what to put on of it`() {
        // Given
        val apart = theFighterAndItsAllyWith(ALLY)
        val (carried, purse) = apart.carriedAndPurse()
        val expected = Pair(Pair(carried + REARGUARD_LOOT.items, purse + REARGUARD_LOOT.gold), listOf(Pair(REARGUARD_LOOT.gold, REARGUARD_LOOT.items)))

        // When
        val back = apart.rearguardWonApart().run.rejoining(ALLY)
        val actual = Pair(back.run.carriedAndPurse(), gearSteps(back.next))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally dying apart after winning alone releases nothing`() {
        // Given
        val won = theFighterAndItsAllyWith(ALLY).rearguardWonApart().run
        val expected = Pair(won.held, won.carriedAndPurse())

        // When
        val dead = won.afterAll(DndEvent.ExhaustedToDeath(ALLY))
        val actual = Pair(dead.held, dead.carriedAndPurse())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot held before the player's character wins alone apart stays held`() {
        // Given
        val heldBefore = theFighterAndItsAllyWith(PLAYER).afterAll(
            DndEvent.TreasureFound(PLAYER, REARGUARD_LOOT.gold, REARGUARD_LOOT.items, listOf(srdItem("scale-mail")), held = true),
        )
        val expected = THE_REARGUARD_HELD

        // When
        val actual = heldBefore.rearguardWonApart().run.held

        // Then
        assertEquals(expected, actual)
    }
}
