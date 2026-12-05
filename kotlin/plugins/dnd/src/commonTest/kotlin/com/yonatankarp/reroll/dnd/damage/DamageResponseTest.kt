package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.damage.DamageTaken.Healed
import com.yonatankarp.reroll.dnd.damage.DamageTaken.Hurt
import com.yonatankarp.reroll.dnd.damage.DamageType.Acid
import com.yonatankarp.reroll.dnd.damage.DamageType.Bludgeoning
import com.yonatankarp.reroll.dnd.damage.DamageType.Cold
import com.yonatankarp.reroll.dnd.damage.DamageType.Fire
import com.yonatankarp.reroll.dnd.damage.DamageType.Force
import com.yonatankarp.reroll.dnd.damage.DamageType.Lightning
import com.yonatankarp.reroll.dnd.damage.DamageType.Necrotic
import com.yonatankarp.reroll.dnd.damage.DamageType.Piercing
import com.yonatankarp.reroll.dnd.damage.DamageType.Poison
import com.yonatankarp.reroll.dnd.damage.DamageType.Psychic
import com.yonatankarp.reroll.dnd.damage.DamageType.Radiant
import com.yonatankarp.reroll.dnd.damage.DamageType.Slashing
import com.yonatankarp.reroll.dnd.damage.DamageType.Thunder
import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d3.ts (finalDamage), which printed the table.
class DamageResponseTest {
    private class Row(val amount: Int, val type: DamageType, val response: DamageResponse, val expected: DamageTaken)

    @Test
    fun adjustmentsThenResistanceThenVulnerabilityAndImmunityOrAbsorbingInsteadOfThemAll() {
        // Given
        val table = listOf(
            Row(7, Fire, damageResponse(), Hurt(7)),
            Row(7, Fire, damageResponse(resistances = setOf(Fire)), Hurt(3)),
            Row(7, Fire, damageResponse(vulnerabilities = setOf(Fire)), Hurt(14)),
            Row(7, Fire, damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire)), Hurt(6)),
            Row(7, Fire, damageResponse(immunities = setOf(Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(resistances = setOf(Fire), immunities = setOf(Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(vulnerabilities = setOf(Fire), immunities = setOf(Fire)), Hurt(0)),
            Row(
                7, Fire,
                damageResponse(
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Fire),
                    immunities = setOf(Fire),
                ),
                Hurt(0),
            ),
            Row(7, Fire, damageResponse(absorbs = setOf(Fire)), Healed(7)),
            Row(7, Fire, damageResponse(resistances = setOf(Fire), absorbs = setOf(Fire)), Healed(7)),
            Row(7, Fire, damageResponse(vulnerabilities = setOf(Fire), absorbs = setOf(Fire)), Healed(7)),
            Row(
                7, Fire,
                damageResponse(
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Fire),
                    absorbs = setOf(Fire),
                ),
                Healed(7),
            ),
            Row(7, Fire, damageResponse(immunities = setOf(Fire), absorbs = setOf(Fire)), Healed(7)),
            Row(
                7, Fire,
                damageResponse(
                    resistances = setOf(Fire),
                    immunities = setOf(Fire),
                    absorbs = setOf(Fire),
                ),
                Healed(7),
            ),
            Row(
                7, Fire,
                damageResponse(
                    vulnerabilities = setOf(Fire),
                    immunities = setOf(Fire),
                    absorbs = setOf(Fire),
                ),
                Healed(7),
            ),
            Row(
                7, Fire,
                damageResponse(
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Fire),
                    immunities = setOf(Fire),
                    absorbs = setOf(Fire),
                ),
                Healed(7),
            ),
            Row(7, Fire, damageResponse(adjustments = listOf(-10)), Hurt(0)),
            Row(7, Fire, damageResponse(adjustments = listOf(-10), resistances = setOf(Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(adjustments = listOf(-10), vulnerabilities = setOf(Fire)), Hurt(0)),
            Row(
                7, Fire,
                damageResponse(
                    adjustments = listOf(-10),
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Fire),
                ),
                Hurt(0),
            ),
            Row(7, Fire, damageResponse(adjustments = listOf(-10), immunities = setOf(Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(adjustments = listOf(-10), absorbs = setOf(Fire)), Healed(7)),
            Row(7, Fire, damageResponse(adjustments = listOf(-3)), Hurt(4)),
            Row(7, Fire, damageResponse(adjustments = listOf(-3), resistances = setOf(Fire)), Hurt(2)),
            Row(7, Fire, damageResponse(adjustments = listOf(-3), vulnerabilities = setOf(Fire)), Hurt(8)),
            Row(
                7, Fire,
                damageResponse(
                    adjustments = listOf(-3),
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Fire),
                ),
                Hurt(4),
            ),
            Row(7, Fire, damageResponse(adjustments = listOf(-3), immunities = setOf(Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(adjustments = listOf(-3), absorbs = setOf(Fire)), Healed(7)),
            Row(7, Fire, damageResponse(adjustments = listOf(2)), Hurt(9)),
            Row(7, Fire, damageResponse(adjustments = listOf(2), resistances = setOf(Fire)), Hurt(4)),
            Row(7, Fire, damageResponse(adjustments = listOf(2), vulnerabilities = setOf(Fire)), Hurt(18)),
            Row(
                7, Fire,
                damageResponse(
                    adjustments = listOf(2),
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Fire),
                ),
                Hurt(8),
            ),
            Row(7, Fire, damageResponse(adjustments = listOf(2), immunities = setOf(Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(adjustments = listOf(2), absorbs = setOf(Fire)), Healed(7)),
            Row(7, Fire, damageResponse(adjustments = listOf(-10, 5)), Hurt(2)),
            Row(7, Fire, damageResponse(adjustments = listOf(-10, 5), resistances = setOf(Fire)), Hurt(1)),
            Row(7, Fire, damageResponse(adjustments = listOf(-10, 5), vulnerabilities = setOf(Fire)), Hurt(4)),
            Row(
                7, Fire,
                damageResponse(
                    adjustments = listOf(-10, 5),
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Fire),
                ),
                Hurt(2),
            ),
            Row(7, Fire, damageResponse(adjustments = listOf(-10, 5), immunities = setOf(Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(adjustments = listOf(-10, 5), absorbs = setOf(Fire)), Healed(7)),
            Row(7, Fire, damageResponse(adjustments = listOf(-3, 1, -1)), Hurt(4)),
            Row(7, Fire, damageResponse(adjustments = listOf(-3, 1, -1), resistances = setOf(Fire)), Hurt(2)),
            Row(7, Fire, damageResponse(adjustments = listOf(-3, 1, -1), vulnerabilities = setOf(Fire)), Hurt(8)),
            Row(
                7, Fire,
                damageResponse(
                    adjustments = listOf(-3, 1, -1),
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Fire),
                ),
                Hurt(4),
            ),
            Row(7, Fire, damageResponse(adjustments = listOf(-3, 1, -1), immunities = setOf(Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(adjustments = listOf(-3, 1, -1), absorbs = setOf(Fire)), Healed(7)),
            Row(7, Fire, damageResponse(adjustments = listOf(1, 1, 1)), Hurt(10)),
            Row(7, Fire, damageResponse(adjustments = listOf(1, 1, 1), resistances = setOf(Fire)), Hurt(5)),
            Row(7, Fire, damageResponse(adjustments = listOf(1, 1, 1), vulnerabilities = setOf(Fire)), Hurt(20)),
            Row(
                7, Fire,
                damageResponse(
                    adjustments = listOf(1, 1, 1),
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Fire),
                ),
                Hurt(10),
            ),
            Row(7, Fire, damageResponse(adjustments = listOf(1, 1, 1), immunities = setOf(Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(adjustments = listOf(1, 1, 1), absorbs = setOf(Fire)), Healed(7)),
            Row(0, Fire, damageResponse(), Hurt(0)),
            Row(0, Fire, damageResponse(resistances = setOf(Fire)), Hurt(0)),
            Row(0, Fire, damageResponse(vulnerabilities = setOf(Fire)), Hurt(0)),
            Row(0, Fire, damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire)), Hurt(0)),
            Row(0, Fire, damageResponse(immunities = setOf(Fire)), Hurt(0)),
            Row(0, Fire, damageResponse(absorbs = setOf(Fire)), Healed(0)),
            Row(1, Fire, damageResponse(), Hurt(1)),
            Row(1, Fire, damageResponse(resistances = setOf(Fire)), Hurt(0)),
            Row(1, Fire, damageResponse(vulnerabilities = setOf(Fire)), Hurt(2)),
            Row(1, Fire, damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire)), Hurt(0)),
            Row(1, Fire, damageResponse(immunities = setOf(Fire)), Hurt(0)),
            Row(1, Fire, damageResponse(absorbs = setOf(Fire)), Healed(1)),
            Row(2, Fire, damageResponse(), Hurt(2)),
            Row(2, Fire, damageResponse(resistances = setOf(Fire)), Hurt(1)),
            Row(2, Fire, damageResponse(vulnerabilities = setOf(Fire)), Hurt(4)),
            Row(2, Fire, damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire)), Hurt(2)),
            Row(2, Fire, damageResponse(immunities = setOf(Fire)), Hurt(0)),
            Row(2, Fire, damageResponse(absorbs = setOf(Fire)), Healed(2)),
            Row(3, Fire, damageResponse(), Hurt(3)),
            Row(3, Fire, damageResponse(resistances = setOf(Fire)), Hurt(1)),
            Row(3, Fire, damageResponse(vulnerabilities = setOf(Fire)), Hurt(6)),
            Row(3, Fire, damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire)), Hurt(2)),
            Row(3, Fire, damageResponse(immunities = setOf(Fire)), Hurt(0)),
            Row(3, Fire, damageResponse(absorbs = setOf(Fire)), Healed(3)),
            Row(8, Fire, damageResponse(), Hurt(8)),
            Row(8, Fire, damageResponse(resistances = setOf(Fire)), Hurt(4)),
            Row(8, Fire, damageResponse(vulnerabilities = setOf(Fire)), Hurt(16)),
            Row(8, Fire, damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire)), Hurt(8)),
            Row(8, Fire, damageResponse(immunities = setOf(Fire)), Hurt(0)),
            Row(8, Fire, damageResponse(absorbs = setOf(Fire)), Healed(8)),
            Row(-3, Fire, damageResponse(), Hurt(0)),
            Row(-3, Fire, damageResponse(resistances = setOf(Fire)), Hurt(0)),
            Row(-3, Fire, damageResponse(vulnerabilities = setOf(Fire)), Hurt(0)),
            Row(-3, Fire, damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire)), Hurt(0)),
            Row(-3, Fire, damageResponse(immunities = setOf(Fire)), Hurt(0)),
            Row(-3, Fire, damageResponse(absorbs = setOf(Fire)), Healed(0)),
            Row(-3, Fire, damageResponse(adjustments = listOf(5)), Hurt(2)),
            Row(-3, Fire, damageResponse(adjustments = listOf(5), resistances = setOf(Fire)), Hurt(1)),
            Row(7, Fire, damageResponse(resistances = setOf(Cold)), Hurt(7)),
            Row(7, Fire, damageResponse(adjustments = listOf(-2), resistances = setOf(Cold)), Hurt(5)),
            Row(7, Fire, damageResponse(vulnerabilities = setOf(Cold)), Hurt(7)),
            Row(7, Fire, damageResponse(adjustments = listOf(-2), vulnerabilities = setOf(Cold)), Hurt(5)),
            Row(7, Fire, damageResponse(immunities = setOf(Cold)), Hurt(7)),
            Row(7, Fire, damageResponse(adjustments = listOf(-2), immunities = setOf(Cold)), Hurt(5)),
            Row(7, Fire, damageResponse(absorbs = setOf(Cold)), Hurt(7)),
            Row(7, Fire, damageResponse(adjustments = listOf(-2), absorbs = setOf(Cold)), Hurt(5)),
            Row(
                7, Fire,
                damageResponse(
                    resistances = setOf(Cold),
                    vulnerabilities = setOf(Cold),
                    immunities = setOf(Cold),
                    absorbs = setOf(Cold),
                ),
                Hurt(7),
            ),
            Row(
                7, Fire,
                damageResponse(
                    adjustments = listOf(-2),
                    resistances = setOf(Cold),
                    vulnerabilities = setOf(Cold),
                    immunities = setOf(Cold),
                    absorbs = setOf(Cold),
                ),
                Hurt(5),
            ),
            Row(7, Fire, damageResponse(resistances = setOf(Fire, Cold, Acid)), Hurt(3)),
            Row(7, Fire, damageResponse(vulnerabilities = setOf(Fire, Cold, Acid)), Hurt(14)),
            Row(7, Fire, damageResponse(immunities = setOf(Fire, Cold, Acid)), Hurt(0)),
            Row(7, Fire, damageResponse(absorbs = setOf(Fire, Cold, Acid)), Healed(7)),
            Row(7, Fire, damageResponse(resistances = setOf(Cold, Fire, Acid)), Hurt(3)),
            Row(7, Fire, damageResponse(vulnerabilities = setOf(Cold, Fire, Acid)), Hurt(14)),
            Row(7, Fire, damageResponse(immunities = setOf(Cold, Fire, Acid)), Hurt(0)),
            Row(7, Fire, damageResponse(absorbs = setOf(Cold, Fire, Acid)), Healed(7)),
            Row(7, Fire, damageResponse(resistances = setOf(Cold, Acid, Fire)), Hurt(3)),
            Row(7, Fire, damageResponse(vulnerabilities = setOf(Cold, Acid, Fire)), Hurt(14)),
            Row(7, Fire, damageResponse(immunities = setOf(Cold, Acid, Fire)), Hurt(0)),
            Row(7, Fire, damageResponse(absorbs = setOf(Cold, Acid, Fire)), Healed(7)),
            Row(
                9, Fire,
                damageResponse(
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Cold),
                    immunities = setOf(Acid),
                    absorbs = setOf(Thunder),
                ),
                Hurt(4),
            ),
            Row(
                9, Cold,
                damageResponse(
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Cold),
                    immunities = setOf(Acid),
                    absorbs = setOf(Thunder),
                ),
                Hurt(18),
            ),
            Row(
                9, Acid,
                damageResponse(
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Cold),
                    immunities = setOf(Acid),
                    absorbs = setOf(Thunder),
                ),
                Hurt(0),
            ),
            Row(
                9, Thunder,
                damageResponse(
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Cold),
                    immunities = setOf(Acid),
                    absorbs = setOf(Thunder),
                ),
                Healed(9),
            ),
            Row(
                9, Force,
                damageResponse(
                    resistances = setOf(Fire),
                    vulnerabilities = setOf(Cold),
                    immunities = setOf(Acid),
                    absorbs = setOf(Thunder),
                ),
                Hurt(9),
            ),
            Row(9, Acid, damageResponse(resistances = setOf(Acid)), Hurt(4)),
            Row(9, Bludgeoning, damageResponse(resistances = setOf(Bludgeoning)), Hurt(4)),
            Row(9, Cold, damageResponse(resistances = setOf(Cold)), Hurt(4)),
            Row(9, Fire, damageResponse(resistances = setOf(Fire)), Hurt(4)),
            Row(9, Force, damageResponse(resistances = setOf(Force)), Hurt(4)),
            Row(9, Lightning, damageResponse(resistances = setOf(Lightning)), Hurt(4)),
            Row(9, Necrotic, damageResponse(resistances = setOf(Necrotic)), Hurt(4)),
            Row(9, Piercing, damageResponse(resistances = setOf(Piercing)), Hurt(4)),
            Row(9, Poison, damageResponse(resistances = setOf(Poison)), Hurt(4)),
            Row(9, Psychic, damageResponse(resistances = setOf(Psychic)), Hurt(4)),
            Row(9, Radiant, damageResponse(resistances = setOf(Radiant)), Hurt(4)),
            Row(9, Slashing, damageResponse(resistances = setOf(Slashing)), Hurt(4)),
            Row(9, Thunder, damageResponse(resistances = setOf(Thunder)), Hurt(4)),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { it.response.taken(it.amount, it.type) }

        // Then
        assertEquals(expected, actual)
    }

    // 7 fire damage against no defences is 7, the table's first row. Each defence added below would alone change that.
    @Test
    fun whatIsAddedToTheListsItWasBuiltFromLaterChangesNothing() {
        // Given
        val adjustments = mutableListOf<Int>()
        val resistances = mutableSetOf<DamageType>()
        val vulnerabilities = mutableSetOf<DamageType>()
        val immunities = mutableSetOf<DamageType>()
        val absorbs = mutableSetOf<DamageType>()
        val response = DamageResponse(adjustments, resistances, vulnerabilities, immunities, absorbs)
        val expected: DamageTaken = Hurt(7)

        // When
        adjustments += -3
        resistances += Fire
        vulnerabilities += Fire
        immunities += Fire
        absorbs += Fire
        val actual = response.taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }
}
