package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// How a spell is cast, whom it reaches and how far, as the rules play it, and each other way told and not played.
class SpellCastTest {
    @Test
    fun `a spell cast with the bonus action takes it`() {
        // Given
        val expected = Spell.CastingTime.BonusAction

        // When
        val actual = aSpellCast("cost: [bonusAction, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }").spell?.castingTime

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction to being hit by an attack roll plays as one`() {
        // Given
        val expected = Spell.CastingTime.Reaction

        // When
        val actual = aSpellCast("cost: [reaction, slot], trigger: { hitByAttack: true }, targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 5 } } }, duration: { until: yourNextTurnStart } }] }").spell?.castingTime

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each way of casting, reaching and targeting the rules do not play is told`() {
        // Given
        val rows = mapOf(
            "a reaction with no trigger is told at its cost" to ("cost: [reaction, slot], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 5 } } }, duration: { until: yourNextTurnStart } }] }" to (listOf(NotPlayedYet("activation.cost", "reaction")) to null)),
            "a reaction to anything else is told at its trigger" to ("cost: [reaction, slot], trigger: { struck: true }, targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 5 } } }, duration: { until: yourNextTurnStart } }] }" to (listOf(NotPlayedYet("activation.trigger.struck", "struck")) to null)),
            "a trigger of a spell cast with its action is told" to ("cost: [action, slot], trigger: { hitByAttack: true }, targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 5 } } }, duration: { until: yourNextTurnStart } }] }" to (listOf(NotPlayedYet("activation.trigger", "trigger")) to null)),
            "a spell taking two parts of the turn is told at its cost" to ("cost: [action, bonusAction, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.cost", "cost")) to null)),
            "a spell taking no part of the turn is told at its cost" to ("cost: [slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.cost", "cost")) to null)),
            "gold spent on a spell is told" to ("cost: [action, slot, { gold: 100 }], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.cost.2.gold", "gold")) to null)),
            "a levelled spell that spends no slot is told" to ("cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.cost", "slot")) to null)),
            "a range of the caster itself is told" to ("cost: [action, slot], targeting: { creatures: 1, range: self, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.targeting.range", "self")) to null)),
            "a range closer than a touch is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 4, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.targeting.range", "range")) to null)),
            "a range of part of a foot is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 30.5, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.targeting.range", "range")) to null)),
            "creatures of any side are told" to ("cost: [action, slot], targeting: { creatures: 1, range: 60, side: any }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.targeting.side", "any")) to null)),
            "a limit on the creatures picked is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy, creatureTypes: [undead] }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.targeting.creatureTypes", "creatureTypes")) to null)),
            "a spell attack at several creatures is told at its targeting" to ("cost: [action, slot], targeting: { creatures: 2, range: 60, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.targeting", "targeting")) to null)),
            "a spell attack at an ally is told at its targeting" to ("cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.targeting", "targeting")) to null)),
            "any other key of an activation is told" to ("cost: [action, slot], outOfCombat: true, targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.outOfCombat", "outOfCombat")) to null)),
            "a sphere of every creature but those its caster cannot see is told" to ("cost: [action, slot], targeting: { area: { shape: sphere, radius: 10 }, range: 60, side: enemy, seen: true }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }" to (listOf(NotPlayedYet("activation.targeting.seen", "seen")) to null)),
            "an area for its caster's own side is told" to ("cost: [action, slot], targeting: { area: { shape: sphere, radius: 10 }, range: 60, side: ally, choice: true }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }" to (listOf(NotPlayedYet("activation.targeting.side", "ally")) to null)),
            "a limit on the creatures an area catches is told" to ("cost: [action, slot], targeting: { area: { shape: sphere, radius: 10 }, range: 60, side: enemy, choice: true, creatureTypes: [undead] }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }" to (listOf(NotPlayedYet("activation.targeting.creatureTypes", "creatureTypes")) to null)),
            "a line round a point away from its caster is told" to ("cost: [action, slot], targeting: { area: { shape: line, radius: 100 }, range: 60, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }" to (listOf(NotPlayedYet("activation.targeting.area.shape", "line")) to null)),
            "an emanation from its caster is told" to ("cost: [action, slot], targeting: { area: { shape: emanation, radius: 10 }, range: self, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }" to (listOf(NotPlayedYet("activation.targeting.area.shape", "emanation")) to null)),
            "a cone of the caster's choice round a point away from its caster is told" to ("cost: [action, slot], targeting: { area: { shape: cone, radius: 15 }, range: 60, side: enemy, choice: true }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }" to (listOf(NotPlayedYet("activation.targeting.area.shape", "cone")) to null)),
            "a sphere smaller than a touch is told at its radius" to ("cost: [action, slot], targeting: { area: { shape: sphere, radius: 2.5 }, range: 60, side: enemy, choice: true }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }" to (listOf(NotPlayedYet("activation.targeting.area.radius", "radius")) to null)),
            "a spell attack in an area is told at its targeting" to ("cost: [action, slot], targeting: { area: { shape: sphere, radius: 10 }, range: 60, side: enemy, choice: true }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.targeting", "targeting")) to null)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aSpellCast(row.first).let { it.notPlayed to it.spell } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a cantrip that spends a slot is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.cost", "slot")) to null

        // When
        val actual = aSpellWith("level: 0, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a touch reaches five feet`() {
        // Given
        val expected = 5

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: touch, side: ally }, resolution: { kind: automatic, effects: [{ kind: cure, conditions: [poisoned] }] }").spell?.range

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell on its caster alone reaches five feet`() {
        // Given
        val expected = 5

        // When
        val actual = aSpellCast("cost: [reaction, slot], trigger: { hitByAttack: true }, targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 5 } } }, duration: { until: yourNextTurnStart } }] }").spell?.range

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack at a touch plays, a melee spell attack reaching five feet`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to 5

        // When
        val actual = aSpellCast(
            "cost: [action, slot], targeting: { creatures: 1, range: touch, side: enemy }, " +
                "resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }",
        ).let { it.notPlayed to it.spell?.range }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts of a spell attack are its beams, each its own attack roll`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to 3

        // When
        val actual = aSpellCast("cost: [action, slot], projectiles: 3, targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }").let { it.notPlayed to it.spell?.beamsAt(CantripTier.BelowFive) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere not of its caster's choice catches every creature in it`() {
        // Given
        val expected = Spell.Resolution.Save.Sphere(10, chosen = false)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { area: { shape: sphere, radius: 10 }, range: 60, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }").spell?.let { seen(it).resolves[2] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped fireball plays as a sphere of every creature, nothing beyond its words told`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Spell.Resolution.Save.Sphere(20, chosen = false)

        // When
        val actual = shipped<SpellEntry>("srd52:spell/fireball").let { entry -> entry.notPlayed.drop(2) to entry.spell?.let { seen(it).resolves[2] } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped circle of death needs its pearl's 500 gp worth, consuming none`() {
        // Given
        val expected = Spell.Material(Coins.of(50_000))

        // When
        val actual = shipped<SpellEntry>("srd52:spell/circle-of-death").spell?.material

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped sleep keeps to the foes of its caster's choice`() {
        // Given
        val expected = Spell.Resolution.Save.Sphere(5, chosen = true)

        // When
        val actual = shipped<SpellEntry>("srd52:spell/sleep").spell?.let { seen(it).resolves[2] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere of the foes its caster chooses catches them all`() {
        // Given
        val expected = Spell.Resolution.Save.Sphere(10, chosen = true)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { area: { shape: sphere, radius: 10 }, range: 60, side: enemy, choice: true }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }").spell?.let { seen(it).resolves[2] }

        // Then
        assertEquals(expected, actual)
    }
}
