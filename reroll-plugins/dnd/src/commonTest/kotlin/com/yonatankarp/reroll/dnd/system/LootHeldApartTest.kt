package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.damaged
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The rearguard's loot, 30 gold pieces, a Potion of Healing, a Ring of Protection and scale mail, won by the fighter's
// ally while the fighter, hurt to 3 Hit Points, is set apart: it lies where the ally won it until the rejoin that leaves
// no living member apart, which brings it all at once, whoever is still standing.

private val PLAYER = ActorId.PLAYER

/** The hurt fighter set apart from its ally, a fighter too. */
private fun theFighterApart(): DndState = aRunAs(SRD_FIGHTER).withPlayerAt(3).joinedBy(aCompanion(ALLY)).withApart(PLAYER)

/** A run as the rules leave it after a step, and the frames they run next. */
private class Won(val run: DndState, val next: List<DndFrame>)

/** This run once its ally has beaten the rearguard, the goblin and the chief each downed by a blow. */
private fun DndState.rearguardWon(): Won {
    val fight = fighting(REARGUARD_FIGHT, "start-0").afterAll(damaged(REARGUARD_GOBLIN, 100), damaged(REARGUARD_CHIEF, 100))
    val ended = THE_RULES.runFrame(DndFrame.CheckCombatEnd, fight, noDice())
    return Won(fight.after(ended.events), ended.next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame })
}

/** This run once the story brings the player's character back, and the frames the rules run next. */
private fun DndState.playerRejoined(): Won {
    val rejoined = THE_RULES.applyEffect(DndEffect.Rejoin(PLAYER), this, noDice())
    return Won(after(rejoined.events), rejoined.next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame })
}

/** What the player's character carries and the party's purse. */
private fun DndState.carriedAndPurse(): Pair<List<ContentId>, Coins> = Pair(actors.getValue(PLAYER).inventory.items, gold)

/** The potions the rules offer the player's character to drink between choices. */
private fun DndState.drinksOffered(): List<DndEffect> = THE_RULES.sceneActions(this).map { it.effect }.filterIsInstance<DndEffect.Drink>()

/** The gear steps among [frames], each as what it offers to put on: its gold and its items. */
private fun gearSteps(frames: List<DndFrame>) = frames.filterIsInstance<DndFrame.GearStep>().map { Pair(it.gold, it.items) }

class LootHeldApartTest {
    @Test
    fun `a fight won while the player's character is apart starts no gear step`() {
        // Given
        val expected = emptyList<Pair<Coins, List<ContentId>>>()

        // When
        val actual = gearSteps(theFighterApart().rearguardWon().next)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot held is neither carried by the player's character nor in the party's purse`() {
        // Given
        val apart = theFighterApart()
        val expected = apart.carriedAndPurse()

        // When
        val actual = apart.rearguardWon().run.carriedAndPurse()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no potion of the loot held is offered to drink`() {
        // Given
        val expected = emptyList<DndEffect>()

        // When
        val actual = theFighterApart().rearguardWon().run.drinksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot is held whole for the player's character`() {
        // Given
        val expected = DndState.Held(REARGUARD_LOOT.gold, REARGUARD_LOOT.items, listOf(srdItem("scale-mail")))

        // When
        val actual = theFighterApart().rearguardWon().run.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rejoining brings all the gold and every item at once`() {
        // Given
        val apart = theFighterApart()
        val (carried, purse) = apart.carriedAndPurse()
        val expected = Pair(carried + REARGUARD_LOOT.items, purse + REARGUARD_LOOT.gold)

        // When
        val actual = apart.rearguardWon().run.playerRejoined().run.carriedAndPurse()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rejoining starts one gear step over the loot held`() {
        // Given
        val expected = listOf(Pair(REARGUARD_LOOT.gold, REARGUARD_LOOT.items))

        // When
        val actual = gearSteps(theFighterApart().rearguardWon().run.playerRejoined().next)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion of the loot is offered to drink once the player's character rejoins`() {
        // Given
        val expected = listOf<DndEffect>(DndEffect.Drink(SrdItems.potionOfHealing))

        // When
        val actual = theFighterApart().rearguardWon().run.playerRejoined().run.drinksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot of two fights won apart adds up and arrives together`() {
        // Given
        val apart = theFighterApart()
        val (carried, purse) = apart.carriedAndPurse()
        val twice = REARGUARD_LOOT.gold + REARGUARD_LOOT.gold
        val expected = Pair(Pair(carried + REARGUARD_LOOT.items + REARGUARD_LOOT.items, purse + twice), listOf(Pair(twice, REARGUARD_LOOT.items + REARGUARD_LOOT.items)))

        // When
        val rejoined = apart.rearguardWon().run.rearguardWon().run.playerRejoined()
        val actual = Pair(rejoined.run.carriedAndPurse(), gearSteps(rejoined.next))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot that arrives is held no longer`() {
        // Given
        val won = theFighterApart().rearguardWon().run
        val expected = null

        // When
        val actual = won.playerRejoined().run.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rejoining again brings the loot no second time`() {
        // Given
        val once = theFighterApart().rearguardWon().run.playerRejoined().run
        val expected = Pair(once.carriedAndPurse(), emptyList<Pair<Coins, List<ContentId>>>())

        // When
        val again = once.playerRejoined()
        val actual = Pair(again.run.carriedAndPurse(), gearSteps(again.next))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally rejoining brings nothing of the loot held for the player's character`() {
        // Given
        val won = theFighterApart().rearguardWon().run
        val expected = Pair(won.held, won.carriedAndPurse())

        // When
        val back = won.withApart(ALLY).apply(DndEvent.ApartChanged(ALLY, apart = false))
        val actual = Pair(back.held, back.carriedAndPurse())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character dying apart keeps the loot held and no companion takes it`() {
        // Given
        val won = theFighterApart().rearguardWon().run
        val expected = Pair(won.held, won.actors.getValue(ALLY).inventory)

        // When
        val dead = won.apply(DndEvent.ExhaustedToDeath(PLAYER))
        val actual = Pair(dead.held, dead.actors.getValue(ALLY).inventory)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every companion dead and no rejoin the loot stays held`() {
        // Given
        val won = theFighterApart().rearguardWon().run
        val expected = Pair(won.held, won.carriedAndPurse())

        // When
        val alone = won.apply(DndEvent.ExhaustedToDeath(ALLY))
        val actual = Pair(alone.held, alone.carriedAndPurse())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every companion dead the loot arrives when the story rejoins the player's character`() {
        // Given
        val apart = theFighterApart()
        val (carried, purse) = apart.carriedAndPurse()
        val expected = Pair(Pair(carried + REARGUARD_LOOT.items, purse + REARGUARD_LOOT.gold), listOf(Pair(REARGUARD_LOOT.gold, REARGUARD_LOOT.items)))

        // When
        val rejoined = apart.rearguardWon().run.apply(DndEvent.ExhaustedToDeath(ALLY)).playerRejoined()
        val actual = Pair(rejoined.run.carriedAndPurse(), gearSteps(rejoined.next))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally falling as the last foe does holds the loot for the player's character apart`() {
        // Given
        val fight = theFighterApart().fighting(REARGUARD_FIGHT, "start-0")
            .afterAll(damaged(REARGUARD_GOBLIN, 100), damaged(REARGUARD_CHIEF, 100), DndEvent.ExhaustedToDeath(ALLY))
        val expected = Pair(DndState.Held(REARGUARD_LOOT.gold, REARGUARD_LOOT.items, listOf(srdItem("scale-mail"))), emptyList<Pair<Coins, List<ContentId>>>())

        // When
        val ended = THE_RULES.runFrame(DndFrame.CheckCombatEnd, fight, noDice())
        val actual = Pair(fight.after(ended.events).held, gearSteps(ended.next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame }))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the armour won apart arrives stowed in the pack at the rejoin`() {
        // Given
        val apart = theFighterApart()
        val expected = apart.actors.getValue(PLAYER).inventory.stowed + srdItem("scale-mail")

        // When
        val actual = apart.rearguardWon().run.playerRejoined().run.actors.getValue(PLAYER).inventory.stowed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the story bringing the ally back starts no gear step and leaves the loot held`() {
        // Given
        val won = theFighterApart().rearguardWon().run.withApart(ALLY)
        val expected = Pair(won.held, emptyList<Pair<Coins, List<ContentId>>>())

        // When
        val back = THE_RULES.applyEffect(DndEffect.Rejoin(ALLY), won, noDice())
        val actual = Pair(won.after(back.events).held, gearSteps(back.next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame }))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight won with the player's character there holds nothing`() {
        // Given
        val expected = null

        // When
        val actual = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY)).rearguardWon().run.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight won with every living member apart holds nothing`() {
        // Given
        val expected = null

        // When
        val actual = theFighterApart().withApart(ALLY).rearguardWon().run.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's loot of nothing won apart holds nothing`() {
        // Given
        val expected = null

        // When
        val actual = theFighterApart().apply(DndEvent.TreasureFound(PLAYER, Coins.None, emptyList(), emptyList(), held = true)).held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log holding loot with no member of the party set apart is refused`() {
        // Given
        val held = DndEvent.TreasureFound(PLAYER, REARGUARD_LOOT.gold, REARGUARD_LOOT.items, emptyList(), held = true)
        val expected = "Loot is held only for the player's character while a member of the party is set apart"

        // When
        val actual = assertFailsWith<Refusal> { aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY)).apply(held) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log holding loot for a companion apart is refused`() {
        // Given
        val held = DndEvent.TreasureFound(ALLY, REARGUARD_LOOT.gold, REARGUARD_LOOT.items, emptyList(), held = true)
        val expected = "Loot is held only for the player's character while a member of the party is set apart"

        // When
        val actual = assertFailsWith<Refusal> { aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY)).withApart(ALLY).apply(held) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log holding loot for a companion apart beside the player's character is refused`() {
        // Given
        val held = DndEvent.TreasureFound(ALLY_2, REARGUARD_LOOT.gold, REARGUARD_LOOT.items, emptyList(), held = true)
        val expected = "Loot is held only for the player's character while a member of the party is set apart"

        // When
        val actual = assertFailsWith<Refusal> { aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY), aCompanion(ALLY_2)).withApart(PLAYER).withApart(ALLY_2).apply(held) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log holding loot for the player's character with only its ally apart is folded`() {
        // Given
        val held = DndEvent.TreasureFound(PLAYER, REARGUARD_LOOT.gold, REARGUARD_LOOT.items, emptyList(), held = true)
        val expected = DndState.Held(REARGUARD_LOOT.gold, REARGUARD_LOOT.items, emptyList())

        // When
        val actual = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY)).withApart(ALLY).apply(held).held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character rejoining while its ally is still apart leaves the loot held, with no gear step`() {
        // Given
        val won = theFighterApart().rearguardWon().run.withApart(ALLY)
        val expected = Pair(Pair(won.held, won.carriedAndPurse()), emptyList<Pair<Coins, List<ContentId>>>())

        // When
        val back = won.playerRejoined()
        val actual = Pair(Pair(back.run.held, back.run.carriedAndPurse()), gearSteps(back.next))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally rejoining last brings the loot, to choose what to put on of it`() {
        // Given
        val won = theFighterApart().rearguardWon().run.withApart(ALLY)
        val (carried, purse) = won.carriedAndPurse()
        val expected = Pair(Pair(carried + REARGUARD_LOOT.items, purse + REARGUARD_LOOT.gold), listOf(Pair(REARGUARD_LOOT.gold, REARGUARD_LOOT.items)))

        // When
        val waiting = won.playerRejoined().run
        val back = THE_RULES.applyEffect(DndEffect.Rejoin(ALLY), waiting, noDice())
        val actual = Pair(waiting.after(back.events).carriedAndPurse(), gearSteps(back.next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame }))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally dead apart keeps no one from the loot as the player's character rejoins`() {
        // Given
        val won = theFighterApart().rearguardWon().run.withApart(ALLY).apply(DndEvent.ExhaustedToDeath(ALLY))
        val (carried, purse) = won.carriedAndPurse()
        val expected = Pair(Pair(carried + REARGUARD_LOOT.items, purse + REARGUARD_LOOT.gold), listOf(Pair(REARGUARD_LOOT.gold, REARGUARD_LOOT.items)))

        // When
        val back = won.playerRejoined()
        val actual = Pair(back.run.carriedAndPurse(), gearSteps(back.next))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log holding more gold than can be counted is refused`() {
        // Given
        val held = DndEvent.TreasureFound(PLAYER, Coins.of(Int.MAX_VALUE), emptyList(), emptyList(), held = true)
        val expected = "The gold held can't go past ${Int.MAX_VALUE} copper"

        // When
        val actual = assertFailsWith<Refusal> { theFighterApart().apply(held).apply(held) }.message

        // Then
        assertEquals(expected, actual)
    }
}
