package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.environment.Environment
import com.yonatankarp.reroll.dnd.environment.Exposure
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FILE = "environmental-effects/e.yaml"

private const val ID = "a:environmental-effect/e"

/** The environmental effect a:environmental-effect/e, with [keys] as written beside its name, source and text. */
private fun anEffect(keys: String = "") = "{ id: '$ID', name: E, source: Test, text: T${if (keys.isEmpty()) "" else ", $keys"} }"

private fun environmentOf(keys: String) = readOf<EnvironmentalEffectEntry>(FILE, ID, anEffect(keys))

// An environmental effect makes the saves its exposure asks; what the rules do not play of it is told.
class EnvironmentalEffectsTest {
    @Test
    fun `an exposure written with its ability and DC alone counts hours, with no step, grace or resistance`() {
        // Given
        val expected = Environment(Exposure(Exposure.Every.Hour, Ability.Constitution, Dc.of(10)))

        // When
        val actual = environmentOf("exposure: { ability: con, dc: 10 }").environment

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an exposure reads its minutes, its step, its grace, the damage resisted and its most Exhaustion`() {
        // Given
        val expected = Environment(
            Exposure(
                Exposure.Every.Minute, Ability.Strength, Dc.of(5), dcStep = 1, constitutionGrace = true,
                resisted = DamageType.Cold, mostExhaustion = 3,
            ),
        )

        // When
        val actual = environmentOf(
            "exposure: { every: minute, ability: str, dc: 5, dcStep: 1, graceCon: true, resist: cold, maxExhaustion: 3 }",
        ).environment

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect with no exposure asks no saves`() {
        // Given
        val expected = Environment(null)

        // When
        val actual = environmentOf("").environment

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a Swim Speed, armour and water do to the saves is told`() {
        // Given
        val expected = listOf(
            NotPlayedYet("exposure.swimSpeed", "swimSpeed"), NotPlayedYet("exposure.armor", "armor"),
            NotPlayedYet("exposure.water", "water"),
        )

        // When
        val actual = environmentOf("exposure: { ability: con, dc: 10, swimSpeed: true, armor: disadvantage, water: true }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the effect's check, weather, passives, fight, rest, ice and tables are told`() {
        // Given
        val expected = listOf(
            "check", "weather", "passives", "except", "fight", "rest", "breaks", "tables",
        ).map { NotPlayedYet(it, it) }

        // When
        val actual = environmentOf(
            "check: { ability: int }, weather: cold, passives: [{ kind: x }], except: [undead], fight: { difficult: true }, " +
                "rest: { restore: true }, breaks: { dice: 3d10, times: 10, into: 'a:environmental-effect/w' }, " +
                "tables: [{ die: 4, rows: [] }]",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect with its page, library and how much of it plays reads with nothing told`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = environmentOf("page: 12, library: ['b/0012'], automation: full, exposure: { ability: con, dc: 10 }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each thing written wrong in an exposure is told at its place`() {
        // Given
        val expected = listOf(
            "0.exposure.every: must be one of \"hour\", \"minute\"",
            "0.exposure.dc: must be at least 1",
            "0.exposure.dcStep: must be at least 1",
            "0.exposure.graceCon: not written in any way allowed here",
            "0.exposure.maxExhaustion: must be at most 6",
        )

        // When
        val actual = toldOf(
            FILE, anEffect("exposure: { every: day, ability: con, dc: 0, dcStep: 0, graceCon: false, maxExhaustion: 7 }"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an exposure names its ability`() {
        // Given
        val expected = listOf("0.exposure.ability: must be one of \"str\", \"dex\", \"con\", \"int\", \"wis\", \"cha\"")

        // When
        val actual = toldOf(FILE, anEffect("exposure: { dc: 10 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect names its source and carries its rules text`() {
        // Given
        val expected = listOf("0.source: missing, expected text", "0.text: missing, expected text")

        // When
        val actual = toldOf(FILE, "{ id: '$ID', name: E }")

        // Then
        assertEquals(expected, actual)
    }
}
