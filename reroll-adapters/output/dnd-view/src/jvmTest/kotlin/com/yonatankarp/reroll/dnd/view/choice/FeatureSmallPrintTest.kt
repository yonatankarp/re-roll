package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature's small print on a turn's row: the feature's own text, its numbers being the row's columns. Hollis Brand's Second Wind, and Dara
// Wynn's Divine Spark at her fifth level.

private fun feature(name: String) = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/$name")))

class FeatureSmallPrintTest {
    @Test
    fun `extending what a feature left says it keeps it up for another turn`() {
        // Given
        val choice = TurnChoice.Extend(ActorId.PLAYER, feature("second-wind"), 0, "Second Wind")
        val expected = "Spend your Bonus Action to keep it up until the end of your next turn."

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `second wind is told by the features own text`() {
        // Given
        val choice = TurnChoice.UseFeature(ActorId.PLAYER, feature("second-wind"), 0, "Second Wind")
        val expected = textOf("srd52:feature/second-wind")

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine spark at a foe keeps only the features text behind the tap`() {
        // Given
        val radiant = TurnChoice.UseFeature(
            ActorId.PLAYER, feature("channel-divinity"), 1, "Divine Spark, Radiant",
            TurnChoice.UseFeature.Aim.At(ROADSIDE_GOBLIN_2, UNHURT_GOBLIN),
        )
        val expected = textOf("srd52:feature/channel-divinity")

        // When
        val actual = smallPrintOf(radiant, daraAtTheRoadside(level = 5))

        // Then
        assertEquals(expected, actual)
    }
}
