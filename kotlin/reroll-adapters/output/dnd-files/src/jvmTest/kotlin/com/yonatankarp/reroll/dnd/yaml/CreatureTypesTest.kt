package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import kotlin.test.Test
import kotlin.test.assertEquals

// Every place a creature type is written, read or not, refuses a word that is none of the fourteen.
class CreatureTypesTest {
    private val notAType = Problem.NotOneOf(DndWords.creatureTypes)

    private fun flawsOf(entry: String, folder: String = "spells"): List<Flaw> =
        itemsOf("- $entry\n").flatMap { creatureTypeFlaws(it, folder) }

    // An entry writing [types] in every place that holds only creature types.
    private fun everywhere(types: String) =
        "{ id: x:spell/a, creatureType: ${types.substringBefore(',')}, creatureTypes: [$types], " +
            "activation: { targeting: { creatureTypes: [$types] }, area: { exceptTypes: [$types] }, " +
            "resolution: { effects: [{ kind: modifier, modifier: { attackers: [$types], with: { creatureType: " +
            "${types.substringBefore(',')} } } }, { kind: polymorph, forms: { types: [$types], except: [$types] } }] } } }"

    @Test
    fun `each of the fourteen creature types is read in every place that holds one`() {
        // Given
        val entry = everywhere(DndWords.creatureTypes.joinToString(", "))
        val expected = emptyList<Flaw>()

        // When
        val actual = flawsOf(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a misspelt creature type is refused in every place that holds one, at its place`() {
        // Given
        val entry = everywhere("undeed")
        val expected = listOf(
            "creatureType", "creatureTypes.0", "activation.targeting.creatureTypes.0", "activation.area.exceptTypes.0",
            "activation.resolution.effects.0.modifier.attackers.0", "activation.resolution.effects.0.modifier.with.creatureType",
            "activation.resolution.effects.1.forms.types.0", "activation.resolution.effects.1.forms.except.0",
        ).map { Flaw(it, notAType) }

        // When
        val actual = flawsOf(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry's own creature type is read in any case, and every other only in lowercase`() {
        // Given
        val entry = "{ id: x:spell/a, creatureType: Undead, activation: { targeting: { creatureTypes: [undead, Fiend] }, " +
            "resolution: { effects: [{ kind: modifier, modifier: { with: { creatureType: Fiend } } }] } } }"
        val expected = listOf(
            Flaw("activation.targeting.creatureTypes.1", notAType),
            Flaw("activation.resolution.effects.0.modifier.with.creatureType", notAType),
        )

        // When
        val actual = flawsOf(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a word that is not text where a creature type goes is refused`() {
        // Given
        val entry = "{ id: x:spell/a, activation: { targeting: { creatureTypes: [3] } } }"
        val expected = listOf(Flaw("activation.targeting.creatureTypes.0", notAType))

        // When
        val actual = flawsOf(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the creature types an environmental effect spares are refused when misspelt`() {
        // Given
        val entry = "{ id: x:environmental-effect/a, except: [fiend, feind], passives: [{ kind: resistance, except: [radiant] }] }"
        val expected = listOf(Flaw("except.1", notAType))

        // When
        val actual = flawsOf(entry, folder = "environmental-effects")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an except or types outside a shape change's forms or an environmental effect is no creature type`() {
        // Given
        val entry = "{ id: x:spell/a, except: [con], resolution: { damage: [{ amount: 1, type: fire, types: [fire, cold] }], " +
            "effects: [{ kind: modifier, modifier: { except: con } }] } }"
        val expected = emptyList<Flaw>()

        // When
        val actual = flawsOf(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save's edges and a hit's vs may name a people beside a creature type`() {
        // Given
        val entry = "{ id: x:spell/a, resolution: { edges: [{ creatureTypes: [elf, undead] }], vs: { creatureTypes: [elf] } } }"
        val expected = emptyList<Flaw>()

        // When
        val actual = flawsOf(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell targeting a misspelt creature type is refused with every creature type named`() {
        // Given
        val spell = "{ id: 'a:spell/x', name: X, school: evocation, classes: ['srd52:class/wizard'], castingTime: Action, " +
            "range: 60 feet, components: V, text: T, automation: full, level: 1, duration: instantaneous, activation: { " +
            "cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy, creatureTypes: [humanoid, humanod] } } }"
        val expected = listOf("0.activation.targeting.creatureTypes.1")

        // When
        val told = toldOf("spells/s.yaml", spell).filter { "must be one of" in it }

        // Then
        assertEquals(expected, told.map { it.substringBefore(":") })
        assertEquals(DndWords.creatureTypes.size, DndWords.creatureTypes.count { "\"$it\"" in told.single() })
    }

    @Test
    fun `a species of a misspelt creature type is refused`() {
        // Given
        val expected = listOf("0.creatureType")

        // When
        val actual = toldOf("species/s.yaml", "{ id: 'a:species/x', name: X, text: T, size: medium, speed: 30, creatureType: Humanod }")
            .filter { "must be one of" in it }.map { it.substringBefore(":") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species refused for its creature type is refused for the rest wrong with it too`() {
        // Given
        val expected = listOf("0.speed", "0.creatureType")

        // When
        val actual = toldOf("species/s.yaml", "{ id: 'a:species/x', name: X, text: T, size: medium, speed: fast, creatureType: Humanod }")
            .map { it.substringBefore(":") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block of a misspelt creature type is refused for it once`() {
        // Given
        val expected = listOf("0.creatureType")

        // When
        val actual = toldOfAMonsterWith(creatureType = "Beest").filter { "must be one of" in it }.map { it.substringBefore(":") }

        // Then
        assertEquals(expected, actual)
    }
}
