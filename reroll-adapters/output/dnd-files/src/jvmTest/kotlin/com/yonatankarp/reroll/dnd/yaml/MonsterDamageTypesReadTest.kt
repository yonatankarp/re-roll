package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block attack's damage printed with `types`, of which its creature picks one on each use: read with the types
// as written, its `type` among them, and the stat block plays. A `types` empty, of an unknown type, written twice or
// leaving out the `type` beside it is refused.

/** Strikes at 5 feet, +5, for 2d6 damage written with [damage]'s type keys, and [more] beside it. */
private fun strikesWith(damage: String, more: String = "") =
    "actions: [{ name: Strikes, activation: { cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, " +
        "resolution: { kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [{ amount: { dice: 2d6 }, $damage }$more] } } }]"

private const val FIRE_OR_COLD = "type: fire, types: [fire, cold]"

/** Each part of the stat block's one attack: its type and the types its creature picks from. */
private fun partsOf(entry: MonsterEntry) = entry.monster.actions.single().attack.damage.map { it.type to it.types }

class MonsterDamageTypesReadTest {
    @Test
    fun `damage of types the creature picks is read with its types as written`() {
        // Given
        val expected = listOf(DamageType.Fire to listOf(DamageType.Fire, DamageType.Cold))

        // When
        val actual = partsOf(aMonsterWith(strikesWith(FIRE_OR_COLD)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block whose attack deals damage of picked types plays and tells nothing`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to 1

        // When
        val read = aMonsterWith(strikesWith(FIRE_OR_COLD))
        val actual = read.notPlayed to read.monster.actions.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part of a fixed type beside one of picked types is read with no types`() {
        // Given
        val expected = listOf(
            DamageType.Fire to listOf(DamageType.Fire, DamageType.Cold),
            DamageType.Poison to emptyList(),
        )

        // When
        val actual = partsOf(aMonsterWith(strikesWith(FIRE_OR_COLD, ", { amount: { dice: 1d4 }, type: poison }")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `empty types are refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.damage.0.types: must list at least 1 item")

        // When
        val actual = toldOfAMonsterWith(strikesWith("type: fire, types: []"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a type the rules do not know among the types is refused`() {
        // Given
        val expected = "0.actions.0.activation.resolution.damage.0.types.1: must be one of"

        // When
        val actual = toldOfAMonsterWith(strikesWith("type: fire, types: [fire, sparkle]")).single()

        // Then
        assertEquals(expected, actual.substringBefore(" \""))
    }

    @Test
    fun `a type written twice among the types is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.damage.0.types: not written in any way allowed here")

        // When
        val actual = toldOfAMonsterWith(strikesWith("type: fire, types: [fire, cold, fire]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fixed type the types leave out is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.damage.0.type: must be one of \"fire\", \"cold\"")

        // When
        val actual = toldOfAMonsterWith(strikesWith("type: acid, types: [fire, cold]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `types with no type beside them leave the damage told whole and the stat block with no attack told`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.damage.0", "damage"), NotPlayedYet("", "monster")) to 0

        // When
        val read = aMonsterWith(strikesWith("types: [fire, cold]"))
        val actual = read.notPlayed to read.monster.actions.count { it.attack.damage.isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more damage while not bloodied on a part of picked types is told and the attack plays as printed`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.altDamage.damage", "altDamage")) to
            (listOf(DamageType.Fire to listOf(DamageType.Fire, DamageType.Cold)) to null)

        // When
        val read = aMonsterWith(
            strikesWith(FIRE_OR_COLD).replace(
                "] } } }]",
                "], altDamage: { when: notBloodied, damage: [{ amount: { dice: 3d6 }, type: fire }] } } } }]",
            ),
        )
        val actual = read.notPlayed to (partsOf(read) to read.monster.actions.single().unbloodiedDamage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another damage key beside the types is still told and the attack left out`() {
        // Given
        val expected = NotPlayedYet("actions.0.activation.resolution.damage.0.hurtDie", "hurtDie")

        // When
        val actual = aMonsterWith(strikesWith("$FIRE_OR_COLD, hurtDie: 12")).notPlayed.first()

        // Then
        assertEquals(expected, actual)
    }
}
