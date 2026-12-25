package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand at Tam's stall, resting short when hurt, and missing with Heroic Inspiration to spend.

/**
 * Goblin-ambush's peddler at a stranger's price: three Potions of Healing, a dagger, a shortsword, a shortbow, leather
 * armour and a shield.
 */
private val TAMS_SHOP = Shop(
    Merchant.of("Tam the Peddler"),
    listOf(
        Shop.Stock(SrdItems.potionOfHealing, quantity = 3),
        Shop.Stock(SrdItems.dagger),
        Shop.Stock(SrdItems.shortsword),
        Shop.Stock(SrdItems.shortbow),
        Shop.Stock(SrdItems.leatherArmor),
        Shop.Stock(SrdItems.shield),
    ),
)

/** [this] run with the party holding [gold]. */
private fun DndState.withGold(gold: Coins) = DndState(actors.values.toList(), gold, difficulty, combat)

/** Hollis Brand at Tam's stall with 30 gp to spend. */
private fun atTamsStallWithCoin(): Playing =
    Playing(aRunAs(SRD_FIGHTER).withGold(Coins.of(3000))).apply(DndEffect.VisitShop(TAMS_SHOP))

/** [this] run at a shop, having sold each thing carried in turn: the shop once nothing is left to sell, and its words. */
private tailrec fun Playing.sellingEverything(): List<ChoiceGroup> {
    val asked = requireNotNull(next()) { "The shop was left" }
    val sale = asked.options.firstOrNull { it.id.value.startsWith("sell:") } ?: return shown(asked)
    return answer(asked, sale.id.value).sellingEverything()
}

class AskedBetweenFightsTest {
    @Test
    fun `with no coin to spend the shop offers each thing carried, then leaving`() {
        // Given
        val playing = Playing(aRunAs(SRD_FIGHTER)).apply(DndEffect.VisitShop(TAMS_SHOP))
        val expected = listOf(
            "sell:srd52:item/longsword" to "Sell Longsword",
            "sell:srd52:item/shortbow" to "Sell Shortbow",
            "sell:srd52:item/chain-mail" to "Sell Chain Mail",
            "sell:srd52:item/shield" to "Sell Shield",
            "leave" to "Leave",
        )

        // When
        val actual = playing.shown(requireNotNull(playing.next())).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with coin to spend the shop offers what the party can afford before what it can sell, and leaving last`() {
        // Given
        val playing = atTamsStallWithCoin()
        val expected = listOf(
            "buy:srd52:item/dagger" to "Buy Dagger",
            "buy:srd52:item/shortsword" to "Buy Shortsword",
            "buy:srd52:item/shortbow" to "Buy Shortbow",
            "buy:srd52:item/leather-armor" to "Buy Leather Armor",
            "buy:srd52:item/shield" to "Buy Shield",
            "sell:srd52:item/longsword" to "Sell Longsword",
            "sell:srd52:item/shortbow" to "Sell Shortbow",
            "sell:srd52:item/chain-mail" to "Sell Chain Mail",
            "sell:srd52:item/shield" to "Sell Shield",
            "leave" to "Leave",
        )

        // When
        val actual = playing.shown(requireNotNull(playing.next())).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ware at the shop shows its price in small print, and leaving shows none`() {
        // Given
        val playing = atTamsStallWithCoin()
        val expected = listOf(
            "buy:srd52:item/dagger" to "2 gp",
            "buy:srd52:item/shortsword" to "10 gp",
            "buy:srd52:item/shortbow" to "25 gp",
            "buy:srd52:item/leather-armor" to "10 gp",
            "buy:srd52:item/shield" to "10 gp",
            "sell:srd52:item/longsword" to "7 gp, 5 sp",
            "sell:srd52:item/shortbow" to "12 gp, 5 sp",
            "sell:srd52:item/chain-mail" to "37 gp, 5 sp",
            "sell:srd52:item/shield" to "5 gp",
            "leave" to null,
        )

        // When
        val actual = playing.shown(requireNotNull(playing.next())).details()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shop lays out what can be bought and what can be sold under their headings, and leaving under none`() {
        // Given
        val playing = atTamsStallWithCoin()
        val expected = listOf("Buy", "Sell", null)

        // When
        val actual = playing.shown(requireNotNull(playing.next())).map { it.title }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no coin to spend the shop has no heading for buying`() {
        // Given
        val playing = Playing(aRunAs(SRD_FIGHTER)).apply(DndEffect.VisitShop(TAMS_SHOP))
        val expected = listOf("Sell", null)

        // When
        val actual = playing.shown(requireNotNull(playing.next())).map { it.title }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once everything carried is sold the shop has no heading for selling`() {
        // Given
        val playing = atTamsStallWithCoin()
        val expected = listOf("Buy", null)

        // When
        val actual = playing.sellingEverything().map { it.title }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt hero resting short may spend the hit die of its class or finish`() {
        // Given
        val playing = Playing(aRunAs(SRD_FIGHTER).withHollis(hp = 3)).apply(DndEffect.ShortRest)
        val expected = listOf("spend" to "Spend a Hit Die (d10)", "finish" to "Finish resting")

        // When
        val actual = playing.shown(requireNotNull(playing.next())).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss with heroic inspiration to spend offers a reroll or keeping the miss`() {
        // Given
        val (playing, _) = atThePlayersFirstTurn(aRunAs(SRD_FIGHTER).withHollis(heroicInspiration = true), ROADSIDE_FIGHT, "replay-1")
        val missed = playing.until { it.id.startsWith("dnd5.5e:inspiration") }
        val expected = listOf("reroll" to "Reroll with Heroic Inspiration", "decline" to "Keep the miss")

        // When
        val actual = playing.shown(missed).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with no hit die left and gear to put on may finish or change gear`() {
        // Given
        val resting = ShortRestChoice(null, gear = true, RestStart(mapOf(ActorId.PLAYER to RestStart.Member(1, 0))))
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:shortRest:1", ActorId.PLAYER, "Rest", resting.options, resting)
        val expected = listOf("finish" to "Finish resting", "gear" to "Change gear")

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), HOLLIS_CHOSEN).labels()

        // Then
        assertEquals(expected, actual)
    }
}
