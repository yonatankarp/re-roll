package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// D&D saves naming an item the content does not hold, carried, found, left as a fight's loot, stocked, drunk, picked up
// or offered as a change of gear: the rules look up every item they name, so each is refused at that item, never read
// into a run that would look for it.

private const val THE_STATE = "save.log.0.events.0.state.system"

/** An item no content holds, as one a later version of the content dropped. */
private val AN_ITEM_NO_LONGER_THERE = srdItem("an-item-no-longer-there")

/** The wood elf thief, carrying only the item the content no longer holds. */
private val THE_THIEF_CARRYING_IT = Actor(
    THE_ROGUE, Actor.Side.Party, 21, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(listOf(AN_ITEM_NO_LONGER_THERE), emptyList()), A_WOOD_ELF_THIEF, false, null,
)

/** The rearguard fight with the item the content no longer holds as its loot. */
private fun aFightWithItAsLoot() = DndState(
    listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR),
    combat = Combat(
        THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN, THE_ROGUE), 1, 2, THE_PLACEMENT, THE_GROUND, SOMEWHERE_TO_FLEE,
        DndEncounter.Loot(Coins.of(0), listOf(AN_ITEM_NO_LONGER_THERE)), 1, emptyMap(), null, emptyList(),
    ),
)

class DamagedGearSaveTest {
    @Test
    fun `a creature carrying an item the content does not hold is malformed at that item`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.actors.0.inventory.items.0"))
        val saved = dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_THIEF_CARRYING_IT))))

        // When
        val actual = dndJsonSaves.read(saved)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `treasure found holding an item the content does not hold is malformed at that item`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.items.0"))
        val found = DndEvent.TreasureFound(ActorId.PLAYER, Coins.of(0), listOf(AN_ITEM_NO_LONGER_THERE), emptyList())
        val saved = dndJsonSaves.write(aSaveHolding(events = listOf(found)))

        // When
        val actual = dndJsonSaves.read(saved)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight whose loot holds an item the content does not hold is malformed at that item`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.combat.loot.items.0"))
        val saved = dndJsonSaves.write(aSaveHolding(state = aFightWithItAsLoot()))

        // When
        val actual = dndJsonSaves.read(saved)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story giving a potion to drink the content does not hold is malformed at that potion`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.effects.0.potion"))
        val saved = dndJsonSaves.write(aSaveHolding(effects = listOf(DndEffect.Drink(AN_ITEM_NO_LONGER_THERE))))

        // When
        val actual = dndJsonSaves.read(saved)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story opening a shop that stocks an item the content does not hold is malformed at that item`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.effects.0.shop.stock.0.item"))
        val stall = Shop(Merchant.of("Elmar Barthen"), listOf(Shop.Stock(AN_ITEM_NO_LONGER_THERE)))
        val saved = dndJsonSaves.write(aSaveHolding(effects = listOf(DndEffect.VisitShop(stall))))

        // When
        val actual = dndJsonSaves.read(saved)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step of finds holding an item the content does not hold is malformed at that item`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.step.items.0"))
        val finds = DndFrame.Equip(srdItem("shortbow"), DndFrame.GearStep(1, Coins.of(0), listOf(AN_ITEM_NO_LONGER_THERE)))
        val saved = dndJsonSaves.write(aSaveHolding(frames = listOf(finds)))

        // When
        val actual = dndJsonSaves.read(saved)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a question offering to put on an item the content does not hold is malformed at that item`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.decision.resume.changes.0.item"))
        val offered = GearChoice(DndFrame.GearAtRest(1), listOf(GearChoice.Change.Equip(AN_ITEM_NO_LONGER_THERE, "Lost")))
        val saved = dndJsonSaves.write(aSaveHolding(resumes = listOf(offered)))

        // When
        val actual = dndJsonSaves.read(saved)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn offering to pick up an item the content does not hold is malformed at that item`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.decision.resume.choices.0.item"))
        val turn = TurnOf(ActorId.PLAYER, listOf(TurnChoice.PickUp(0, AN_ITEM_NO_LONGER_THERE)))
        val saved = dndJsonSaves.write(aSaveHolding(resumes = listOf(turn)))

        // When
        val actual = dndJsonSaves.read(saved)

        // Then
        assertEquals(expected, actual)
    }
}
