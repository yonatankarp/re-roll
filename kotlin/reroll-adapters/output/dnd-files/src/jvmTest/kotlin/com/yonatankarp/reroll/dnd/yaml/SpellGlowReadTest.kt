package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell whose one effect is a zone of light, dim light or darkness, aimed at its caster or at an area round a point,
// sheds it from its caster: Light, Flame Blade's light and Darkness as the SRD writes them. A zone of another
// kind, a piece of one the rules do not play, and one aimed otherwise are told.

/** A level 2 spell held for a minute, aimed by [targeting], whose one effect is [zone]. */
private fun aShadeCast(zone: String, targeting: String = "targeting: { self: true }") = aSpellWith(
    "level: 2, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], $targeting, resolution: { kind: automatic, effects: [$zone] } }",
)

private const val A_HELD_DARKNESS = "{ kind: zone, zone: darkness, radius: 15, duration: { concentration: true, minutes: 1 } }"

/** What it gives its caster, if it plays as a light or a darkness it sheds. */
private fun SpellEntry.shed(): Pair<Spell.Side, Automatic.Gift>? =
    (spell?.resolves as? Automatic.Gives)?.let { it.side to it.gift }

class SpellGlowReadTest {
    @Test
    fun `each shipped light and darkness its caster sheds plays`() {
        // Given
        val rows = mapOf(
            "light shines 20 feet bright and 20 dim, going with its caster until the fight ends" to
                ("srd52:spell/light" to (Spell.Side.Itself to Automatic.Glows(Glow.Shining(20, 20), follows = true, lingers = false))),
            "flame blade sheds its light 10 feet bright and 10 dim, going with its caster, held with concentration" to
                ("srd52:spell/flame-blade" to (Spell.Side.Itself to Automatic.Glows(Glow.Shining(10, 10), follows = true, lingers = true))),
            "darkness spreads 15 feet round where it is, held with concentration" to
                ("srd52:spell/darkness" to (Spell.Side.Itself to Automatic.Glows(Glow.Darkness(15), follows = false, lingers = true))),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> shipped<SpellEntry>(row.first).shed() }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a zone of dim light sheds dim light alone for its radius`() {
        // Given
        val expected = Spell.Side.Itself to Automatic.Glows(Glow.Shining(0, 10), follows = false, lingers = true)

        // When
        val actual = aShadeCast("{ kind: zone, zone: dim, radius: 10, duration: { concentration: true, minutes: 1 } }").shed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a darkness spread round a point is told nothing beside its components`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = aShadeCast(A_HELD_DARKNESS, "targeting: { area: { shape: sphere, radius: 15 }, range: 60, side: enemy }").notPlayed.drop(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each light or darkness the rules do not play is told where it is written`() {
        // Given
        val rows = mapOf(
            "a zone of another kind is told whole" to
                (
                    "{ kind: zone, zone: area, radius: 10, duration: { concentration: true, minutes: 1 } }" to "targeting: { self: true }" to
                        listOf(NotPlayedYet("activation.resolution.effects.0", "zone"))
                    ),
            "sunlight is told whole" to
                (
                    "{ kind: zone, zone: sunlight, radius: 60, dim: 60, duration: { concentration: true, minutes: 1 } }" to "targeting: { self: true }" to
                        listOf(NotPlayedYet("activation.resolution.effects.0", "zone"))
                    ),
            "dim feet past a darkness are told" to
                (
                    "{ kind: zone, zone: darkness, radius: 15, dim: 5, duration: { concentration: true, minutes: 1 } }" to "targeting: { self: true }" to
                        listOf(NotPlayedYet("activation.resolution.effects.0.dim", "dim"))
                    ),
            "a bare light is told" to
                (
                    "{ kind: zone, zone: light, radius: 20, bare: true, duration: { concentration: true, minutes: 1 } }" to "targeting: { self: true }" to
                        listOf(NotPlayedYet("activation.resolution.effects.0.bare", "bare"))
                    ),
            "a light in parts is told" to
                (
                    "{ kind: zone, zone: light, radius: 10, part: 0, duration: { concentration: true, minutes: 1 } }" to "targeting: { self: true }" to
                        listOf(NotPlayedYet("activation.resolution.effects.0.part", "part"))
                    ),
            "a light that lasts no time is told at its duration" to
                (
                    "{ kind: zone, zone: light, radius: 20, duration: instantaneous }" to "targeting: { self: true }" to
                        listOf(NotPlayedYet("activation.resolution.effects.0.duration", "duration"))
                    ),
            "a darkness aimed at creatures is told at its targeting" to
                (A_HELD_DARKNESS to "targeting: { creatures: 1, range: 60, side: enemy }" to listOf(NotPlayedYet("activation.targeting", "targeting"))),
            "a darkness round a point that follows its caster is told at its targeting" to
                (
                    "{ kind: zone, zone: darkness, radius: 15, follows: true, duration: { concentration: true, minutes: 1 } }" to
                        "targeting: { area: { shape: sphere, radius: 15 }, range: 60, side: enemy }" to listOf(NotPlayedYet("activation.targeting", "targeting"))
                    ),
        )
        val expected = rows.mapValues { (_, row) -> row.second to null }

        // When
        val actual = rows.eachRead { row -> aShadeCast(row.first.first, row.first.second).let { it.notPlayed.drop(1) to it.shed() } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a light held with concentration on a spell that is not is told at the spell's duration`() {
        // Given
        val expected = listOf(NotPlayedYet("duration", "duration")) to null

        // When
        val actual = aSpellWith(
            "level: 2, duration: instantaneous, activation: { cost: [action, slot], targeting: { self: true }, resolution: { kind: automatic, effects: [$A_HELD_DARKNESS] } }",
        ).let { it.notPlayed.drop(1) to it.shed() }

        // Then
        assertEquals(expected, actual)
    }
}
