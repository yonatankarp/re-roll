package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.damage.DamageTaken.Healed
import com.yonatankarp.reroll.dnd.damage.DamageTaken.Hurt
import com.yonatankarp.reroll.dnd.damage.DamageType.Acid
import com.yonatankarp.reroll.dnd.damage.DamageType.Cold
import com.yonatankarp.reroll.dnd.damage.DamageType.Fire
import com.yonatankarp.reroll.dnd.damage.DamageType.Force
import com.yonatankarp.reroll.dnd.damage.DamageType.Thunder
import kotlin.test.Test
import kotlin.test.assertEquals

class DamageResponseTest {
    @Test
    fun `a creature meets each damage type with its own defence for that type`() {
        // Given
        val creature = damageResponse(
            resistances = setOf(Fire), vulnerabilities = setOf(Cold),
            immunities = setOf(Acid), absorbs = setOf(Thunder),
        )
        val table = listOf(Fire to Hurt(4), Cold to Hurt(18), Acid to Hurt(0), Thunder to Healed(9), Force to Hurt(9))
        val expected = table.map { (_, taken) -> taken }

        // When
        val actual = table.map { (type, _) -> creature.taken(9, type) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with every defence against cold takes fire damage as it was dealt`() {
        // Given
        val creature = damageResponse(
            resistances = setOf(Cold), vulnerabilities = setOf(Cold),
            immunities = setOf(Cold), absorbs = setOf(Cold),
        )
        val expected = Hurt(7)

        // When
        val actual = creature.taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adjustment added later to the list it was built from changes nothing`() {
        // Given
        val adjustments = mutableListOf<Int>()
        val creature = damageResponse(adjustments)
        val expected = Hurt(7)

        // When
        adjustments += -3
        val actual = creature.taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage types added later to the sets it was built from change nothing`() {
        // Given
        val resistances = mutableSetOf<DamageType>()
        val vulnerabilities = mutableSetOf<DamageType>()
        val immunities = mutableSetOf<DamageType>()
        val absorbs = mutableSetOf<DamageType>()
        val creature = DamageResponse(emptyList(), resistances, vulnerabilities, immunities, absorbs)
        val expected = Hurt(7)

        // When
        listOf(resistances, vulnerabilities, immunities, absorbs).forEach { it += Fire }
        val actual = creature.taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }
}
