package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.feature.SKILLED
import kotlin.test.Test
import kotlin.test.assertEquals

// Who asks each of the origin choices on the sheet: the species, or an origin feat it took.
class OriginOwnersTest {
    @Test
    fun `a human's own choices are asked by the human and the skills of the feat it took by that feat`() {
        // Given
        val expected = mapOf("human-skills" to HUMAN.id, "human-feat" to HUMAN.id, "skilled-skills" to SKILLED.id.content)

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "species:${HUMAN.id}", rules = THE_RULES_WITH_EVERY_SPECIES).originOwners

        // Then
        assertEquals(expected, actual)
    }
}
