package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.gold
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER

/** The treasure goblin-ambush's road gives a party that spots the ambush: 12 gold pieces and a scroll. */
private val THE_ROAD_TREASURE = DndEffect.Treasure(gold(12), listOf(SrdItems.scrollOfMagicMissile))

class TreasureTest {
    @Test
    fun `the road's treasure is found by the player with nothing put in the pack`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(
            Occurrence.Own(DndEvent.TreasureFound(PLAYER, gold(12), listOf(SrdItems.scrollOfMagicMissile), emptyList())),
        )

        // When
        val actual = run.applying(THE_ROAD_TREASURE).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a find is followed by the choice of what of it to put on`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(DndFrame.GearStep(0, gold(12), listOf(SrdItems.scrollOfMagicMissile)))

        // When
        val actual = run.applying(THE_ROAD_TREASURE).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `found weapons, armour and shields go in the pack and the rest is kept at hand`() {
        // Given
        val items = with(SrdItems) { listOf(scaleMail, potionOfHealing, longsword, shield, ringOfProtection) }
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(
            Occurrence.Own(
                DndEvent.TreasureFound(
                    PLAYER, Coins.None, items, with(SrdItems) { listOf(scaleMail, longsword, shield) },
                ),
            ),
        )

        // When
        val actual = run.applying(DndEffect.Treasure(Coins.None, items)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `items found twice are carried twice and both copies of gear go in the pack`() {
        // Given
        val items = with(SrdItems) { listOf(dagger, dagger, potionOfHealing, potionOfHealing) }
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(
            Occurrence.Own(DndEvent.TreasureFound(PLAYER, gold(1), items, listOf(SrdItems.dagger, SrdItems.dagger))),
        )

        // When
        val actual = run.applying(DndEffect.Treasure(gold(1), items)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold for each member of a party of one is paid once`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(Occurrence.Own(DndEvent.TreasureFound(PLAYER, gold(155), emptyList(), emptyList())))

        // When
        val actual = run.applying(DndEffect.Treasure(gold(5), emptyList(), goldEach = gold(150))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold for each member counts the living, the downed too, but not the dead nor a foe`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).joinedBy(
            fighter(ActorId("up"), hp = 7),
            fighter(ActorId("down"), hp = 0),
            fighter(ActorId("dead"), hp = 0, failures = 3),
            goblin(),
        )
        val expected = listOf(Occurrence.Own(DndEvent.TreasureFound(PLAYER, gold(35), emptyList(), emptyList())))

        // When
        val actual = run.applying(DndEffect.Treasure(gold(5), emptyList(), goldEach = gold(10))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the choice after a find tells the gold paid for each member too`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(DndFrame.GearStep(0, gold(155), emptyList()))

        // When
        val actual = run.applying(DndEffect.Treasure(gold(5), emptyList(), goldEach = gold(150))).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold for each member leaves out a character on the other side`() {
        // Given
        val bandit = Actor(
            ActorId("bandit"), Actor.Side.Enemy, 7, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            build = SRD_FIGHTER.build, heroicInspiration = false, monster = null,
        )
        val run = aRunAs(SRD_FIGHTER).joinedBy(bandit)
        val expected = listOf(Occurrence.Own(DndEvent.TreasureFound(PLAYER, gold(15), emptyList(), emptyList())))

        // When
        val actual = run.applying(DndEffect.Treasure(gold(5), emptyList(), goldEach = gold(10))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold for each member leaves out a party member that is a creature, not a character`() {
        // Given
        val summoned = Actor(
            ActorId("summoned"), Actor.Side.Party, 7, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            build = null, heroicInspiration = false, monster = Monster.Id(GOBLIN_WARRIOR),
        )
        val run = aRunAs(SRD_FIGHTER).joinedBy(summoned)
        val expected = listOf(Occurrence.Own(DndEvent.TreasureFound(PLAYER, gold(15), emptyList(), emptyList())))

        // When
        val actual = run.applying(DndEffect.Treasure(gold(5), emptyList(), goldEach = gold(10))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a treasure names its items as the content it needs`() {
        // Given
        val items = with(SrdItems) { listOf(dagger, ringOfProtection, dagger) }
        val expected = items

        // When
        val actual = DndEffect.Treasure(gold(1), items).references

        // Then
        assertEquals(expected, actual)
    }
}
