package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block the rules cannot hold is refused, each thing wrong with it told at its place; one that prints no creature
// type is not, as the rules study it without one.
class MonsterFlawsTest {
    @Test
    fun `a stat block with no hit points is refused`() {
        // Given
        val expected = listOf("0.hp: must be at least 1")

        // When
        val actual = toldOf("monsters/m.yaml", aStatBlock().replace("hp: 10", "hp: 0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ability score above 30 is refused`() {
        // Given
        val expected = listOf("0.abilities.dex: must be at most 30")

        // When
        val actual = toldOf("monsters/m.yaml", aStatBlock().replace("dex: 14", "dex: 31"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature type is read in any case`() {
        // Given
        val expected = Monster.CreatureType.Fey

        // When
        val actual = aMonsterWith(creatureType = "Fey").monster?.creatureType

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature type the rules do not know is refused`() {
        // Given
        val expected = listOf(
            "0.creatureType: must be one of \"aberration\", \"beast\", \"celestial\", \"construct\", " +
                "\"dragon\", \"elemental\", \"fey\", \"fiend\", \"giant\", \"humanoid\", \"monstrosity\", \"ooze\", \"plant\", \"undead\"",
        )

        // When
        val actual = toldOfAMonsterWith(creatureType = "dinosaur")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block that prints no creature type is read without one`() {
        // Given
        val expected = true to null

        // When
        val monster = readOf<MonsterEntry>("monsters/m.yaml", "a:monster/x", aStatBlock().replace(", creatureType: beast", "")).monster
        val actual = (monster != null) to monster?.creatureType

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block that prints no creature type is told nothing of it`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOf("monsters/m.yaml", aStatBlock().replace(", creatureType: beast", ""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack of no attacks is refused`() {
        // Given
        val expected = listOf("0.multiattack: must be at least 1")

        // When
        val actual = toldOfAMonsterWith("multiattack: 0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack reaching less than 5 feet is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.targeting: must be at least 5")

        // When
        val actual = toldOfAMonsterWith("actions: [${A_CLAW.replace("range: 5", "range: 4")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack dealing no damage is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.resolution.damage: must list at least 1 item")

        // When
        val actual = toldOfAMonsterWith("actions: [${anAttack(activation = clawResolvedBy("{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [] }"))}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action with an empty name is refused`() {
        // Given
        val expected = listOf("0.actions.0.name: must be at least 1 character long")

        // When
        val actual = toldOfAMonsterWith("actions: [${A_CLAW.replace("name: Claw", "name: ''")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action named by a space alone plays`() {
        // Given
        val expected = 1

        // When
        val actual = aMonsterWith("actions: [${A_CLAW.replace("name: Claw", "name: ' '")}]").monster?.stats()?.actions?.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key no stat block knows is refused`() {
        // Given
        val expected = listOf("0: unknown key \"lair\"")

        // When
        val actual = toldOfAMonsterWith("lair: true")

        // Then
        assertEquals(expected, actual)
    }
}
