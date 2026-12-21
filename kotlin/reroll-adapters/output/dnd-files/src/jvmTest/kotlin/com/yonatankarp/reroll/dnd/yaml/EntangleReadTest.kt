package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A save in a cube round a point in range, its ground Difficult Terrain while its caster concentrates, whose failure
// leaves a condition the creature breaks free of with a check: what Entangle needs. A cube round a point without its
// ground, ground of another size or kind, an escape of another kind, and a zone beside any other area are told.

private const val THE_CUBE = "targeting: { area: { shape: cube, radius: 20 }, range: 90, side: enemy }"

private const val HELD = "{ kind: applyCondition, condition: restrained, duration: { concentration: true, minutes: 1 }, escape: { ability: str, skill: athletics } }"

private const val THE_ZONE = "{ kind: zone, zone: area, radius: 10, duration: { concentration: true, minutes: 1 } }"

private const val THE_GROUND = "area: { terrain: ground }"

/** Plants: a Strength save in [targeting] whose failure is [onFail], the activation's [ground] beside. */
private fun plants(targeting: String = THE_CUBE, onFail: String = "$HELD, $THE_ZONE", ground: String = THE_GROUND) = aSpellWith(
    "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], $targeting, " +
        "resolution: { kind: save, ability: str, dc: { add: [{ kind: spellSaveDc }] }, onFail: [$onFail], onSuccess: [] }" +
        (if (ground.isEmpty()) "" else ", $ground") + " }",
)

/** What is told of the spell read beside its school and components, and whether it plays. */
private fun SpellEntry.toldAndPlayed(): Pair<List<NotPlayedYet>, Boolean> = notPlayed.drop(2) to (spell != null)

class EntangleReadTest {
    @Test
    fun `a cube of rough ground round a point holds those who fail until they break free with athletics`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(
            Spell.Resolution.Save(
                Ability.Strength,
                Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Restrained), breaksFree = Skill.Athletics),
                Spell.Resolution.Save.RoughCube(20),
            ).let { listOf(it.ability, it.onFail, it.area) },
            listOf(90, 1),
        )

        // When
        val actual = plants().let { read ->
            val save = read.spell?.resolves as? Spell.Resolution.Save
            read.notPlayed.drop(2) to listOf(listOf(save?.ability, save?.onFail, save?.area), listOf(read.spell?.range, read.spell?.concentration))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zone of another size than the cube is told and the spell does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "zone")) to false

        // When
        val actual = plants(onFail = "$HELD, { kind: zone, zone: area, radius: 5, duration: { concentration: true, minutes: 1 } }").toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube round a point with no ground of the activation's is told at its zone`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "zone")) to false

        // When
        val actual = plants(ground = "").toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube round a point with no zone is told at its targeting`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting", "targeting")) to false

        // When
        val actual = plants(onFail = HELD).toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ground of ice is told at its terrain`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.area.terrain", "ice")) to false

        // When
        val actual = plants(ground = "area: { terrain: ice }").toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ground that also acts on those in it is told at what it does`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.area.enters", "enters")) to false

        // When
        val actual = plants(ground = "area: { terrain: ground, enters: true }").toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an escape against a dc of its own is told at its dc`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0.escape.dc", "dc")) to false

        // When
        val actual = plants(
            onFail = "{ kind: applyCondition, condition: restrained, duration: { concentration: true, minutes: 1 }, " +
                "escape: { ability: str, skill: athletics, dc: 15 } }, $THE_ZONE",
        ).toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an escape with a skill of another ability is told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0.escape", "escape")) to false

        // When
        val actual = plants(
            onFail = "{ kind: applyCondition, condition: restrained, duration: { concentration: true, minutes: 1 }, " +
                "escape: { ability: dex, skill: athletics } }, $THE_ZONE",
        ).toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an escape beside a save again at each turn's end is told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0", "applyCondition")) to false

        // When
        val actual = plants(
            onFail = "{ kind: applyCondition, condition: restrained, duration: { concentration: true, minutes: 1 }, repeatSave: true, " +
                "escape: { ability: str, skill: athletics } }, $THE_ZONE",
        ).toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube of a side the grid cannot lay out in whole squares is told at its radius`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting.area.radius", "radius")) to false

        // When
        val actual = plants(targeting = "targeting: { area: { shape: cube, radius: 22 }, range: 90, side: enemy }").toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zone of another kind is told at its kind`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.1.zone", "fog")) to false

        // When
        val actual = plants(onFail = "$HELD, { kind: zone, zone: fog, radius: 10, duration: { concentration: true, minutes: 1 } }").toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zone lasting minutes whatever its caster does is told at its duration`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.1.duration", "duration")) to false

        // When
        val actual = plants(onFail = "$HELD, { kind: zone, zone: area, radius: 10, duration: { minutes: 1 } }").toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zone beside a sphere is told at the zone`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "zone")) to false

        // When
        val actual = plants(targeting = "targeting: { area: { shape: sphere, radius: 20 }, range: 90, side: enemy, choice: true }", ground = "")
            .toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ground beside a damaging save is told at the area`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.area", "area")) to false

        // When
        val actual = aSpellCast(
            "cost: [action, slot], targeting: { area: { shape: sphere, radius: 20 }, range: 90, side: enemy, choice: true }, " +
                "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d6 }, type: fire }] }, " +
                THE_GROUND,
        ).toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube round a point at a damaging save is told at its targeting`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting", "targeting")) to false

        // When
        val actual = aSpellCast(
            "cost: [action, slot], $THE_CUBE, " +
                "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d6 }, type: fire }] }",
        ).toldAndPlayed()

        // Then
        assertEquals(expected, actual)
    }
}
