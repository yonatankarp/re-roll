package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.damage.DamageType.Acid
import com.yonatankarp.reroll.dnd.damage.DamageType.Cold
import com.yonatankarp.reroll.dnd.damage.DamageType.Fire
import com.yonatankarp.reroll.dnd.damage.DamageType.Lightning
import com.yonatankarp.reroll.dnd.damage.DamageType.Poison
import com.yonatankarp.reroll.dnd.damage.DamageType.Thunder
import kotlin.test.Test
import kotlin.test.assertEquals

// Of Chromatic Orb's six types, the one a creature takes the most from: vulnerable before undefended before resisted and
// vulnerable both before resisted before immune or absorbed, the first written of equals.

private val ORB = listOf(Acid, Cold, Fire, Lightning, Poison, Thunder)

class DamagePickedTest {
    @Test
    fun `each creature is dealt the type it takes the most from`() {
        // Given
        val rows = mapOf(
            "no defences: the first" to (DamageResponse.None to Acid),
            "immune to acid: cold" to (DamageResponse(emptyList(), emptySet(), emptySet(), setOf(Acid), emptySet()) to Cold),
            "absorbing acid: cold" to (DamageResponse(emptyList(), emptySet(), emptySet(), emptySet(), setOf(Acid)) to Cold),
            "resisting acid: cold" to (DamageResponse(emptyList(), setOf(Acid), emptySet(), emptySet(), emptySet()) to Cold),
            "vulnerable to fire: fire" to (DamageResponse(emptyList(), emptySet(), setOf(Fire), emptySet(), emptySet()) to Fire),
            "immune to acid and cold, resisting lightning: fire" to
                (DamageResponse(emptyList(), setOf(Lightning), emptySet(), setOf(Acid, Cold), emptySet()) to Fire),
            "immune to all six: the first" to (DamageResponse(emptyList(), emptySet(), emptySet(), ORB.toSet(), emptySet()) to Acid),
            "resisting and vulnerable to fire, below one undefended: acid" to
                (DamageResponse(emptyList(), setOf(Fire), setOf(Fire), emptySet(), emptySet()) to Acid),
            "resisting and vulnerable to acid, nothing against cold: cold" to
                (DamageResponse(emptyList(), setOf(Acid), setOf(Acid), emptySet(), emptySet()) to Cold),
            "resisting all six and vulnerable to fire, above the ones only resisted: fire" to
                (DamageResponse(emptyList(), ORB.toSet(), setOf(Fire), emptySet(), emptySet()) to Fire),
            "immune to acid, resisting cold and fire, vulnerable to fire: fire" to
                (DamageResponse(emptyList(), setOf(Cold, Fire), setOf(Fire), setOf(Acid, Lightning, Poison, Thunder), emptySet()) to Fire),
            "resisting five, vulnerable to thunder: thunder" to
                (DamageResponse(emptyList(), ORB.take(5).toSet(), setOf(Thunder), emptySet(), emptySet()) to Thunder),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) -> row.first.mostTakenOf(ORB) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no types to pick from picks none`() {
        // Given
        val expected: DamageType? = null

        // When
        val actual = DamageResponse.None.mostTakenOf(emptyList())

        // Then
        assertEquals(expected, actual)
    }
}
