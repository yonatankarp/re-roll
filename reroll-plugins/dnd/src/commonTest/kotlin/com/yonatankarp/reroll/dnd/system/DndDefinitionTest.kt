package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlin.test.Test
import kotlin.test.assertEquals

// What the rules say they are, apart from how they play.

class DndDefinitionTest {
    @Test
    fun `the rules go by their id and version`() {
        // Given
        val expected = "dnd5.5e 1.0.0"

        // When
        val actual = "${THE_RULES.definition.id} ${THE_RULES.definition.version}"

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check succeeds or fails`() {
        // Given
        val expected = listOf(SUCCESS, FAILURE)

        // When
        val actual = THE_RULES.definition.outcomes.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player chooses the difficulty, then how hit points go up, as a game starts`() {
        // Given
        val expected = listOf(DIFFICULTY, SystemSetting.Id("levelUpHp"))

        // When
        val actual = THE_RULES.definition.settings.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the difficulty is story, normal or hard`() {
        // Given
        val chosen = listOf("story", "normal", "hard").map(Option::Id)
        val expected = chosen

        // When
        val actual = chosen.map { THE_RULES.definition.settings.single { it.id == DIFFICULTY }.resolve(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each content folder the rules read holds the kind its entries ids carry`() {
        // Given
        val expected = mapOf(
            "classes" to "class",
            "subclasses" to "subclass",
            "species" to "species",
            "backgrounds" to "background",
            "feats" to "feat",
            "features" to "feature",
            "spells" to "spell",
            "equipment" to "item",
            "monsters" to "monster",
            "pregens" to "pregen",
            "conditions" to "condition",
            "companions" to "companion",
            "dungeon-features" to "dungeon-feature",
            "environmental-effects" to "environmental-effect",
            "diseases" to "disease",
            "supernatural-gifts" to "supernatural-gift",
        )

        // When
        val actual = THE_RULES.definition.contentKinds.mapValues { (_, kind) -> kind.idPrefix }

        // Then
        assertEquals(expected, actual)
    }
}
