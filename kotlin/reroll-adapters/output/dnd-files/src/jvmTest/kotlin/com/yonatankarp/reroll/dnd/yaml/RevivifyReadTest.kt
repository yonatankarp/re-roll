package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell that brings back the dead: `dead: true` with `diedWithinRounds` plays for allies that died that few rounds
// ago in the fight, given a flat number of Hit Points, as Revivify's 1. Any other way of reaching the dead is told.

private const val A_DEAD_SPELL = "id: 'a:spell/x', name: X, school: necromancy, classes: ['srd52:class/cleric'], " +
    "castingTime: Action, range: Touch, text: T, automation: full, level: 3, duration: instantaneous, " +
    "components: 'V, S, M (a diamond worth 300+ GP, which the spell consumes)', material: { costGp: 300, consumedGp: 300 }"

private const val REVIVAL = "resolution: { kind: automatic, effects: [{ kind: heal, amount: { bonus: { base: 1 } } }] }"

/** The spell a:spell/x aimed as [targeting] says, giving what [resolution] says, with [more] keys after its activation. */
private fun aDeadSpell(targeting: String, resolution: String = REVIVAL, more: String = ""): SpellEntry = readOf(
    "spells/s.yaml", "a:spell/x",
    "{ $A_DEAD_SPELL, activation: { cost: [action, slot], targeting: { creatures: 1, range: touch, $targeting }, $resolution }$more }",
)

private val Spell.gift: Automatic.Gift? get() = (resolves as? Automatic.Gives)?.gift

class RevivifyReadTest {
    @Test
    fun `shipped revivify plays, returning an ally dead fewer than ten rounds with 1 Hit Point for a diamond consumed`() {
        // Given
        val expected = Automatic.Revival(1, 10) to Spell.Material(Coins.of(30_000), Coins.of(30_000))

        // When
        val spell = checkNotNull(shipped<SpellEntry>("srd52:spell/revivify").spell)
        val actual = spell.gift to spell.material

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dead reached for hours after their death are told and the spell does not play`() {
        // Given
        val expected = true to null

        // When
        val actual = aDeadSpell("side: ally, dead: true, diedWithin: 1, diedWithinRounds: 10")
            .let { entry -> entry.notPlayed.any { it.piece == "dead" } to entry.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dead with no rounds written, or of the foes' side, are told`() {
        // Given
        val expected = listOf(null, null)

        // When
        val actual = listOf("side: ally, dead: true", "side: enemy, dead: true, diedWithinRounds: 10").map { aDeadSpell(it).spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flat number of Hit Points for the living is told`() {
        // Given
        val expected = true to null

        // When
        val actual = aDeadSpell("side: ally").let { entry -> entry.notPlayed.any { it.piece == "effects" } to entry.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing of dice for the dead is told`() {
        // Given
        val dice = "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] }"
        val expected = true to null

        // When
        val actual = aDeadSpell("side: ally, dead: true, diedWithinRounds: 10", dice, ", upcast: { perSlotLevel: { addDice: 2d8 } }")
            .let { entry -> entry.notPlayed.any { it.piece == "dead" } to entry.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cause of death other than old age is refused`() {
        // Given
        val keys = "{ $A_DEAD_SPELL, activation: { cost: [action, slot], targeting: { creatures: 1, range: touch, side: ally, " +
            "dead: true, diedWithinRounds: 10, notDiedOf: [youth] }, $REVIVAL } }"

        // When
        val actual = toldOf("spells/s.yaml", keys).single()

        // Then
        assertEquals(true, actual.contains("notDiedOf") && actual.contains("oldAge"), actual)
    }

    @Test
    fun `the other shipped spells for the dead stay told`() {
        // Given
        val ids = listOf("raise-dead", "resurrection", "true-resurrection", "reincarnate", "gentle-repose")

        // When
        val actual = ids.associateWith { shipped<SpellEntry>("srd52:spell/$it").spell }

        // Then
        assertEquals(ids.associateWith { null }, actual)
    }
}
