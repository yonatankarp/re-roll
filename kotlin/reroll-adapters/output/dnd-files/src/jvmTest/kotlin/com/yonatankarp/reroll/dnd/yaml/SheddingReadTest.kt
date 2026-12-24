package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// The light an adventuring gear item sheds while it burns: bright light for so many feet and dim light for so many
// past that, and the fuel it burns, a flask of which lasts it its hours; a light that burns no fuel burns itself for its
// hours, and a light thrown in a cone is told and not lit at all. What lights a light, as a Tinderbox,
// says it kindles.
class SheddingReadTest {
    private val file = "equipment/e.yaml"

    /** The SRD's Oil, which a lamp or lantern burns. */
    private val oil = requireNotNull(ContentId.parse("srd52:item/oil"))

    /** The gear item x, written with [sheds]. */
    private fun aLight(sheds: String) = "{ id: 'a:item/x', name: X, type: gear, category: adventuring, costCp: 1, text: Burns., sheds: $sheds }"

    @Test
    fun `a torch and a candle shed their light and burn themselves for an hour, burning no fuel`() {
        // Given
        val expected = listOf(
            listOf(Glow.Shining(20, 20), null, 1, emptyList<NotPlayedYet>()),
            listOf(Glow.Shining(5, 5), null, 1, emptyList<NotPlayedYet>()),
        )

        // When
        val actual = listOf("srd52:item/torch", "srd52:item/candle")
            .map { shipped<EquipmentEntry>(it).let { entry -> listOf(entry.item.sheds, entry.item.fuel, entry.item.burnsFor, entry.notPlayed) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp sheds bright light 15 feet and dim light 30 feet past that, burning oil six hours to a flask`() {
        // Given
        val expected = listOf(Glow.Shining(15, 30), Item.Fuel(oil, 6), null, emptyList<NotPlayedYet>())

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/lamp").let { listOf(it.item.sheds, it.item.fuel, it.item.burnsFor, it.notPlayed) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light that sheds dim light alone is read`() {
        // Given
        val expected = Glow.Shining(0, 5)

        // When
        val actual = readOf<EquipmentEntry>(file, "a:item/x", aLight("{ bright: 0, dim: 5, hours: 1 }")).item.sheds

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bullseye lanterns cone is told and it sheds nothing`() {
        // Given
        val expected = null to listOf(NotPlayedYet("sheds.cone", "cone"))

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/lantern-bullseye").let { it.item.sheds to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light that sheds nothing at all is refused`() {
        // Given
        val expected = listOf("0.sheds.dim: must be at least 1")

        // When
        val actual = toldOf(file, aLight("{ bright: 0, dim: 0, hours: 1 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool may not write a light it sheds`() {
        // Given
        val expected = listOf("0: unknown key \"sheds\"")

        // When
        val actual = toldOf(file, "{ id: 'a:item/x', name: X, type: tool, ability: int, costCp: 1, text: Works., sheds: { bright: 5, dim: 5 } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hooded lantern burns oil, six hours to a flask`() {
        // Given
        val expected = Item.Fuel(oil, 6)

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/lantern-hooded").item.fuel

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light that burns a fuel must say how many hours a flask lasts it`() {
        // Given
        val expected = listOf("0.sheds.hours: missing, expected a number")

        // When
        val actual = toldOf(file, aLight("{ bright: 5, dim: 5, fuel: 'a:item/tallow' }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light that burns no fuel must say how many hours it burns itself for`() {
        // Given
        val expected = listOf("0.sheds.hours: missing, expected a number")

        // When
        val actual = toldOf(file, aLight("{ bright: 5, dim: 5 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tinderbox kindles a light, and rope does not`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf("srd52:item/tinderbox", "srd52:item/rope").map { shipped<EquipmentEntry>(it).item.kindles }

        // Then
        assertEquals(expected, actual)
    }
}
