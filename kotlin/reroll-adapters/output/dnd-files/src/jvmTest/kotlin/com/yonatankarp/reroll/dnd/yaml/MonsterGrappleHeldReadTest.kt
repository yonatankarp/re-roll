package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that grapples may also give conditions that last only while the grapple holds (`endsWith:
// grappled`, SRD 5.2.1 11-monsters-and-animals.txt 13319-13322, Restrained "until the grapple ends"): they play with
// the grapple. Any other condition or key beside it keeps the whole hit told, as before.

private const val GRAPPLED = "{ kind: applyCondition, condition: grappled, escapeDc: 13, duration: { minutes: 1 }, " +
    "repeatSave: false, endsOnDamage: false, maxSize: large }"

/** A condition given beside the grapple, written with [more]. */
private fun beside(condition: String, more: String = ", endsWith: grappled, maxSize: large, duration: { minutes: 1 }") =
    "{ kind: applyCondition, condition: $condition$more, repeatSave: false, endsOnDamage: false }"

private val TOLD = listOf(NotPlayedYet("actions.0.activation.resolution.onHit", "onHit")) to listOf<Monster.Action.Grapple?>(null)

/** What is told of a bite whose hit leaves [effects], and the grapple of each action that plays. */
private fun read(effects: String): Pair<List<NotPlayedYet>, List<Monster.Action.Grapple?>> = aMonsterWith(
    "actions: [${anAttack("Bite", clawResolvedBy(A_HELD_BITE.dropLast(2) + ", onHit: [$effects] }"))}]",
).let { entry -> entry.notPlayed to entry.monster.actions.map { it.grapple } }

private fun held(vararg conditions: Condition) =
    emptyList<NotPlayedYet>() to listOf(Monster.Action.Grapple(Dc.of(13), Size.Large, conditions.toSet()))

class MonsterGrappleHeldReadTest {
    @Test
    fun `a Restrained that ends with the grapple plays held with it`() {
        // Given
        val expected = held(Condition.Restrained)

        // When
        val actual = read("$GRAPPLED, ${beside("restrained")}")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any condition may end with the grapple, each held with it, written before or after it`() {
        // Given
        val expected = listOf(held(Condition.Stunned), held(Condition.Restrained, Condition.Stunned))

        // When
        val actual = listOf(
            "${beside("stunned")}, $GRAPPLED",
            "$GRAPPLED, ${beside("restrained")}, ${beside("stunned")}",
        ).map(::read)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tied condition may leave out its time, but not a size limit the grapple has`() {
        // Given
        val expected = listOf(held(Condition.Restrained), TOLD)

        // When
        val actual = listOf(
            "$GRAPPLED, ${beside("restrained", ", endsWith: grappled, maxSize: large")}",
            "$GRAPPLED, ${beside("restrained", ", endsWith: grappled, duration: { minutes: 1 }")}",
        ).map(::read)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition beside the grapple that does not end with it, or ends with another, keeps the hit told`() {
        // Given
        val written = mapOf(
            "no tie" to beside("restrained", ", maxSize: large, duration: { minutes: 1 }"),
            "kept off by immunity only" to beside("restrained", ", immuneWith: grappled, maxSize: large, duration: { minutes: 1 }"),
            "a tie a cure could end, to Poisoned" to beside("paralyzed", ", endsWith: poisoned, maxSize: large, duration: { minutes: 1 }"),
            "another size" to beside("restrained", ", endsWith: grappled, maxSize: medium, duration: { minutes: 1 }"),
            "another time" to beside("restrained", ", endsWith: grappled, maxSize: large, duration: { minutes: 10 }"),
            "a time in rounds" to beside("restrained", ", endsWith: grappled, maxSize: large, duration: { rounds: 10 }"),
            "another key" to beside("restrained", ", endsWith: grappled, maxSize: large, duration: { minutes: 1 }, endsOnSpell: true"),
            "a repeated save" to beside("restrained").replace("repeatSave: false", "repeatSave: true"),
            "an end on damage" to beside("restrained").replace("endsOnDamage: false", "endsOnDamage: true"),
            "a second grapple" to GRAPPLED,
            "a Grappled tied to the grapple" to beside("grappled"),
            "a condition that is no condition" to beside("tangled"),
            "an effect of another kind" to "{ kind: forcedMove, endsWith: grappled }",
        )
        val expected = written.mapValues { TOLD }

        // When
        val actual = written.mapValues { (_, other) -> read("$GRAPPLED, $other") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tied Blinded on a hit that deals damage keeps the hit told`() {
        // Given
        val expected = TOLD

        // When
        val actual = read("$GRAPPLED, ${beside("blinded")}, ${beside("restrained")}")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit giving a condition that ends with another and no grapple stays told`() {
        // Given
        val expected = TOLD

        // When
        val actual = read(
            "{ kind: applyCondition, condition: poisoned, duration: { minutes: 1 } }, " +
                "{ kind: applyCondition, condition: paralyzed, endsWith: poisoned, duration: { minutes: 1 } }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit with no damage that grapples plays, grappling in place of damage`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(listOf(Monster.Action.Grapple(Dc.of(13), Size.Large, setOf(Condition.Restrained))) to 0)

        // When
        val actual = aMonsterWith("actions: [${anAttack("Smother", clawResolvedBy(NO_DAMAGE + "$GRAPPLED, ${beside("restrained")}] }"))}]")
            .let { entry -> entry.notPlayed to listOf(entry.monster.actions.map { it.grapple } to entry.monster.actions.sumOf { it.attack.damage.size }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit with no damage whose effects do not play is told, never refused, and one with no effects is refused`() {
        // Given
        val expected = listOf(
            listOf("actions.0.activation.resolution.onHit", "") to emptyList(),
            listOf("actions.0.activation.resolution.onHit", "") to emptyList(),
            emptyList<String>() to listOf("0.actions.0.activation.resolution.damage: must list at least 1 item"),
        )

        // When
        val actual = listOf(
            "{ kind: applyCondition, condition: restrained, duration: { minutes: 1 } }",
            "{ kind: stabilize }",
            null,
        ).map { effects ->
            val keys = "actions: [${anAttack("Smother", clawResolvedBy(effects?.let { NO_DAMAGE + "$it] }" } ?: "{ kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [] }"))}]"
            val told = if (effects == null) emptyList() else aMonsterWith(keys).let { entry -> entry.notPlayed.map { it.at } }
            told to toldOfAMonsterWith(keys)
        }

        // Then
        assertEquals(expected, actual)
    }
}

// An attack with no damage, its hit's effects to follow.
private const val NO_DAMAGE = "{ kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [], onHit: ["

// The bite's resolution: +5 to hit for 2d4 Piercing damage.
private const val A_HELD_BITE = "{ kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [{ amount: { dice: 2d4 }, type: piercing }] }"
