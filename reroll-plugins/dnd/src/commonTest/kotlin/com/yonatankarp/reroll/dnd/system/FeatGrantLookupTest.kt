package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import kotlin.test.Test
import kotlin.test.assertEquals

// Rules with no classes or species, only the soldier's background, whose Savage Attacker feat grants the feature of
// the same name: the one way a character can hold that feature here.

private val SOLDIERS_RULES: Rulebook = when (
    val result = Rulebook.of(listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, items = emptyMap(), everyBackground = listOf(SOLDIER))
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

class FeatGrantLookupTest {
    @Test
    fun `the rules find the feature a background's feat grants`() {
        // Given
        val expected = SAVAGE_ATTACKER.grant

        // When
        val actual = SOLDIERS_RULES.feature(requireNotNull(SAVAGE_ATTACKER.grant).id)

        // Then
        assertEquals(expected, actual)
    }
}
