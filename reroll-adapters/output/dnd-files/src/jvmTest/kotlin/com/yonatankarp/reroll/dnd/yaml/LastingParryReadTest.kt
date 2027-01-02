package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Reaction that raises its Armor Class against a hit until the start of its next turn, as a mage's Shield:
// a bonus to Armor Class kept until then, with a note beside it read as nothing and the Magic Missile it answers read
// too. A note or a spell answered beside a Parry that does not last is told.

/** A Shield of +[bonus] set off as [trigger], with [effects] after its own effect and [keys] before its activation. */
private fun aShield(
    bonus: Int = 5,
    trigger: String = "{ hitByAttack: true, targetedBySpell: 'srd52:spell/magic-missile' }",
    cost: String = "[reaction]",
    effects: String = ", { kind: note, text: Magic Missile immunity is not yet automated }",
    keys: String = "",
) = "{ name: Shield, $keys activation: { cost: $cost, trigger: $trigger, targeting: { self: true }, " +
    "resolution: { kind: automatic, damage: [], effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, " +
    "amount: { bonus: { base: $bonus, add: [] } } }, duration: { until: yourNextTurnStart } }$effects] } } }"

/** A Parry of +2 against any hit, with [trigger] and [effects] after its own effect. */
private fun aParry(trigger: String = "{ hitByAttack: true }", effects: String = "") =
    "{ name: Parry, activation: { cost: [reaction], trigger: $trigger, targeting: { self: true }, " +
        "resolution: { kind: automatic, damage: [], effects: [{ kind: acAgainstHit, bonus: 2 }$effects] } } }"

private fun parriesOf(action: String) = aMonsterWith("actions: [$A_CLAW, $action]").let { it.monster.parries to it.notPlayed.map { told -> told.piece } }

class LastingParryReadTest {
    @Test
    fun `a shield is read as a parry against any hit that lasts and tells nothing`() {
        // Given
        val expected = mapOf(1 to Monster.Parry("Shield", 5, melee = false, lasts = true)) to emptyList<String>()

        // When
        val actual = parriesOf(aShield())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield spending a use of a pool is read with its uses a day`() {
        // Given
        val expected = mapOf(
            1 to Monster.Parry("Shield", 5, melee = false, lasts = true, uses = Monster.Action.Uses.PerDay(Pool.of("day:protective-magic"), 3)),
        ) to emptyList<String>()

        // When
        val actual = parriesOf(aShield(cost = "[reaction, { resource: 'day:protective-magic' }]", keys = "perDay: 3,"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a note beside a parry that does not last is told by its effects`() {
        // Given
        val expected = emptyMap<Int, Monster.Parry>() to listOf("effects")

        // When
        val actual = parriesOf(aParry(effects = ", { kind: note, text: Something }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell answered by a parry that does not last is told by it`() {
        // Given
        val expected = emptyMap<Int, Monster.Parry>() to listOf("targetedBySpell")

        // When
        val actual = parriesOf(aParry(trigger = "{ hitByAttack: true, targetedBySpell: 'srd52:spell/magic-missile' }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus kept until the end of the monster's next turn is no shield`() {
        // Given
        val expected = emptyMap<Int, Monster.Parry>()

        // When
        val actual = parriesOf(aShield().replace("yourNextTurnStart", "yourNextTurnEnd")).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each shipped shield plays with its printed bonus and its uses`() {
        // Given
        val expected = mapOf(
            "srd52:monster/archmage" to (5 to 3), "srd52:monster/lich" to (5 to null), "srd52:monster/mage" to (5 to 3),
        )

        // When
        val read = shippedIds("monsters").associate { it.toString() to shipped<MonsterEntry>(it.toString()).monster.parries.values }
        val actual = read.mapValues { (_, parries) -> parries.filter { it.lasts } }.filterValues { it.isNotEmpty() }
            .mapValues { (_, shields) -> shields.single().let { it.bonus to (it.uses as? Monster.Action.Uses.PerDay)?.most } }

        // Then
        assertEquals(expected, actual)
    }
}
