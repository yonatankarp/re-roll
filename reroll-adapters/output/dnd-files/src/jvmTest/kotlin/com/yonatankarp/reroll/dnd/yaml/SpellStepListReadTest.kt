package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a higher slot adds written as a list of steps taken together, and dice added to one damage alone, each seen cast
// with a slot of level 1, 2 and 9: a level 1 spell takes its steps no times, once and eight times over. Every spell
// here is invented, as no SRD spell writes a list or a part.

private const val LEVEL_ONE = "level: 1, duration: instantaneous"

private const val A_WISDOM_SAVE = "kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }"

private const val A_MINUTE_HELD = "{ concentration: true, minutes: 1 }"

/** The levels above a level 1 spell's own of a slot of level 1, 2 and 9. */
private val ABOVE = listOf(0, 1, 8)

private fun upcastBy(step: String) = "upcast: { perSlotLevel: $step }"

private fun aHealingWordGrowingBy(step: String) = aSpellWith(
    "$LEVEL_ONE, ${upcastBy(step)}, activation: { cost: [bonusAction, slot], targeting: { creatures: 1, range: 60, side: ally }, " +
        "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 2d4, bonus: { add: [{ kind: spellMod }] } } }] } }",
)

private fun aMindSpikeGrowingBy(step: String) =
    aSpellWith("$LEVEL_ONE, ${upcastBy(step)}, activation: { cost: [action, slot], $ONE_FOE, resolution: { $A_WISDOM_SAVE, damage: [{ amount: { dice: 2d8 }, type: psychic }] } }")

/** An arrow of 4d4 Acid on a hit and [later] more, 2d4 unless told, as its target's next turn ends. */
private fun anAcidArrowGrowingBy(step: String, later: String = "2d4") = aSpellWith(
    "$LEVEL_ONE, ${upcastBy(step)}, activation: { cost: [action, slot], $ONE_FOE, resolution: { kind: attack, attack: { type: spell }, " +
        "damage: [{ amount: { dice: 4d4 }, type: acid }], onHit: [{ kind: modifier, modifier: { kind: lingeringDamage, when: turnEnd, " +
        "damage: [{ amount: { dice: $later }, type: acid }], once: true }, duration: { until: yourNextTurnEnd } }] } }",
)

/** A cantrip of 1d8 Acid on a hit and [later] more, 1d8 unless told, as its target's turn ends. */
private fun aLingeringCantripGrowingBy(step: String, later: String = "1d8") = aSpellWith(
    "level: 0, duration: instantaneous, cantrip: { perTier: $step }, activation: { cost: [action], $ONE_FOE, resolution: { kind: attack, " +
        "attack: { type: spell }, damage: [{ amount: { dice: 1d8 }, type: acid }], onHit: [{ kind: modifier, modifier: { kind: lingeringDamage, " +
        "when: turnEnd, damage: [{ amount: { dice: $later }, type: acid }], once: true }, duration: { until: yourNextTurnEnd } }] } }",
)

private const val THE_MARKING = "targeting: { creatures: 1, range: 90, side: enemy }, resolution: { kind: automatic, damage: [], effects: [{ kind: modifier, " +
    "duration: $A_MINUTE_HELD, modifier: { kind: hitDamage, dealtBy: caster, damage: { amount: { dice: 1d6 }, type: force } } }] }"

private fun aMarkGrowingBy(step: String, more: String = "") =
    aSpellWith("level: 1, duration: $A_MINUTE_HELD, ${upcastBy(step)}, activation: { cost: [bonusAction, slot], $THE_MARKING }$more")

private fun aFavorGrowingBy(step: String) = aSpellWith(
    "level: 1, duration: { minutes: 1 }, ${upcastBy(step)}, activation: { cost: [bonusAction, slot], targeting: { self: true }, " +
        "resolution: { kind: automatic, damage: [], effects: [{ kind: modifier, duration: { minutes: 1 }, modifier: { kind: hitDamage, " +
        "dealtBy: bearer, weaponOnly: true, damage: { amount: { dice: 1d4 }, type: radiant } } }] } }",
)

private val SpellEntry.attack get() = spell?.resolves as? Spell.Resolution.Attack

private val SpellEntry.save get() = spell?.resolves as? Spell.Resolution.Save

private val SpellEntry.gives get() = spell?.resolves as? Automatic.Gives

private val DiceExpression?.words get() = this?.let { "${it.count}d${it.die.sides}" }

private val Damage?.words get() = this?.amount?.diceFor(ACreature).words

/** The dice its hit deals with each slot. */
private fun SpellEntry.hitDice() = ABOVE.map { attack?.damageWith(it).words }

/** The dice what its hit leaves deals later with each slot. */
private fun SpellEntry.laterDice() = ABOVE.map { attack?.laterDamageWith(it)?.dice.words }

/** The dice its favor adds to a hit with each slot. */
private fun SpellEntry.favorDice() = ABOVE.map { (gives?.gift as? Automatic.Favor)?.diceAbove(it).words }

/** The dice a failed save takes with each slot. */
private fun SpellEntry.failedDice() = ABOVE.map { (save?.onFail as? Spell.Resolution.Save.OnFail.Damages)?.damageWith(it).words }

class SpellStepListReadTest {
    @Test
    fun `healing grows by its dice and a creature together for each higher slot`() {
        // Given
        val expected = listOf("1 of 2d4", "2 of 4d4", "9 of 18d4") to emptyList<NotPlayedYet>()

        // When
        val actual = aHealingWordGrowingBy("[{ addTargets: 1 }, { addDice: 2d4 }]").let { read ->
            val healing = read.gives?.gift as? Automatic.Healing
            ABOVE.map { "${read.gives?.targetsAbove(it)?.count} of ${healing?.diceAbove(it).words}" } to read.notPlayed
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save's damage grows by its dice and a foe together for each higher slot`() {
        // Given
        val expected = listOf("2d8", "3d8", "10d8") to listOf(1, 2, 9)

        // When
        val actual = aMindSpikeGrowingBy("[{ addDice: 1d8 }, { addTargets: 1 }]").let { read ->
            read.failedDice() to ABOVE.map { read.save?.targetsAbove(it)?.count }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added in two steps of the same die add up`() {
        // Given
        val expected = listOf("2d8", "5d8", "26d8")

        // When
        val actual = aMindSpikeGrowingBy("[{ addDice: 1d8 }, { addDice: 2d8 }]").failedDice()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to an arrow's first damage grow its hit and not what it deals later`() {
        // Given
        val expected = listOf("4d4", "5d4", "12d4") to listOf("2d4", "2d4", "2d4")

        // When
        val actual = anAcidArrowGrowingBy("{ addDice: { dice: 1d4, part: 0 } }").let { it.hitDice() to it.laterDice() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to an arrow with no part named grow its hit and what it deals later alike`() {
        // Given
        val expected = listOf("4d4", "5d4", "12d4") to listOf("2d4", "3d4", "10d4")

        // When
        val actual = anAcidArrowGrowingBy("{ addDice: 1d4 }").let { it.hitDice() to it.laterDice() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to a second damage a spell does not have are told and grow nothing`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel", "addDice")) to listOf("4d4", "4d4", "4d4")

        // When
        val actual = anAcidArrowGrowingBy("{ addDice: { dice: 1d4, part: 1 } }").let { it.notPlayed to it.hitDice() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step of a list nothing takes is told at its place and the others play`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel.1", "addBonus")) to listOf("1 of 2d4", "2 of 3d4", "9 of 10d4")

        // When
        val actual = aHealingWordGrowingBy("[{ addDice: 1d4 }, { addBonus: 2 }, { addTargets: 1 }]").let { read ->
            val healing = read.gives?.gift as? Automatic.Healing
            read.notPlayed to ABOVE.map { "${read.gives?.targetsAbove(it)?.count} of ${healing?.diceAbove(it).words}" }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice of another die than the damage's are told and the spell plays without them`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel.0", "addDice")) to listOf("4d4", "5d4", "12d4")

        // When
        val actual = anAcidArrowGrowingBy("[{ addDice: 1d6 }, { addDice: 1d4 }]").let { it.notPlayed to it.hitDice() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a healing that only its first damage would grow does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast", "upcast"), NotPlayedYet("upcast.perSlotLevel", "addDice")) to null

        // When
        val actual = aHealingWordGrowingBy("{ addDice: { dice: 2d4, part: 0 } }").let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip gains a beam and dice together at each tier`() {
        // Given
        val expected = listOf("1 of 1d10", "2 of 2d10", "3 of 3d10", "4 of 4d10")

        // When
        val actual = aSpellWith(
            "level: 0, duration: instantaneous, cantrip: { perTier: [{ addTargets: 1 }, { addDice: 1d10 }] }, " +
                "activation: { cost: [action], $ONE_FOE, projectiles: 1, $A_SPELL_ATTACK }",
        ).let { read -> CantripTier.entries.map { "${read.spell?.beamsAt(it)} of ${read.attack?.damageAt(it).words}" } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark's dice grow for each higher slot`() {
        // Given
        val expected = listOf("1d6", "2d6", "9d6") to emptyList<NotPlayedYet>()

        // When
        val actual = aMarkGrowingBy("{ addDice: 1d6 }").let { read ->
            ABOVE.map { (read.gives?.gift as? Automatic.Mark)?.diceAbove(it).words } to read.notPlayed
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark that moves grows for each higher slot as one that does not`() {
        // Given
        val expected = Triple(true, listOf("1d6", "2d6", "9d6"), emptyList<NotPlayedYet>())

        // When
        val actual = aMarkGrowingBy("{ addDice: 1d6 }", ", lasting: { cost: [bonusAction], remark: true, $THE_MARKING }")
            .let { read ->
                val mark = read.gives?.gift as? Automatic.Mark
                Triple(mark?.moves, ABOVE.map { mark?.diceAbove(it).words }, read.notPlayed)
            }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to one damage of a list are told on a favor, which lists none`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel", "addDice")) to listOf("1d4", "1d4", "1d4")

        // When
        val actual = aFavorGrowingBy("{ addDice: { dice: 1d4, part: 0 } }").let { it.notPlayed to it.favorDice() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a favor's dice grow for each higher slot`() {
        // Given
        val expected = listOf("1d4", "2d4", "9d4") to emptyList<NotPlayedYet>()

        // When
        val actual = aFavorGrowingBy("{ addDice: 1d4 }").let { it.favorDice() to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe more takes a form for each higher slot`() {
        // Given
        val expected = listOf(1, 2, 9) to emptyList<NotPlayedYet>()

        // When
        val actual = aSpellWith(
            "level: 1, duration: $A_MINUTE_HELD, ${upcastBy("{ addTargets: 1 }")}, activation: { cost: [action, slot], $ONE_FOE, " +
                "resolution: { $A_WISDOM_SAVE, willing: true, damage: [], onFail: [{ kind: polymorph, duration: $A_MINUTE_HELD, " +
                "forms: { types: [beast], maxCr: target }, keep: [type], untilNoTempHp: true }] } }",
        ).let { read -> ABOVE.map { read.save?.targetsAbove(it)?.count } to read.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a list of no steps is refused`() {
        // Given
        val expected = listOf("0.upcast.perSlotLevel")

        // When
        val actual = toldOfASpellWith("$LEVEL_ONE, upcast: { perSlotLevel: [] }").map { it.substringBefore(":") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to one damage must name which`() {
        // Given
        val expected = listOf("0.upcast.perSlotLevel.addDice.part")

        // When
        val actual = toldOfASpellWith("$LEVEL_ONE, upcast: { perSlotLevel: { addDice: { dice: 1d4 } } }").map { it.substringBefore(":") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `targets added in two steps add up`() {
        // Given
        val expected = listOf(1, 4, 25)

        // When
        val actual = aMindSpikeGrowingBy("[{ addTargets: 1 }, { addTargets: 2 }]").let { read -> ABOVE.map { read.save?.targetsAbove(it)?.count } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to a cantrip's first damage grow it at each tier`() {
        // Given
        val expected = listOf("1d10", "2d10", "3d10", "4d10")

        // When
        val actual = aSpellWith(
            "level: 0, duration: instantaneous, cantrip: { perTier: { addDice: { dice: 1d10, part: 0 } } }, activation: { cost: [action], $ONE_FOE, $A_SPELL_ATTACK }",
        ).let { read -> CantripTier.entries.map { read.attack?.damageAt(it).words } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell a higher slot adds to only in what its hit leaves is offered from one`() {
        // Given
        val expected = listOf(true, listOf("4d4", "4d4", "4d4"), listOf("2d6", "3d6", "10d6"))

        // When
        val actual = anAcidArrowGrowingBy("{ addDice: 1d6 }", later = "2d6").let { listOf(it.spell?.upcasts, it.hitDice(), it.laterDice()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a range doubled twice is doubled once and the second doubling told`() {
        // Given
        val expected = listOf(30, 60, 120, 240) to listOf(NotPlayedYet("cantrip.perTier.1", "doubleRange"))

        // When
        val actual = aSpellWith(
            "level: 0, duration: instantaneous, cantrip: { perTier: [{ doubleRange: true }, { doubleRange: true }] }, " +
                "activation: { cost: [action], targeting: { creatures: 1, range: 30, side: ally }, resolution: { kind: automatic, effects: [{ kind: stabilize }] } }",
        ).let { read -> CantripTier.entries.map { read.spell?.rangeAt(it) } to read.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice a cantrip adds to what its hit leaves are told, its hit growing`() {
        // Given
        val expected = listOf(NotPlayedYet("cantrip.perTier", "addDice")) to listOf("1d8", "2d8", "3d8", "4d8")

        // When
        val actual = aLingeringCantripGrowingBy("{ addDice: 1d8 }").let { read -> read.notPlayed to CantripTier.entries.map { read.attack?.damageAt(it).words } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice a cantrip adds to its hit alone leave nothing told of what the hit leaves`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf("1d8", "2d8", "3d8", "4d8")

        // When
        val actual = aLingeringCantripGrowingBy("{ addDice: { dice: 1d8, part: 0 } }")
            .let { read -> read.notPlayed to CantripTier.entries.map { read.attack?.damageAt(it).words } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to a save's first damage grow it`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf("2d8", "3d8", "10d8")

        // When
        val actual = aMindSpikeGrowingBy("{ addDice: { dice: 1d8, part: 0 } }").let { it.notPlayed to it.failedDice() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice of another die than what a cantrip's hit leaves are not told of it`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = aLingeringCantripGrowingBy("{ addDice: 1d8 }", later = "1d6").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beams added in two steps add up at each tier`() {
        // Given
        val expected = listOf(1, 4, 7, 10)

        // When
        val actual = aSpellWith(
            "level: 0, duration: instantaneous, cantrip: { perTier: [{ addTargets: 1 }, { addTargets: 2 }] }, " +
                "activation: { cost: [action], $ONE_FOE, projectiles: 1, $A_SPELL_ATTACK }",
        ).let { read -> CantripTier.entries.map { read.spell?.beamsAt(it) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to one damage of a list are told on a mark, which lists none`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel", "addDice")) to listOf("1d6", "1d6", "1d6")

        // When
        val actual = aMarkGrowingBy("{ addDice: { dice: 1d6, part: 0 } }").let { read ->
            read.notPlayed to ABOVE.map { (read.gives?.gift as? Automatic.Mark)?.diceAbove(it).words }
        }

        // Then
        assertEquals(expected, actual)
    }
}
