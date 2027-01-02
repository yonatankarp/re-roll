package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Parry: a Reaction set off by an attack roll hitting the monster (only a melee one where it writes
// `melee: true`), adding the bonus of its one `acAgainstHit` effect to its Armor Class against that attack. Any other
// piece beside it is told, and the action is left out at its place.

/** A Parry adding [bonus] to Armor Class against a hit set off as [trigger], with [effects] after its own effect. */
private fun aParry(bonus: Int = 2, trigger: String = "{ hitByAttack: true, melee: true }", effects: String = "", keys: String = "") =
    "{ name: Parry, $keys activation: { cost: [reaction], trigger: $trigger, targeting: { self: true }, " +
        "resolution: { kind: automatic, damage: [], effects: [{ kind: acAgainstHit, bonus: $bonus }$effects] } } }"

/** A Riposte, a Parry that also attacks the attacker back, as the shipped pirate captain prints one. */
private const val A_RIPOSTE = "{ name: Riposte, activation: { cost: [reaction], trigger: { hitByAttack: true, melee: true }, " +
    "targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: automatic, damage: [], " +
    "effects: [{ kind: acAgainstHit, bonus: 3 }, { kind: strike, action: Claw, advantage: false, approach: false }] } } }"

class MonsterParryReadTest {
    @Test
    fun `a Parry against melee attacks is read at its place with its bonus and tells nothing`() {
        // Given
        val expected = mapOf(1 to Monster.Parry("Parry", 3, melee = true)) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aParry(bonus = 3)}]")
        val actual = read.monster.parries to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Parry printing no melee holds against any attack that hits`() {
        // Given
        val expected = mapOf(1 to Monster.Parry("Parry", 2, melee = false))

        // When
        val actual = aMonsterWith("actions: [$A_CLAW, ${aParry(trigger = "{ hitByAttack: true }")}]").monster.parries

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Parry keeps its place so the attack printed after it is still known by its own`() {
        // Given
        val expected = A_CLAW_NAME

        // When
        val actual = aMonsterWith("actions: [${aParry()}, $A_CLAW]").monster.action(1)?.name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Riposte is told by its attack back and its target and plays no Parry`() {
        // Given
        val expected = emptyMap<Int, Monster.Parry>() to listOf("strike", "targeting")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, $A_RIPOSTE]")
        val actual = read.monster.parries to read.notPlayed.map { it.piece }.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Parry that also teleports is told by its teleport and plays no Parry`() {
        // Given
        val expected = emptyMap<Int, Monster.Parry>() to listOf("teleport")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aParry(effects = ", { kind: teleport, feet: 60 }")}]")
        val actual = read.monster.parries to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Parry set off by a hit on an ally is told by its trigger and plays no Parry`() {
        // Given
        val expected = emptyMap<Int, Monster.Parry>() to listOf("allyHit", "within")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aParry(trigger = "{ hitByAttack: true, allyHit: true, within: 30 }")}]")
        val actual = read.monster.parries to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Parry set off by no hit is told by its trigger and plays no Parry`() {
        // Given
        val expected = emptyMap<Int, Monster.Parry>() to listOf("trigger", "missed")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aParry(trigger = "{ missed: true }")}]")
        val actual = read.monster.parries to read.notPlayed.map { it.piece }.sortedDescending()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Parry printing a recharge is told by it and plays no Parry`() {
        // Given
        val expected = emptyMap<Int, Monster.Parry>() to listOf("recharge")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aParry(keys = "recharge: 5,")}]")
        val actual = read.monster.parries to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each shipped Parry that does not last plays with its printed bonus`() {
        // Given
        val expected = mapOf(
            "srd52:monster/bandit-captain" to 2, "srd52:monster/erinyes" to 4, "srd52:monster/gladiator" to 3,
            "srd52:monster/knight" to 2, "srd52:monster/marilith" to 5, "srd52:monster/noble" to 2,
            "srd52:monster/warrior-veteran" to 2,
        )

        // When
        val read = shippedIds("monsters").associate { it.toString() to shipped<MonsterEntry>(it.toString()).monster.parries.filterValues { !it.lasts } }
        val actual = read.filterValues { it.isNotEmpty() }.mapValues { (_, parries) -> parries.values.single().bonus }

        // Then
        assertEquals(expected, actual)
    }
}

private const val A_CLAW_NAME = "Claw"
