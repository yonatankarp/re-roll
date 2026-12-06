package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.story.fixtures.ALERT
import com.yonatankarp.reroll.story.fixtures.ASLEEP
import com.yonatankarp.reroll.story.fixtures.CLEAR
import com.yonatankarp.reroll.story.fixtures.RAIN
import com.yonatankarp.reroll.story.fixtures.SALT
import com.yonatankarp.reroll.story.fixtures.SPICE
import com.yonatankarp.reroll.story.fixtures.STORM
import com.yonatankarp.reroll.story.fixtures.caravan
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.theCargo
import com.yonatankarp.reroll.story.fixtures.theGuard
import com.yonatankarp.reroll.story.fixtures.theWeather
import com.yonatankarp.reroll.story.fixtures.worldDice
import kotlin.test.Test
import kotlin.test.assertEquals

private val AT_THE_GATE = StoryFrame.EnterScene(sceneId("gate"))

class OpeningTest {
    // The caravan lists the weather, the guard and the cargo. The world dice are rolled once for each in that order,
    // below 6, 6 and 5, the sums of their weights. What the options rolled do runs from the cargo back to the
    // weather, and the caravan comes to the gate only after all three. The storm writes its goto first, and its
    // frame holds it last.
    @Test
    fun `a run opens with what each variant rolled and then enters the start scene`() {
        // Given
        val caravan = caravan()
        val dice = worldDice("wind")
        val expectedRolls = listOf(Dice.Roll(6, 4), Dice.Roll(6, 5), Dice.Roll(5, 2))
        val expected = listOf(frameOf(SALT), frameOf(ALERT), frameOf(STORM), AT_THE_GATE)

        // When
        val actual = caravan.opening(dice)
        val actualRolls = dice.rolls

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRolls, actualRolls)
    }

    // The same caravan from two other seeds: other rolls, another world.
    @Test
    fun `another seed opens on another world`() {
        // Given
        val caravan = caravan()
        val dice = listOf("gate", "mirage").associateWith(::worldDice)
        val expected = mapOf(
            "gate" to listOf(frameOf(SPICE), frameOf(ASLEEP), frameOf(CLEAR), AT_THE_GATE),
            "mirage" to listOf(frameOf(SALT), frameOf(ASLEEP), frameOf(RAIN), AT_THE_GATE),
        )
        val expectedRolls = mapOf(
            "gate" to listOf(Dice.Roll(6, 0), Dice.Roll(6, 3), Dice.Roll(5, 4)),
            "mirage" to listOf(Dice.Roll(6, 2), Dice.Roll(6, 1), Dice.Roll(5, 3)),
        )

        // When
        val actual = dice.mapValues { (_, world) -> caravan.opening(world) }
        val actualRolls = dice.mapValues { (_, world) -> world.rolls }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRolls, actualRolls)
    }

    // The caravan with its cargo listed first, then the weather, then the guard: the cargo is rolled for first, below
    // 5, and what it does runs last of the three.
    @Test
    fun `the variants are rolled for in the order the adventure lists them`() {
        // Given
        val caravan = caravan(variants = listOf(theCargo(), theWeather(), theGuard()))
        val dice = worldDice("oasis")
        val expectedRolls = listOf(Dice.Roll(5, 3), Dice.Roll(6, 3), Dice.Roll(6, 5))
        val expected = listOf(frameOf(ALERT), frameOf(RAIN), frameOf(SALT), AT_THE_GATE)

        // When
        val actual = caravan.opening(dice)
        val actualRolls = dice.rolls

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRolls, actualRolls)
    }

    @Test
    fun `an adventure whose world never differs only enters its start scene and rolls nothing`() {
        // Given
        val caravan = caravan(variants = emptyList())
        val dice = worldDice("oasis")
        val expectedRolls = emptyList<Dice.Roll>()
        val expected = listOf(AT_THE_GATE)

        // When
        val actual = caravan.opening(dice)
        val actualRolls = dice.rolls

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRolls, actualRolls)
    }

    // With the caller's list the cargo would be rolled for first and the guard never.
    @Test
    fun `an adventure keeps its variants when the callers list changes`() {
        // Given
        val variants = mutableListOf(theWeather(), theGuard(), theCargo())
        val caravan = caravan(variants)
        val dice = worldDice("wind")
        val expectedRolls = listOf(Dice.Roll(6, 4), Dice.Roll(6, 5), Dice.Roll(5, 2))
        val expected = listOf(frameOf(SALT), frameOf(ALERT), frameOf(STORM), AT_THE_GATE)

        // When
        variants.reverse()
        variants.removeAt(1)
        val actual = caravan.opening(dice)
        val actualRolls = dice.rolls

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRolls, actualRolls)
    }
}
