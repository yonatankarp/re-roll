package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.Together
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// Foes a save strikes kept together: `within` on a targeting of creatures keeps the rest near the first, as Chain
// Lightning's bolts; `withinEachOther` keeps every two that near each other, as Cause Fear's upcast; `creatures` on a
// cube of the caster's choice caps the foes chosen in it, as Slow's six.

private const val A_DEX_SAVE = "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, " +
    "damage: [{ amount: { dice: 10d8 }, type: lightning }], onSuccessDamage: half }"

private const val CHAINED = "targeting: { creatures: 4, range: 150, side: enemy, within: 30 }"

private const val FRIGHTENS = "resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, damage: [], " +
    "onSuccessDamage: none, onFail: [{ kind: applyCondition, condition: frightened, duration: { concentration: true, minutes: 1 }, repeatSave: true }] }"

private const val SIX_IN_A_CUBE = "targeting: { area: { shape: cube, radius: 40 }, range: 120, side: enemy, choice: true, creatures: 6 }"

/** How the read spell's save keeps its foes, and how many it strikes from its own level up. */
private fun SpellEntry.kept(): Pair<Together?, List<Int>>? =
    (spell?.resolves as? Spell.Resolution.Save)?.let { save -> save.together to (0..2).map { save.targetsAbove(it).count } }

class SpellKeptTogetherReadTest {
    @Test
    fun `foes within so many feet of the first are kept near it, as many as written`() {
        // Given
        val expected = Together.NearTheFirst(30) to listOf(4, 4, 4)

        // When
        val actual = aSpellCast("cost: [action, slot], $CHAINED, $A_DEX_SAVE").kept()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher slot adds a foe kept near the first`() {
        // Given
        val expected = Together.NearTheFirst(30) to listOf(4, 5, 6)

        // When
        val actual = aSpellWith(
            "level: 6, duration: instantaneous, upcast: { perSlotLevel: { addTargets: 1 } }, activation: { cost: [action, slot], $CHAINED, $A_DEX_SAVE }",
        ).kept()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures of the caster's choice in a cube are capped at the count written`() {
        // Given
        val expected = Together.InACube(40) to listOf(6, 6, 6)

        // When
        val actual = aSpellCast("cost: [action, slot], $SIX_IN_A_CUBE, $A_DEX_SAVE").kept()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures chosen in a cube are reached within the spell's range`() {
        // Given
        val expected = 120

        // When
        val actual = aSpellCast("cost: [action, slot], $SIX_IN_A_CUBE, $A_DEX_SAVE").spell?.range

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `foes kept in a cube may be afflicted`() {
        // Given
        val expected = Together.InACube(40)

        // When
        val actual = aSpellWith(
            "level: 3, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], $SIX_IN_A_CUBE, " +
                "resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, " +
                "condition: restrained, duration: { concentration: true, minutes: 1 }, repeatSave: true }] } }",
        ).kept()?.first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a count on a cube not of the caster's choice is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting.creatures", "creatures")) to false

        // When
        val actual = aSpellCast(
            "cost: [action, slot], targeting: { area: { shape: cube, radius: 40 }, range: 120, side: enemy, creatures: 6 }, $A_DEX_SAVE",
        ).let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a count on a sphere is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting.creatures", "creatures")) to false

        // When
        val actual = aSpellCast(
            "cost: [action, slot], targeting: { area: { shape: sphere, radius: 20 }, range: 120, side: enemy, choice: true, creatures: 6 }, $A_DEX_SAVE",
        ).let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a count on a cube from the caster is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting.creatures", "creatures")) to false

        // When
        val actual = aSpellCast(
            "cost: [action, slot], targeting: { area: { shape: cube, radius: 15 }, range: self, side: enemy, creatures: 3 }, $A_DEX_SAVE",
        ).let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `allies kept near the first are told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting.within", "within")) to false

        // When
        val actual = aSpellWith(
            "level: 2, duration: { minutes: 480 }, activation: { cost: [action, slot], targeting: { creatures: 3, range: 30, side: ally, within: 30 }, " +
                "resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: maxHp, amount: { bonus: { base: 5 } } }, " +
                "duration: { minutes: 480 } }, { kind: heal, amount: { bonus: { base: 5 } } }] } }",
        ).let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack kept near the first is told by its targeting`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting", "targeting")) to false

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 150, side: enemy, within: 30 }, $A_SPELL_ATTACK")
            .let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gift at foes kept near the first is told by its targeting`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting", "targeting")) to false

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 60 }, activation: { cost: [bonusAction, slot], " +
                "targeting: { creatures: 2, range: 90, side: enemy, within: 30 }, resolution: { kind: automatic, damage: [], effects: [" +
                "{ kind: modifier, duration: { concentration: true, minutes: 60 }, modifier: { kind: hitDamage, dealtBy: caster, " +
                "damage: { amount: { dice: 1d6 }, type: force } } }] } }",
        ).let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's attack kept near the first is told, not refused`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.targeting.within", "within"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith(
            "actions: [${A_CLAW.replace("side: enemy }", "side: enemy, within: 10 }")}]",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `foes within so many feet of each other are kept so, a higher slot adding one`() {
        // Given
        val expected = Together.WithinEachOther(30) to listOf(1, 2, 3)

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 1 }, upcast: { perSlotLevel: { addTargets: 1 } }, activation: " +
                "{ cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy, withinEachOther: 30 }, $FRIGHTENS }",
        ).kept()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `allies kept within reach of each other are told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting.withinEachOther", "withinEachOther")) to false

        // When
        val actual = aSpellWith(
            "level: 2, duration: { minutes: 480 }, activation: { cost: [action, slot], targeting: { creatures: 3, range: 30, side: ally, withinEachOther: 30 }, " +
                "resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: maxHp, amount: { bonus: { base: 5 } } }, " +
                "duration: { minutes: 480 } }, { kind: heal, amount: { bonus: { base: 5 } } }] } }",
        ).let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `foes kept both near the first and near each other are told the second`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting.withinEachOther", "withinEachOther")) to false

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 4, range: 150, side: enemy, within: 30, withinEachOther: 30 }, $A_DEX_SAVE")
            .let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's attack kept within reach of each other is told, not refused`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.targeting.withinEachOther", "withinEachOther"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith(
            "actions: [${A_CLAW.replace("side: enemy }", "side: enemy, withinEachOther: 10 }")}]",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `foes kept within less than 5 feet of each other are refused`() {
        // Given
        val expected = listOf("0.activation.targeting.withinEachOther: must be at least 5")

        // When
        val actual = toldOfASpellWith(
            "level: 1, duration: instantaneous, activation: { cost: [action, slot], " +
                "targeting: { creatures: 2, range: 60, side: enemy, withinEachOther: 3 }, $A_DEX_SAVE }",
        )

        // Then
        assertEquals(expected, actual)
    }
}
