package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.gold
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val PLAYER = ActorId.PLAYER

private fun traded(item: ContentId, price: Int, bought: Boolean, stowed: Boolean = false) =
    Occurrence.Own(DndEvent.Traded(PLAYER, TAM, item, Coins.of(price), bought, stowed))

/** The run after answering the wares of [shop] with [answers] in turn, as the engine plays them. */
private fun DndState.trading(shop: Shop, answers: List<Option.Id>): DndState =
    answers.foldIndexed(this) { step, run, answer ->
        run.after(run.running(run.shownWares(shop, step).answered(answer)).events)
    }

private fun buying(item: ContentId) = Option.Id("buy:$item")

private fun selling(item: ContentId) = Option.Id("sell:$item")

private val A_POTION = buying(SrdItems.potionOfHealing)

/** The rogue, 120 gold pieces to spend, at Tam's friendly shop. */
private fun aRogueAtTams(): DndState = aRunAs(SRD_ROGUE).withGold(gold(120))

class TradingTest {
    @Test
    fun `buying a potion pays the price asked, and it is carried at hand`() {
        // Given
        val run = aRogueAtTams()
        val frame = run.shownWares(TAMS_FRIENDLY_SHOP).answered(Option.Id("buy:${SrdItems.potionOfHealing}"))
        val expected = listOf(traded(SrdItems.potionOfHealing, 4000, bought = true))

        // When
        val actual = run.running(frame).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bought gear goes in the pack`() {
        // Given
        val run = aRogueAtTams()
        val frame = run.shownWares(TAMS_FRIENDLY_SHOP).answered(Option.Id("buy:${SrdItems.shield}"))
        val expected = listOf(traded(SrdItems.shield, 800, bought = true, stowed = true))

        // When
        val actual = run.running(frame).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `selling pays half the item's cost`() {
        // Given
        val run = aRogueAtTams()
        val frame = run.shownWares(TAMS_FRIENDLY_SHOP).answered(Option.Id("sell:${SrdItems.thievesTools}"))
        val expected = listOf(traded(SrdItems.thievesTools, 1250, bought = false))

        // When
        val actual = run.running(frame).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a trade the wares are shown again`() {
        // Given
        val run = aRogueAtTams()
        val frame = run.shownWares(TAMS_FRIENDLY_SHOP, step = 4).answered(Option.Id("sell:${SrdItems.thievesTools}"))
        val expected = listOf(DndFrame.ShopStep(5, TAMS_FRIENDLY_SHOP))

        // When
        val actual = run.running(frame).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leaving trades nothing and shows nothing more`() {
        // Given
        val run = aRogueAtTams()
        val frame = run.shownWares(TAMS_FRIENDLY_SHOP).answered(LEAVE.id)
        val expected = Pair(emptyList<Occurrence<DndEvent>>(), emptyList<DndFrame>())

        // When
        val result = run.running(frame)
        val actual = Pair(result.events, result.framesRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a visit of buying and selling leaves the purse to the copper and the pack as the trades left it`() {
        // Given
        val run = aRogueAtTams()
        val expected = DndState(
            listOf(
                run.player.copy(
                    inventory = Actor.Inventory(
                        with(SrdItems) { listOf(shortsword, shortbow, potionOfHealing, potionOfHealing, potionOfHealing) },
                        emptyList(),
                    ),
                ),
            ),
            Coins.of(1150),
            shopBought = mapOf(
                TAM to with(SrdItems) { listOf(potionOfHealing, potionOfHealing, shield, potionOfHealing, leatherArmor) },
            ),
        )

        // When
        val actual = run.trading(
            TAMS_FRIENDLY_SHOP,
            listOf(
                A_POTION, A_POTION, buying(SrdItems.shield), selling(SrdItems.thievesTools), selling(SrdItems.shield),
                A_POTION, buying(SrdItems.leatherArmor), selling(SrdItems.leatherArmor), selling(SrdItems.leatherArmor),
            ),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the three potions sold out stay sold out at a stranger's price`() {
        // Given
        val run = aRogueAtTams().withGold(gold(200))
            .trading(TAMS_FRIENDLY_SHOP, listOf(A_POTION, A_POTION, A_POTION))
        val expected = listOf(
            LEAVE,
            buy(SrdItems.dagger, "Dagger", "2 gp"),
            buy(SrdItems.shortsword, "Shortsword", "10 gp"),
            buy(SrdItems.shortbow, "Shortbow", "25 gp"),
            buy(SrdItems.leatherArmor, "Leather Armor", "10 gp"),
            buy(SrdItems.shield, "Shield", "10 gp"),
        ).map { it.id }

        // When
        val actual = run.shownWares(TAMS_SHOP).options.map { it.id }.filter { it.value.startsWith("buy:") || it == LEAVE.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another merchant's stock is not sold out by Tam's sales`() {
        // Given
        val run = aRogueAtTams().withGold(gold(200))
            .trading(TAMS_FRIENDLY_SHOP, listOf(A_POTION, A_POTION, A_POTION))
        val bo = Shop(Merchant.of("Bo"), listOf(Shop.Stock(SrdItems.potionOfHealing, quantity = 3)))
        val expected = listOf(LEAVE, buy(SrdItems.potionOfHealing, "Potion of Healing", "50 gp"))

        // When
        val actual = run.shownWares(bo).options.filterNot { it.id.value.startsWith("sell:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a purchase no longer on offer is refused`() {
        // Given
        val run = aRogueAtTams()
        val frame = run.shownWares(TAMS_FRIENDLY_SHOP).answered(Option.Id("buy:${SrdItems.shield}"))
        val broke = run.withGold(Coins.None)
        val expected = "srd52:item/shield isn't on offer"

        // When
        val actual = assertFailsWith<IllegalStateException> { broke.running(frame) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sale of what is no longer carried is refused`() {
        // Given
        val run = aRogueAtTams()
        val frame = run.shownWares(TAMS_FRIENDLY_SHOP).answered(Option.Id("sell:${SrdItems.thievesTools}"))
        val sold = run.after(run.running(frame).events)
        val expected = "srd52:item/thieves-tools isn't on offer"

        // When
        val actual = assertFailsWith<IllegalStateException> { sold.running(frame) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that names nothing on offer is refused`() {
        // Given
        val choice = aRogueAtTams().shownWares(TAMS_FRIENDLY_SHOP).resume
        val expected = "Not on offer: buy:${SrdItems.scrollOfMagicMissile}"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            choice.answered(Option.Id("buy:${SrdItems.scrollOfMagicMissile}"))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
