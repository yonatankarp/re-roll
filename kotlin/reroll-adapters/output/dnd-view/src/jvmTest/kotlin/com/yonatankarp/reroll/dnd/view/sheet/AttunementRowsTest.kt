package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A magic item that needs attunement, on each sheet's Equipment: an Attunement row after Carrying counts the items
// attuned to of three, and the item's row says whether it is attuned, the hero's offering to attune or to end it where
// the party can rest, a companion's offering nothing.

private val RING = ContentId.parse("srd52:item/ring-of-protection")!!
private val OTHERS = listOf("srd52:item/potion-of-healing", "srd52:item/rope", "srd52:item/thieves-tools").map { ContentId.parse(it)!! }
private const val EQUIPMENT = "Equipment"
private const val ATTUNE_HINT = "Attune where the party can rest"

/** [this] run with the Ring of Protection found by [finder], at hand. */
private fun DndState.withTheRing(finder: ActorId = ActorId.PLAYER) =
    apply(DndEvent.TreasureFound(finder, Coins.None, listOf(RING), emptyList()))

/** [this] run with the player attuned to [items]. */
private fun DndState.attunedTo(items: List<ContentId>) = apply(DndEvent.GearChanged(ActorId.PLAYER, player.inventory.stowed, items))

/** The rows of [actor]'s sheet's Equipment in [state], by label: their value and answer. */
private fun equipmentOf(state: DndState, actor: ActorId = ActorId.PLAYER): List<Triple<String, String, Sheet.Answer?>> =
    THE_VIEW.party(state).first { it.actor == actor }.sections.first { it.title == EQUIPMENT }.rows.map { Triple(it.label, it.value, it.answer) }

class AttunementRowsTest {
    @Test
    fun `without a magic item that needs attunement there is no attunement row`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = equipmentOf(HOLLIS_CHOSEN).map { it.first }.filter { it == "Attunement" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero carrying the ring counts its attunements after carrying and is offered to attune to it`() {
        // Given
        val expected = listOf(
            Triple("Attunement", "0 of 3", null),
            Triple("Ring of Protection", "Not attuned", Sheet.Answer(Option.Id("attune:$RING"), "Attune", ATTUNE_HINT)),
        )

        // When
        val rows = equipmentOf(HOLLIS_CHOSEN.withTheRing())
        val actual = listOf(rows[rows.indexOfFirst { it.first == "Carrying" } + 1], rows.last())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once attuned the ring says so and offers to end the attunement`() {
        // Given
        val expected = listOf(
            Triple("Attunement", "1 of 3", null),
            Triple("Ring of Protection", "Attuned", Sheet.Answer(Option.Id("unattune:$RING"), "End attunement", ATTUNE_HINT)),
        )

        // When
        val actual = equipmentOf(HOLLIS_CHOSEN.withTheRing().attunedTo(listOf(RING))).filter { it.first == "Attunement" || it.first == "Ring of Protection" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attuned to three items the ring is still offered but told why it cannot be attuned to`() {
        // Given
        val expected = Sheet.Answer(Option.Id("attune:$RING"), "Attune", "Already attuned to 3 items")

        // When
        val actual = equipmentOf(HOLLIS_CHOSEN.withTheRing().attunedTo(OTHERS)).single { it.first == "Ring of Protection" }.third

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ring is pictured as other gear`() {
        // Given
        val expected = Icon.Gear

        // When
        val actual = THE_VIEW.party(HOLLIS_CHOSEN.withTheRing()).first().sections.first { it.title == EQUIPMENT }.rows
            .single { it.label == "Ring of Protection" }.icon

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's ring offers nothing on its sheet`() {
        // Given
        val state = DndState(listOf(HOLLIS_CHOSEN.player, fighter(ALLY))).withTheRing(ALLY)
        val expected = Triple("Ring of Protection", "Not attuned", null)

        // When
        val actual = equipmentOf(state, ALLY).single { it.first == "Ring of Protection" }

        // Then
        assertEquals(expected, actual)
    }
}
