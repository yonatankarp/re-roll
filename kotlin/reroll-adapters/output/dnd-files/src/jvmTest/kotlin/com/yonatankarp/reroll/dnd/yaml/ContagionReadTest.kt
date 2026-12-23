package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

private val GRIME_ROT = requireNotNull(ContentId.parse("a:disease/grime-rot"))

/** The adventure a, holding its own grime rot, whose choice has D&D do a contagion with [args] as written. */
private fun exposingTo(args: String) = aShelf(
    mapOf(
        "scenes.yaml" to "- id: start\n  text: S\n  choices:\n    - label: L\n      effects:\n" +
            "        - { kind: system, effect: \"dnd5.5e:contagion\", args: $args }\n        - { kind: goto, scene: end }\n" +
            "- id: end\n  text: E\n",
        "diseases/d.yaml" to "- { id: 'a:disease/grime-rot', name: Grime Rot, source: Test, text: T }\n",
    ),
)

// A story's contagion, as a story writes it: the disease, reaching the party unless written to reach the player alone.
// The disease named must be in the content.
class ContagionReadTest {
    @Test
    fun `a contagion written with its disease alone reaches the party, and one may reach the player alone`() {
        // Given
        val expected = listOf<List<DndEffect>>(
            listOf(DndEffect.Contagion(GRIME_ROT, DndEffect.Contagion.Who.Party)),
            listOf(DndEffect.Contagion(GRIME_ROT, DndEffect.Contagion.Who.Player)),
        )

        // When
        val actual = listOf(
            exposingTo("{ disease: 'a:disease/grime-rot' }").parts().effects,
            exposingTo("{ disease: 'a:disease/grime-rot', who: player }").parts().effects,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a contagion may give the save its source gives`() {
        // Given
        val expected = listOf<DndEffect>(
            DndEffect.Contagion(GRIME_ROT, DndEffect.Contagion.Who.Party, Disease.Save(Ability.Constitution, Dc.of(10))),
        )

        // When
        val actual = exposingTo("{ disease: 'a:disease/grime-rot', save: { ability: con, dc: 10 } }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a contagion's disease and whom it reaches written wrong are told at their places`() {
        // Given
        val expected = listOf(
            "dnd5.5e:contagion.disease: must look like plugin:kind/name",
            "dnd5.5e:contagion.who: must be one of \"party\", \"player\"",
        )

        // When
        val actual = exposingTo("{ disease: x, who: everyone }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a contagion naming a disease the content does not hold is refused`() {
        // Given
        val expected = listOf("unknown reference \"a:disease/fog-lung\"")

        // When
        val actual = exposingTo("{ disease: 'a:disease/fog-lung' }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a contagion's save written wrong is told at its place`() {
        // Given
        val expected = listOf("dnd5.5e:contagion.save.ability: must be one of \"str\", \"dex\", \"con\", \"int\", \"wis\", \"cha\"")

        // When
        val actual = exposingTo("{ disease: 'a:disease/grime-rot', save: { ability: luck, dc: 10 } }").told()

        // Then
        assertEquals(expected, actual)
    }
}
