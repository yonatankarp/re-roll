package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity.Harmful
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity.Roll
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A sensitivity to light (`lightSensitive`), on a stat block or a feature: the light that harms the creature and the
// rolls it has Disadvantage on there play; the damage it takes there is told, and the rest plays without it.
class LightSensitiveReadTest {
    @Test
    fun `a stat block's sunlight sensitivity plays on its attack rolls and checks and tells nothing`() {
        // Given
        val expected = LightSensitivity(Harmful.Sunlight, setOf(Roll.Attacks, Roll.Checks)) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("passives: [{ kind: lightSensitive, light: sunlight, disadvantage: [attacks, checks], damage: [] }]")
        val actual = read.monster.lightSensitivity to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's sensitivity to bright light keeps its saves`() {
        // Given
        val expected = LightSensitivity(Harmful.Bright, setOf(Roll.Saves))

        // When
        val actual = aMonsterWith("passives: [{ kind: lightSensitive, light: bright, disadvantage: [saves] }]").monster.lightSensitivity

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the damage sunlight deals a stat block is told, burns it, and its disadvantage still plays`() {
        // Given
        val expected = LightSensitivity(Harmful.Sunlight, setOf(Roll.Attacks), burns = true) to
            listOf(NotPlayedYet("passives.0.damage", "damage"))

        // When
        val read = aMonsterWith(
            "passives: [{ kind: lightSensitive, light: sunlight, disadvantage: [attacks], " +
                "damage: [{ amount: { dice: 1d4 }, type: radiant }] }]",
        )
        val actual = read.monster.lightSensitivity to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with no sensitivity to light has none`() {
        // Given
        val expected: LightSensitivity? = null

        // When
        val actual = aMonsterWith().monster.lightSensitivity

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light the rules do not know is refused`() {
        // Given
        val expected = listOf("0.passives.0.light: must be one of \"sunlight\", \"bright\"")

        // When
        val actual = toldOfAMonsterWith("passives: [{ kind: lightSensitive, light: moonlight, disadvantage: [attacks] }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's sunlight sensitivity plays on its character's rolls`() {
        // Given
        val expected = listOf<Passive>(Passive.LightSensitive(LightSensitivity(Harmful.Sunlight, setOf(Roll.Attacks, Roll.Checks))))

        // When
        val actual = aFeatureWithPassives("{ kind: lightSensitive, light: sunlight, disadvantage: [attacks, checks] }").passives

        // Then
        assertEquals(expected, actual)
    }
}
