package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ShownFightTest {
    @Test
    fun `the clerics roadside fight is told line by line until she goes down`() {
        // Given
        val expected = THE_CLERICS_ROADSIDE_TOLD

        // When
        val actual = shown(ShownFight.RoadsideAsTheCleric).lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighters roadside fight on story tells each vex and each goblin defeated`() {
        // Given
        val expected = THE_FIGHTERS_ROADSIDE_ON_STORY_TOLD

        // When
        val actual = shown(ShownFight.RoadsideAsTheFighterOnStory).lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clerics rearguard win ends on the chief defeated and the treasure found`() {
        // Given
        val expected = listOf(
            "Goblin Chief is defeated.",
            "The fight is over.",
            "Found: 30 gp, Potion of Healing, Ring of Protection, Scale Mail.",
        )

        // When
        val actual = shown(ShownFight.RearguardAsTheCleric).lines.takeLast(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter putting on the scale mail found is told last`() {
        // Given
        val expected = "Hollis Brand changes gear."

        // When
        val actual = shown(ShownFight.RearguardAsTheFighterOnHard).lines.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric has no sheet until she is chosen and then her own`() {
        // Given
        val expected = listOf(
            emptyList(),
            listOf(
                Sheet(
                    ActorId.PLAYER, "Dara Wynn", "Human Cleric 1 · Acolyte · Level 1, 0 XP",
                    listOf(Sheet.Row("HP", "10/10"), Sheet.Row("AC", "16")), emptyList(),
                ),
            ),
        )

        // When
        val actual = shown(ShownFight.RoadsideAsTheCleric).sheets.take(2).map { it.atAGlance() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric gone down is dying on her sheet`() {
        // Given
        val expected = listOf(
            Sheet(
                ActorId.PLAYER, "Dara Wynn", "Human Cleric 1 · Acolyte · Level 1, 0 XP",
                listOf(Sheet.Row("HP", "0/10"), Sheet.Row("AC", "16")), listOf("dying"),
            ),
        )

        // When
        val actual = shown(ShownFight.RoadsideAsTheCleric).sheets.last().atAGlance()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the scale mail found has its armour class on his sheet`() {
        // Given
        val expected = listOf(
            Sheet(
                ActorId.PLAYER, "Hollis Brand", "Human Fighter 1 · Soldier · Level 1, 0 XP",
                listOf(Sheet.Row("HP", "3/12"), Sheet.Row("AC", "18")), emptyList(),
            ),
        )

        // When
        val actual = shown(ShownFight.RearguardAsTheFighterOnHard).sheets.last().atAGlance()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric gone down is not dead`() {
        // Given
        val fight = ShownFight.RoadsideAsTheCleric

        // When
        val actual = shown(fight).diedAtTheEnd

        // Then
        assertFalse(actual)
    }
}
