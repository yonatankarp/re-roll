package com.yonatankarp.reroll.dnd.view.choice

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

class AskedBetweenFightsTest {
    @Test
    fun `with no coin to spend the shop offers leaving and each thing carried for what it fetches`() {
        // Given
        val playing = Playing(aRunAs(SRD_FIGHTER)).apply(DndEffect.VisitShop(TAMS_SHOP))
        val expected = listOf(
            "leave" to "Leave",
            "sell:srd52:item/longsword" to "Sell Longsword (7 gp, 5 sp)",
            "sell:srd52:item/shortbow" to "Sell Shortbow (12 gp, 5 sp)",
            "sell:srd52:item/chain-mail" to "Sell Chain Mail (37 gp, 5 sp)",
            "sell:srd52:item/shield" to "Sell Shield (5 gp)",
        )

        // When
        val actual = playing.shown(requireNotNull(playing.next())).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with coin to spend the shop offers what the party can afford before what it can sell`() {
        // Given
        val playing = Playing(aRunAs(SRD_FIGHTER).withGold(Coins.of(3000))).apply(DndEffect.VisitShop(TAMS_SHOP))
        val expected = listOf(
            "leave" to "Leave",
            "buy:srd52:item/dagger" to "Buy Dagger (2 gp)",
            "buy:srd52:item/shortsword" to "Buy Shortsword (10 gp)",
            "buy:srd52:item/shortbow" to "Buy Shortbow (25 gp)",
            "buy:srd52:item/leather-armor" to "Buy Leather Armor (10 gp)",
            "buy:srd52:item/shield" to "Buy Shield (10 gp)",
            "sell:srd52:item/longsword" to "Sell Longsword (7 gp, 5 sp)",
            "sell:srd52:item/shortbow" to "Sell Shortbow (12 gp, 5 sp)",
            "sell:srd52:item/chain-mail" to "Sell Chain Mail (37 gp, 5 sp)",
            "sell:srd52:item/shield" to "Sell Shield (5 gp)",
        )

        // When
        val actual = playing.shown(requireNotNull(playing.next())).labels()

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
        val (playing, _) = atThePlayersFirstTurn(aRunAs(SRD_FIGHTER).withHollis(heroicInspiration = true), ROADSIDE_FIGHT, "replay-2")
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
        val resting = ShortRestChoice(null, gear = true)
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:shortRest:1", ActorId.PLAYER, "Rest", resting.options, resting)
        val expected = listOf("finish" to "Finish resting", "gear" to "Change gear")

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), HOLLIS_CHOSEN).labels()

        // Then
        assertEquals(expected, actual)
    }
}
