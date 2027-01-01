package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.offered
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// What a shipped pregen is offered as it goes up a level: every spell of its class's list it can cast, those the rules
// don't cast among them, those that act first.
class ShippedLevelOffersTest {
    @Test
    fun `the cleric pregen going up to level 2 is offered every first-level cleric spell it doesn't know`() {
        // Given
        val cleric = goblinAmbushRulebook.pregens.single { it.id.toString() == "srd52:pregen/cleric" }.build
        val expected = listOf(
            "bane", "command", "create-or-destroy-water", "detect-evil-and-good", "detect-magic", "detect-poison-and-disease",
            "inflict-wounds", "protection-from-evil-and-good", "sanctuary", "shield-of-faith", "purify-food-and-drink",
        ).map { "srd52:spell/$it" }

        // When
        val actual = cleric.offered(CharacterClass.Choice.Spells(1), cleric.levels.first().characterClass, Level.of(2), emptyMap())
            .map { pick ->
                when (pick) {
                    is Pick.LearnedSpell -> pick.spell.id.toString()
                    is Pick.Subclass, is Pick.Proficiency, is Pick.Expertise, is Pick.Mastery, is Pick.FightingStyle,
                    is Pick.Variant,
                    is Pick.Invocation, is Pick.GeneralFeat, is Pick.Increase,
                    -> pick.toString()
                }
            }

        // Then
        assertEquals(expected, actual)
    }
}
