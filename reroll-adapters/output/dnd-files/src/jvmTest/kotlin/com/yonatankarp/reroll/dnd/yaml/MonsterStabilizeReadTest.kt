package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's riders that may soften its attack: a hit that leaves a creature it drops to 0 Stable (`stabilize` on a
// hit) plays; any rider effect not known to only add to what the attack does, and the stabilizing anywhere else, is
// told by its kind and leaves the whole action out, which would otherwise play stronger than printed. A rider that only
// adds is told and the attack plays without it, as before.

private const val AT = "actions.0.activation.resolution"

private const val STABILIZE = "{ kind: stabilize }"

private const val PRONE = "{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }"

private val NONE_PLAYS = NotPlayedYet("", "monster")

/** A bite with [riders] written on its resolution. */
private fun aBiteWith(riders: String) = aMonsterWith("actions: [${anAttack("Bite", clawResolvedBy(A_BITE_ATTACK.dropLast(2) + ", $riders }"))}]")

/** What is told of a bite written with [riders], the places of its actions that play, and whether its hit stabilizes. */
private fun read(riders: String): Triple<List<NotPlayedYet>, List<KnownAction.Id>, List<Boolean>> = aBiteWith(riders).let { entry ->
    Triple(entry.notPlayed, entry.monster.stats().actions.map { it.id }, entry.monster.actions.map { it.stabilizes })
}

/** What is told of a bite whose hit leaves [effect] and the places of its actions that play. */
private fun aHitLeaving(effect: String) = read("onHit: [$effect]").let { (told, places, _) -> told to places }

private val THE_BITE = listOf(KnownAction.Id.Printed(0))

class MonsterStabilizeReadTest {
    @Test
    fun `a hit that stabilizes plays it and tells nothing`() {
        // Given
        val expected = Triple(emptyList<NotPlayedYet>(), THE_BITE, listOf(true))

        // When
        val actual = read("onHit: [$STABILIZE]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that stabilizes and knocks prone plays the stabilizing and is told the rider`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("$AT.onHit", "onHit")), THE_BITE, listOf(true))

        // When
        val actual = read("onHit: [$PRONE, $STABILIZE]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit with nothing on it does not stabilize`() {
        // Given
        val expected = Triple(emptyList<NotPlayedYet>(), THE_BITE, listOf(false))

        // When
        val actual = read("onHit: [], onMiss: []")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stabilizing anywhere but on a hit is told by its kind and leaves the whole action out`() {
        // Given
        val places = mapOf(
            "onMiss" to "onMiss: [$STABILIZE]",
            "onHitOncePerTurn" to "onHitOncePerTurn: [$STABILIZE]",
            "onHitSave.onSuccess" to "onHitSave: { ability: con, dc: { base: 12 }, onFail: [$PRONE], onSuccess: [$STABILIZE] }",
        )
        val expected = mapOf(
            "onMiss" to listOf(NotPlayedYet("$AT.onMiss", "onMiss"), NotPlayedYet("$AT.onMiss.0", "stabilize"), NONE_PLAYS),
            "onHitOncePerTurn" to listOf(
                NotPlayedYet("$AT.onHitOncePerTurn", "onHitOncePerTurn"), NotPlayedYet("$AT.onHitOncePerTurn.0", "stabilize"), NONE_PLAYS,
            ),
            "onHitSave.onSuccess" to listOf(
                NotPlayedYet("$AT.onHitSave", "onHitSave"), NotPlayedYet("$AT.onHitSave.onSuccess.0", "stabilize"), NONE_PLAYS,
            ),
        )

        // When
        val actual = places.mapValues { (_, rider) -> read(rider).first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stabilizing on a failed save after a hit is told at its place and leaves the whole action out`() {
        // Given
        val expected = listOf(
            NotPlayedYet("$AT.onHitSave", "onHitSave"), NotPlayedYet("$AT.onHitSave.onFail.1", "stabilize"), NONE_PLAYS,
        ) to emptyList<KnownAction.Id>()

        // When
        val actual = read("onHitSave: { ability: con, dc: { base: 12 }, onFail: [$PRONE, $STABILIZE] }").let { it.first to it.second }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider effect that may help its target, or a stabilizing, on a natural 20 is told at its place and leaves the whole action out`() {
        // Given
        val heal = "{ kind: heal, amount: { dice: 1d4 } }"
        val written = mapOf(
            "natural20.onHit.1" to ("natural20: { onHit: [$PRONE, $heal] }" to "heal"),
            "natural20.onHit.0" to ("natural20: { onHit: [$STABILIZE] }" to "stabilize"),
            "natural20.onHitSave.onFail.0" to ("natural20: { onHitSave: { ability: con, dc: { base: 12 }, onFail: [$heal] } }" to "heal"),
            "natural20.onHitSave.onSuccess.0" to
                ("natural20: { onHitSave: { ability: con, dc: { base: 12 }, onSuccess: [$heal] } }" to "heal"),
        )
        val expected = written.mapValues { (place, row) ->
            listOf(NotPlayedYet("$AT.natural20", "natural20"), NotPlayedYet("$AT.$place", row.second), NONE_PLAYS) to
                emptyList<KnownAction.Id>()
        }

        // When
        val actual = written.mapValues { (_, row) -> read(row.first).let { it.first to it.second } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider effect that only adds on a natural 20 leaves the attack playing`() {
        // Given
        val expected = listOf(NotPlayedYet("$AT.natural20", "natural20")) to THE_BITE

        // When
        val actual = read("natural20: { onHit: [$PRONE], onHitSave: { ability: con, dc: { base: 12 }, onFail: [$PRONE] } }")
            .let { it.first to it.second }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stabilizing written with more than its kind is told and leaves the whole action out`() {
        // Given
        val expected = listOf(NotPlayedYet("$AT.onHit", "onHit"), NotPlayedYet("$AT.onHit.0", "stabilize"), NONE_PLAYS) to
            emptyList<KnownAction.Id>()

        // When
        val actual = aHitLeaving("{ kind: stabilize, duration: { minutes: 1 } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider effect that may help its target is told by its kind and leaves the whole action out`() {
        // Given
        val effects = mapOf(
            "faster" to "{ kind: modifier, modifier: { kind: bonus, to: speed, amount: { bonus: { base: 10 } } } }",
            "advantage on its own attacks" to "{ kind: modifier, modifier: { kind: advantage, on: attacks } }",
            "disadvantage on attacks against it" to "{ kind: modifier, modifier: { kind: disadvantage, on: attacksAgainst } }",
            "resistance" to "{ kind: modifier, modifier: { kind: resistance, damage: fire } }",
            "healing" to "{ kind: heal, amount: { dice: 1d4 } }",
            "a teleport, written as its kind alone" to "{ kind: teleport }",
            "a modifier written as no map" to "{ kind: modifier, modifier: bonus }",
        )
        val kinds = mapOf("healing" to "heal", "a teleport, written as its kind alone" to "teleport")
        val told = { kind: String -> listOf(NotPlayedYet("$AT.onHit", "onHit"), NotPlayedYet("$AT.onHit.0", kind), NONE_PLAYS) }
        val expected = effects.mapValues { (name, _) -> told(kinds[name] ?: "modifier") to emptyList<KnownAction.Id>() }

        // When
        val actual = effects.mapValues { (_, effect) -> aHitLeaving(effect) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each rider effect that only adds is told with its rider and the attack plays without it`() {
        // Given
        val effects = mapOf(
            "condition" to "{ kind: applyCondition, condition: restrained, duration: { minutes: 1 } }",
            "pull" to "{ kind: forcedMove, feet: 10, direction: toward }",
            "area" to "{ kind: zone, zone: area, radius: 0, duration: { minutes: 1 } }",
            "one action" to "{ kind: modifier, modifier: { kind: actionLimit } }",
            "lingering damage" to "{ kind: modifier, modifier: { kind: lingeringDamage } }",
            "mark" to "{ kind: modifier, modifier: { kind: mark } }",
            "no healing" to "{ kind: modifier, modifier: { kind: noHealing } }",
            "immune to its save" to "{ kind: modifier, modifier: { kind: areaImmunity } }",
            "advantage against it" to "{ kind: modifier, modifier: { kind: advantage, on: attacksAgainst } }",
            "disadvantage on its attacks" to "{ kind: modifier, modifier: { kind: disadvantage, on: attacks } }",
            "slower" to "{ kind: modifier, modifier: { kind: bonus, to: speed, amount: { bonus: { base: 10 } }, subtract: true } }",
        )
        val expected = effects.mapValues { listOf(NotPlayedYet("$AT.onHit", "onHit")) to THE_BITE }

        // When
        val actual = effects.mapValues { (_, effect) -> aHitLeaving(effect) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider effect that only adds on a miss, once a turn or after a save leaves the attack playing`() {
        // Given
        val riders = listOf(
            "onMiss: [$PRONE]",
            "onHitOncePerTurn: [$PRONE]",
            "onHitSave: { ability: con, dc: { base: 12 }, onFail: [$PRONE], onSuccess: [{ kind: modifier, modifier: { kind: areaImmunity } }] }",
        )
        val expected = listOf(THE_BITE, THE_BITE, THE_BITE)

        // When
        val actual = riders.map { read(it).second }

        // Then
        assertEquals(expected, actual)
    }
}

// The bite's resolution: +5 to hit for 2d4 Piercing damage.
private const val A_BITE_ATTACK = "{ kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [{ amount: { dice: 2d4 }, type: piercing }] }"
