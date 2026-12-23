package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A save in a cube that starts at its caster, catching every creature in it, its damage halved on a success, and a
// push on a failure: what Thunderwave needs. Any other cube from the caster and a push of another kind are told.

private const val A_SAVE = "resolution: { kind: save, ability: con, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d8 }, type: thunder }]"

private const val A_CUBE = "targeting: { area: { shape: cube, radius: 15 }, range: self, side: enemy }"

/** A wave of thunder: a save in [targeting], halved on a success unless the [resolution] says more, pushing as [onFail] says. */
private fun aWave(targeting: String = A_CUBE, resolution: String = "onSuccessDamage: half", onFail: String = "") =
    aSpellCast("cost: [action, slot], $targeting, $A_SAVE, $resolution${if (onFail.isEmpty()) "" else ", onFail: [$onFail]"} }")

/** The spell read's save, when it plays. */
private fun SpellEntry.save(): Spell.Resolution.Save? = spell?.resolves as? Spell.Resolution.Save

/** What a failed save against the spell read leaves besides its damage, when it plays. */
private fun SpellEntry.rider(): Rider? = (save()?.onFail as? Spell.Resolution.Save.OnFail.Damages)?.rider

private const val PUSHED_AWAY = "{ kind: forcedMove, feet: 10, direction: away }"

class ThunderwaveReadTest {
    @Test
    fun `a cube from its caster catches every creature in it and reaches as far as its side`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to (Spell.Resolution.Save.Cube(15) to 15)

        // When
        val actual = aWave().let { it.notPlayed.drop(1) to (it.save()?.area to it.spell?.range) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube from its caster of the caster's choice is told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting", "area")) to null

        // When
        val actual = aWave(targeting = "targeting: { area: { shape: cube, radius: 15 }, range: self, side: enemy, choice: true }")
            .let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any other shape from its caster is told at its shape`() {
        // Given
        val rows = mapOf(
            "a cone" to ("cone" to listOf(NotPlayedYet("activation.targeting.area.shape", "cone"))),
            "a sphere" to ("sphere" to listOf(NotPlayedYet("activation.targeting.area.shape", "sphere"))),
        )
        val expected = rows.mapValues { (_, row) -> row.second to null }

        // When
        val actual = rows.eachRead { row ->
            aWave(targeting = "targeting: { area: { shape: ${row.first}, radius: 15 }, range: self, side: enemy }").let { it.notPlayed.drop(1) to it.spell }
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a cube from its caster for its own side is told at its side`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting.side", "ally")) to null

        // When
        val actual = aWave(targeting = "targeting: { area: { shape: cube, radius: 15 }, range: self, side: ally }").let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half on a success is read as halved and none as not`() {
        // Given
        val expected = listOf(true, false, false)

        // When
        val actual = listOf("onSuccessDamage: half", "onSuccessDamage: none", "onFail: []").map {
            (aWave(resolution = it).save()?.onFail as? Spell.Resolution.Save.OnFail.Damages)?.halved
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to a save's damage a slot add to it at each higher slot`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(18, 27, 36)

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 1d8 } }, activation: { cost: [action, slot], $A_CUBE, $A_SAVE, onSuccessDamage: half } }")
            .let { entry ->
                val damages = entry.save()?.onFail as? Spell.Resolution.Save.OnFail.Damages
                entry.notPlayed.drop(1) to (0..2).map { damages?.damageWith(it)?.amount?.doubledAverage(ACreature) }
            }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a push straight away on a failure plays`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Rider.PushedAway(10)

        // When
        val actual = aWave(onFail = PUSHED_AWAY).let { it.notPlayed.drop(1) to it.rider() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a push of creatures no larger than a size plays with that size`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Rider.PushedAway(20, Size.Huge)

        // When
        val actual = aWave(onFail = "{ kind: forcedMove, feet: 20, direction: away, maxSize: huge }").let { it.notPlayed.drop(2) to it.rider() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each push the rules do not play is told and the spell plays without it`() {
        // Given
        val rows = mapOf(
            "a pull is told at its direction" to (
                "{ kind: forcedMove, feet: 10, direction: toward }" to listOf(NotPlayedYet("activation.resolution.onFail.0.direction", "toward"))
                ),
            "a push limited by the caster's size is told" to (
                "{ kind: forcedMove, feet: 10, direction: away, largerBy: 1 }" to listOf(NotPlayedYet("activation.resolution.onFail.0.largerBy", "largerBy"))
                ),
            "a push from an object is told" to (
                "{ kind: forcedMove, feet: 10, direction: away, fromObject: true }" to listOf(NotPlayedYet("activation.resolution.onFail.0.fromObject", "fromObject"))
                ),
            "a push picked as an option is told" to (
                "{ kind: forcedMove, feet: 10, direction: away, option: Push }" to listOf(NotPlayedYet("activation.resolution.onFail.0.option", "option"))
                ),
        )
        val expected = rows.mapValues { (_, row) -> row.second to true }

        // When
        val actual = rows.eachRead { row -> aWave(onFail = row.first).let { it.notPlayed.drop(1) to (it.spell != null && it.rider() == null) } }

        // Then
        assertRows(expected, actual)
    }
}
