package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A piece of a failed save written in a shape the rules do not know, with an unknown key, a key missing, a value of
// another type or a number where a map belongs, is told whole as a piece not played yet, never refused: content may write
// more than the rules play. A stat block's save action is then left out, and a spell plays without what is told. A key
// misspelt in the save itself, or in a condition a stat block gives, is refused.

private const val LATER = "{ until: yourNextTurnEnd }"
private const val DICE = "[{ amount: { dice: 2d4 }, type: acid }]"

private fun laterDamage(modifier: String, duration: String = LATER) =
    "{ kind: modifier, modifier: { kind: lingeringDamage, $modifier }, duration: $duration }"

private fun worsening(secondFailure: String) =
    "{ kind: applyCondition, condition: restrained, duration: { minutes: 1 }, repeatSave: true, secondFailure: $secondFailure }"

private fun theBreath(onFail: String = "", edges: String = "[]", rest: String = "") =
    "actions: [$A_CLAW, { name: Breath, activation: { cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, " +
        "resolution: { kind: save, ability: con, dc: { base: 13, add: [] }, damage: [{ amount: { dice: 2d6 }, type: necrotic }], " +
        "onSuccessDamage: none, onFail: [$onFail], onSuccess: [], edges: $edges$rest } } }]"

private fun aBreath(onFail: String = "", edges: String = "[]") = aMonsterWith(theBreath(onFail, edges))

private fun theBlast(onFail: String = "", higher: String = "", rest: String = "") =
    "level: 1, duration: instantaneous, ${higher}activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, " +
        "resolution: { kind: save, ability: con, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d6 }, type: radiant }], " +
        "onSuccessDamage: half, onFail: [$onFail]$rest } }"

private fun aBlast(onFail: String, higher: String = "") = aSpellWith(theBlast(onFail, higher))

private fun told(place: String, piece: String) = listOf(NotPlayedYet(place, piece))

private const val BREATH = "actions.1.activation.resolution"
private const val BLAST = "activation.resolution.onFail.0"

class FailedSaveMisreadTest {
    @Test
    fun `a stat block's failure written in a shape the rules do not know is told, and its action left out`() {
        // Given
        val later = told("$BREATH.onFail.0", "lingeringDamage")
        val drained = told("$BREATH.onFail.0", "drainMaxHp")
        val worse = told("$BREATH.onFail.0.secondFailure", "secondFailure")
        val rows = mapOf(
            "later damage with an unknown key" to (laterDamage("when: turnEnd, damage: $DICE, once: true, spreads: true") to later),
            "later damage with no damage" to (laterDamage("when: turnEnd, once: true") to later),
            "later damage whose time is a list" to (laterDamage("when: [turnEnd], damage: $DICE, once: true") to later),
            "later damage for a number" to (laterDamage("when: turnEnd, damage: $DICE, once: true", duration = "3") to later),
            "later damage that is a number" to (laterDamage("when: turnEnd, damage: 7, once: true") to later),
            "a drain with an unknown key" to ("{ kind: drainMaxHp, until: dawn }" to drained),
            "a worse condition with an unknown key" to (worsening("{ condition: petrified, duration: { minutes: 1 }, spreads: true }") to worse),
            "a worse condition with no condition" to (worsening("{ duration: { minutes: 1 } }") to worse),
            "a worse condition that is a word" to (worsening("petrified") to worse),
            "a worse condition that is a number" to (worsening("7") to worse),
            "a largest size that is a number" to (
                "{ kind: applyCondition, condition: prone, duration: { minutes: 1 }, maxSize: 7 }" to told("$BREATH.onFail.0.maxSize", "maxSize")
                ),
        )
        val expected = rows.mapValues { (_, row) -> row.second to true }

        // When
        val actual = rows.eachRead { (onFail, _) -> aBreath(onFail).let { it.notPlayed to it.monster.saveActions.isEmpty() } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `the edges of a stat block's save written in a shape the rules do not know are told, and its action left out`() {
        // Given
        val rows = mapOf(
            "an unknown key" to "[{ creatureTypes: [undead], roll: disadvantage, atNight: true }]",
            "no roll" to "[{ creatureTypes: [undead] }]",
            "types that are a word" to "[{ creatureTypes: undead, roll: disadvantage }]",
            "a number for an edge" to "[7]",
            "a number for them all" to "7",
        )
        val expected = rows.mapValues { told("$BREATH.edges", "edges") to true }

        // When
        val actual = rows.eachRead { edges -> aBreath(edges = edges).let { it.notPlayed to it.monster.saveActions.isEmpty() } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `an empty edges map writes nothing, so nothing is told of it`() {
        // Given
        val rows = mapOf("an empty map" to "{}", "an empty list" to "[]")
        val expected = rows.mapValues { emptyList<NotPlayedYet>() }

        // When
        val actual = rows.eachRead { edges -> aBreath(edges = edges).notPlayed }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a spell's failure written in a shape the rules do not know is told, and the spell plays without it`() {
        // Given
        val later = told("$BLAST.modifier", "lingeringDamage")
        val drained = told(BLAST, "drainMaxHp")
        val blinded = told(BLAST, "applyCondition")
        val rows = mapOf(
            "later damage with an unknown key" to (laterDamage("when: turnEnd, damage: $DICE, once: true, spreads: true") to later),
            "later damage with no damage" to (laterDamage("when: turnEnd, once: true") to later),
            "later damage whose time is a list" to (laterDamage("when: [turnEnd], damage: $DICE, once: true") to later),
            "later damage that is a number" to (laterDamage("when: turnEnd, damage: 7, once: true") to later),
            "a drain with an unknown key" to ("{ kind: drainMaxHp, until: dawn }" to drained),
            "a condition with an unknown key" to (
                "{ kind: applyCondition, condition: blinded, duration: { minutes: 1 }, repeatSave: true, spreads: true }" to blinded
                ),
            "a condition with no condition" to ("{ kind: applyCondition, duration: { minutes: 1 }, repeatSave: true }" to blinded),
            "a condition saved against again by a word" to (
                "{ kind: applyCondition, condition: blinded, duration: { minutes: 1 }, repeatSave: often }" to blinded
                ),
            "a condition for a number" to ("{ kind: applyCondition, condition: blinded, duration: 1, repeatSave: true }" to blinded),
        )
        val expected = rows.mapValues { (_, row) -> row.second to true }

        // When
        val actual = rows.eachRead { (onFail, _) -> aBlast(onFail).let { it.notPlayed to (it.spell != null) } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `dice a higher slot adds to the first damage by anything but true are told`() {
        // Given
        val rows = mapOf("a word" to "sometimes", "a number" to "7", "a map" to "{ of: 2 }")
        val initial = "upcast.perSlotLevel.initial"
        val expected = rows.mapValues { told(initial, "initial") }

        // When
        val actual = rows.eachRead { written ->
            aBlast(onFail = "", higher = "upcast: { perSlotLevel: { addDice: 1d6, initial: $written } }, ").notPlayed.filter { it.at == initial }
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a misspelt key of a stat block's save, or of a condition it gives, is refused`() {
        // Given
        val rows = mapOf(
            "edgs for edges" to (theBreath(rest = ", edgs: []") to "0.$BREATH: unknown key \"edgs\""),
            "maxSiz for maxSize" to (
                theBreath("{ kind: applyCondition, condition: prone, duration: { minutes: 1 }, maxSiz: medium }") to "0.$BREATH.onFail.0: unknown key \"maxSiz\""
                ),
        )
        val expected = rows.mapValues { (_, row) -> listOf(row.second) }

        // When
        val actual = rows.eachRead { (written, _) -> toldOfAMonsterWith(written) }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a misspelt key of a spell's save is refused`() {
        // Given
        val expected = listOf("0.activation.resolution: unknown key \"edgs\"")

        // When
        val actual = toldOfASpellWith(theBlast(rest = ", edgs: []"))

        // Then
        assertEquals(expected, actual)
    }
}
