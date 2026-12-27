package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's damage cut: a Reaction set off by an attack roll hitting the monster (only a ranged one where it
// writes `ranged: true`, only one of the damage types `damagedBy` lists where it lists any), cutting the damage by the
// amount of its one `reduceDamage` effect. Its throw back (`deflect`) is told while the cut plays; any other piece
// beside it is told, and the action left out at its place.

/** A damage cut of 1d10 + 6 set off as [trigger], costing [cost], with [effects] after its own effect and [cutKeys] in it. */
private fun aCut(
    trigger: String = "{ hitByAttack: true, ranged: true, damagedBy: [piercing] }",
    cost: String = "[reaction, { resource: \"recharge:deflect-missile\" }]",
    keys: String = "recharge: 5,",
    cutKeys: String = "",
    effects: String = "",
    targeting: String = "{ self: true }",
) = "{ name: Deflect Missile, $keys activation: { cost: $cost, trigger: $trigger, targeting: $targeting, " +
    "resolution: { kind: automatic, damage: [], effects: [{ kind: reduceDamage, halve: false, $cutKeys" +
    "amount: { dice: 1d10, bonus: { base: 6, add: [] } } }$effects] } } }"

/** A damage cut as a sentence: its place and name, what sets it off, the amount it cuts by and how often it is used. */
private fun Monster.cuts(): Map<Int, String> {
    val numbers = stats()
    return damageCuts.mapValues { (_, cut) ->
        "${cut.name}, ranged ${cut.ranged}, against ${cut.against.sorted()}, " +
            "${cut.amount.diceFor(numbers)} + ${cut.amount.bonusFor(numbers)}, ${cut.uses}"
    }
}

private val D1D10 = DiceExpression.of("1d10")

private val ON_A_RECHARGE_OF_5 = Monster.Action.Uses.Recharge(Pool.of("recharge:deflect-missile"), 5)

class MonsterDamageCutReadTest {
    @Test
    fun `a damage cut is read at its place with what sets it off, its amount and its recharge, and tells nothing`() {
        // Given
        val expected = mapOf(1 to "Deflect Missile, ranged true, against [${DamageType.Piercing}], $D1D10 + 6, $ON_A_RECHARGE_OF_5") to
            emptyList<String>()

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aCut()}]")
        val actual = read.monster.cuts() to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage cut costing the reaction alone, against any hit, is used as often as the reaction`() {
        // Given
        val expected = mapOf(1 to "Deflect Missile, ranged false, against [], $D1D10 + 6, null")

        // When
        val actual = aMonsterWith("actions: [$A_CLAW, ${aCut(trigger = "{ hitByAttack: true }", cost = "[reaction]", keys = "")}]")
            .monster.cuts()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage cut's throw back is told while the cut plays`() {
        // Given
        val expected = setOf(1) to listOf("deflect")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aCut(cutKeys = "deflect: { range: 60, ability: dex, dc: 17, damage: [] }, ")}]")
        val actual = read.monster.damageCuts.keys to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction that halves the damage is told by it and cuts nothing`() {
        // Given
        val expected = emptySet<Int>() to listOf("halve")
        val halving = "{ name: Uncanny Dodge, activation: { cost: [reaction], trigger: { hitByAttack: true }, targeting: { self: true }, " +
            "resolution: { kind: automatic, damage: [], effects: [{ kind: reduceDamage, halve: true }] } } }"

        // When
        val read = aMonsterWith("actions: [$A_CLAW, $halving]")
        val actual = read.monster.damageCuts.keys to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage cut with a recharge and no pool to count it in is told by it and cuts nothing`() {
        // Given
        val expected = emptySet<Int>() to listOf("recharge")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aCut(cost = "[reaction]")}]")
        val actual = read.monster.damageCuts.keys to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage cut set off by something other than a hit is told by its trigger and cuts nothing`() {
        // Given
        val expected = emptySet<Int>() to listOf("trigger", "damaged")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aCut(trigger = "{ damaged: true }")}]")
        val actual = read.monster.damageCuts.keys to read.notPlayed.map { it.piece }.sortedDescending()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage cut guarding another creature is told by its targeting and cuts nothing`() {
        // Given
        val expected = emptySet<Int>() to listOf("targeting")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aCut(targeting = "{ creatures: 1, range: 5, side: ally }")}]")
        val actual = read.monster.damageCuts.keys to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage cut with a teleport beside it is told by it and cuts nothing`() {
        // Given
        val expected = emptySet<Int>() to listOf("teleport")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aCut(effects = ", { kind: teleport, range: 30 }")}]")
        val actual = read.monster.damageCuts.keys to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stone giant's deflect missile is the one shipped damage cut, its throw back told`() {
        // Given
        val expected = mapOf(
            "srd52:monster/stone-giant" to mapOf(
                2 to "Deflect Missile, ranged true, against ${listOf(DamageType.Bludgeoning, DamageType.Piercing, DamageType.Slashing).sorted()}, " +
                    "$D1D10 + 6, $ON_A_RECHARGE_OF_5",
            ),
        )

        // When
        val actual = shippedIds("monsters")
            .associate { it.toString() to shipped<MonsterEntry>(it.toString()).monster.cuts() }
            .filterValues { it.isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }
}
