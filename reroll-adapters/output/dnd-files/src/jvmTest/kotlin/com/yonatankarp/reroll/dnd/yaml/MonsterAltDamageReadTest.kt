package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An attack's damage on an occasion its stat block prints (`altDamage`): while its monster is not Bloodied, against a
// Bloodied target or with Advantage, it takes the place of the printed part of its type; after a charge it is told and
// left off, and the attack plays as printed. A charge prints the feet moved first, a whole number of at least 1, which
// no other occasion may print.

/** Bites at 5 feet, +2, for 1d4 Piercing and [more] beside it, with `altDamage` written as [alt]. */
private fun bitesWith(alt: String, more: String = "") =
    "{ name: Bites, activation: { cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, resolution: " +
        "{ kind: attack, attack: { type: weapon, flatBonus: 2 }, damage: [{ amount: { dice: 1d4 }, type: piercing }$more], " +
        "altDamage: $alt } } }"

private const val TWO_D4 = "[{ amount: { dice: 2d4 }, type: piercing }]"

private val ONE_D4_PIERCING = DamageSeen(DamageType.Piercing, listOf(4), 1)
private val TWO_D4_PIERCING = DamageSeen(DamageType.Piercing, listOf(4, 4), 2)

/** Each part of [damage] as it is rolled by [entry]'s stat block. */
private fun seenOn(entry: MonsterEntry, damage: (Monster.Action) -> List<Damage>?) =
    entry.monster.let { monster -> damage(monster.actions.single())?.map { it.seen(monster.stats()) } }

class MonsterAltDamageReadTest {
    @Test
    fun `more damage while not bloodied is read in place of the printed part of its type and tells nothing`() {
        // Given
        val expected = listOf(TWO_D4_PIERCING) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${bitesWith("{ when: notBloodied, damage: $TWO_D4 }")}]")
        val actual = seenOn(read) { it.unbloodiedDamage } to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part of another type is kept as printed beside it`() {
        // Given
        val poison = ", { amount: { dice: 1d6 }, type: poison }"
        val expected = listOf(TWO_D4_PIERCING, DamageSeen(DamageType.Poison, listOf(6), 1))

        // When
        val read = aMonsterWith("actions: [${bitesWith("{ when: notBloodied, damage: $TWO_D4 }", poison)}]")
        val actual = seenOn(read) { it.unbloodiedDamage }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more damage on a bloodied target is read for that moment in place of the printed part and tells nothing`() {
        // Given
        val expected = Monster.Action.Occasional.On.BloodiedTarget to listOf(TWO_D4_PIERCING) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${bitesWith("{ when: targetBloodied, damage: $TWO_D4 }")}]")
        val occasional = read.monster.actions.single().occasional
        val actual = occasional?.on to seenOn(read) { it.occasional?.damage } to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more damage with advantage is read for that moment and the attack keeps its printed damage otherwise`() {
        // Given
        val expected = Monster.Action.Occasional.On.Advantage to listOf(TWO_D4_PIERCING) to (listOf(ONE_D4_PIERCING) to null)

        // When
        val read = aMonsterWith("actions: [${bitesWith("{ when: advantage, damage: $TWO_D4 }")}]")
        val occasional = read.monster.actions.single().occasional
        val actual = occasional?.on to seenOn(read) { it.occasional?.damage } to
            (seenOn(read) { it.attack.damage } to seenOn(read) { it.unbloodiedDamage })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more damage while not bloodied is no moment of the hit`() {
        // Given
        val expected: Monster.Action.Occasional? = null

        // When
        val actual = aMonsterWith("actions: [${bitesWith("{ when: notBloodied, damage: $TWO_D4 }")}]").monster.actions.single().occasional

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more damage on a bloodied target of a type the attack does not print is told and plays as printed`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.altDamage.damage", "altDamage")) to
            (listOf(ONE_D4_PIERCING) to null)

        // When
        val read = aMonsterWith(
            "actions: [${bitesWith("{ when: targetBloodied, damage: [{ amount: { dice: 2d4 }, type: acid }] }")}]",
        )
        val actual = read.notPlayed to (seenOn(read) { it.attack.damage } to seenOn(read) { it.occasional?.damage })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more damage of a type the attack does not print is told and the attack plays as printed`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.altDamage.damage", "altDamage")) to
            (listOf(ONE_D4_PIERCING) to null)

        // When
        val read = aMonsterWith(
            "actions: [${bitesWith("{ when: notBloodied, damage: [{ amount: { dice: 2d4 }, type: acid }] }")}]",
        )
        val actual = read.notPlayed to (seenOn(read) { it.attack.damage } to seenOn(read) { it.unbloodiedDamage })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more damage while not bloodied listing a type twice is told and the attack plays as printed`() {
        // Given
        val twice = "[{ amount: { dice: 2d4 }, type: piercing }, { amount: { dice: 1d4 }, type: piercing }]"
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.altDamage.damage", "altDamage")) to
            (listOf(ONE_D4_PIERCING) to null)

        // When
        val read = aMonsterWith("actions: [${bitesWith("{ when: notBloodied, damage: $twice }")}]")
        val actual = read.notPlayed to (seenOn(read) { it.attack.damage } to seenOn(read) { it.unbloodiedDamage })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `printed damage listing a type twice tells more damage while not bloodied and plays as printed`() {
        // Given
        val again = ", { amount: { dice: 1d6 }, type: piercing }"
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.altDamage.damage", "altDamage")) to
            (listOf(ONE_D4_PIERCING, DamageSeen(DamageType.Piercing, listOf(6), 1)) to null)

        // When
        val read = aMonsterWith("actions: [${bitesWith("{ when: notBloodied, damage: $TWO_D4 }", again)}]")
        val actual = read.notPlayed to (seenOn(read) { it.attack.damage } to seenOn(read) { it.unbloodiedDamage })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an occasion the rules do not know is refused`() {
        // Given
        val expected = listOf(
            "0.actions.0.activation.resolution.altDamage.when: must be one of \"notBloodied\", \"targetBloodied\", " +
                "\"advantage\", \"charge\"",
        )

        // When
        val actual = toldOfAMonsterWith("actions: [${bitesWith("{ when: always, damage: $TWO_D4 }")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more damage after a charge of so many feet is told and the attack plays as printed`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.altDamage.when", "charge")) to
            (listOf(ONE_D4_PIERCING) to null)

        // When
        val read = aMonsterWith("actions: [${bitesWith("{ when: charge, feet: 20, damage: $TWO_D4 }")}]")
        val actual = read.notPlayed to (seenOn(read) { it.attack.damage } to seenOn(read) { it.occasional?.damage })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charge longer than 30 feet is told like any other`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.altDamage.when", "charge")) to
            (listOf(ONE_D4_PIERCING) to null)

        // When
        val read = aMonsterWith("actions: [${bitesWith("{ when: charge, feet: 40, damage: $TWO_D4 }")}]")
        val actual = read.notPlayed to (seenOn(read) { it.attack.damage } to seenOn(read) { it.unbloodiedDamage })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more damage after a charge printing no feet is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.altDamage.feet: missing, expected a number")

        // When
        val actual = toldOfAMonsterWith("actions: [${bitesWith("{ when: charge, damage: $TWO_D4 }")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `feet printed with more damage while not bloodied are refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.altDamage: unknown key \"feet\"")

        // When
        val actual = toldOfAMonsterWith("actions: [${bitesWith("{ when: notBloodied, feet: 20, damage: $TWO_D4 }")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `feet printed with more damage with advantage are refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.altDamage: unknown key \"feet\"")

        // When
        val actual = toldOfAMonsterWith("actions: [${bitesWith("{ when: advantage, feet: 20, damage: $TWO_D4 }")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charge of no feet is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.altDamage.feet: must be at least 1")

        // When
        val actual = toldOfAMonsterWith("actions: [${bitesWith("{ when: charge, feet: 0, damage: $TWO_D4 }")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charge of fewer than no feet is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.altDamage.feet: must be at least 1")

        // When
        val actual = toldOfAMonsterWith("actions: [${bitesWith("{ when: charge, feet: -10, damage: $TWO_D4 }")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charge of feet written as text is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.altDamage.feet: expected a number, found text")

        // When
        val actual = toldOfAMonsterWith("actions: [${bitesWith("{ when: charge, feet: twenty, damage: $TWO_D4 }")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charge of part of a foot is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.altDamage.feet: must be a whole number")

        // When
        val actual = toldOfAMonsterWith("actions: [${bitesWith("{ when: charge, feet: 2.5, damage: $TWO_D4 }")}]")

        // Then
        assertEquals(expected, actual)
    }
}
