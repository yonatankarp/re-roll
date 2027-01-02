package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.rulebook.goblinAmbushRulebook
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature only a feat grants, the Alert feat's Alert, is found among those a character can hold.

private val ALERT = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/alert")))

class FeatGrantFoundTest {
    @Test
    fun `the rules find a feature a feat grants`() {
        // Given
        val expected = ALERT

        // When
        val actual = goblinAmbushRulebook.feature(ALERT)?.id

        // Then
        assertEquals(expected, actual)
    }
}
