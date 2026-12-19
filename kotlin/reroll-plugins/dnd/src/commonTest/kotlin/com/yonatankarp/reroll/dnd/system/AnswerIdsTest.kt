package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The exact answers the rules make for the view, the sheet and the bot to send back. A save keeps the answers given and
// replays them, so each of these strings is pinned: changing one breaks every save that answered it.

private val RING = checkNotNull(ContentId.parse("srd:item/ring-of-protection"))
private val POTION = checkNotNull(ContentId.parse("srd:item/potion-of-healing"))
private val A_GOBLIN = ActorId("goblin-1")

class AnswerIdsTest {
    @Test
    fun `equipping an item answers equip and its content id`() {
        // Given
        val expected = Option.Id("equip:srd:item/ring-of-protection")

        // When
        val actual = GearChoice.equipping(RING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stowing an item answers stow and its content id`() {
        // Given
        val expected = Option.Id("stow:srd:item/ring-of-protection")

        // When
        val actual = GearChoice.stowing(RING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attuning to an item answers attune and its content id`() {
        // Given
        val expected = Option.Id("attune:srd:item/ring-of-protection")

        // When
        val actual = GearChoice.attuning(RING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending attunement to an item answers unattune and its content id`() {
        // Given
        val expected = Option.Id("unattune:srd:item/ring-of-protection")

        // When
        val actual = GearChoice.unattuning(RING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `drinking a potion between choices answers drink and its content id`() {
        // Given
        val expected = Option.Id("drink:srd:item/potion-of-healing")

        // When
        val actual = drinking(POTION)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking a target answers a plus and its actor id`() {
        // Given
        val expected = Option.Id("+goblin-1")

        // When
        val actual = PickTargets.adding(A_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking a target back answers a minus and its actor id`() {
        // Given
        val expected = Option.Id("-goblin-1")

        // When
        val actual = PickTargets.takingBack(A_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting at those picked answers cast`() {
        // Given
        val expected = Option.Id("cast")

        // When
        val actual = PickTargets.CAST

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning back from picking answers back`() {
        // Given
        val expected = Option.Id("back")

        // When
        val actual = PickTargets.BACK.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning back from aiming answers back`() {
        // Given
        val expected = Option.Id("back")

        // When
        val actual = AimArea.BACK.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aiming at a square answers its column and row`() {
        // Given
        val expected = Option.Id("5,4")

        // When
        val actual = Square(5, 4).option

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each change of gear is offered with the answer its factory makes`() {
        // Given
        val expected = listOf(
            "equip:srd:item/ring-of-protection",
            "stow:srd:item/ring-of-protection",
            "attune:srd:item/ring-of-protection",
            "unattune:srd:item/ring-of-protection",
        ).map(Option::Id)

        // When
        val actual = listOf(
            GearChoice.Change.Equip(RING, "Ring of Protection"),
            GearChoice.Change.Stow(RING, "Ring of Protection"),
            GearChoice.Change.Attune(RING, "Ring of Protection"),
            GearChoice.Change.Unattune(RING, "Ring of Protection"),
        ).map { it.option.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking darts offers adding, taking back and turning back with the answers their factories make`() {
        // Given
        val asked = PickTargets(
            ActorId.PLAYER, Picking.OfSpell(MAGIC_MISSILE_ID, null), listOf(PickTargets.Candidate(A_GOBLIN, 7)), 3, true,
            listOf(A_GOBLIN),
        )
        val expected = listOf("+goblin-1", "-goblin-1", "back").map(Option::Id)

        // When
        val actual = asked.options.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion to drink between choices is offered with the answer its factory makes`() {
        // Given
        val potion = SrdItems.potionOfHealing
        val run = aRunAs(SRD_WIZARD).withFound(listOf(potion)).withPlayerAt(hp = 3)
        val expected = listOf(Option.Id("drink:$potion"))

        // When
        val actual = sceneGearActions(run, SRD_RULEBOOK).map { it.option.id }.filter { it.value.endsWith("$potion") }

        // Then
        assertEquals(expected, actual)
    }
}
