package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ToldTest {
    @Test
    fun `an entry of its folders kind cannot be told it is not`() {
        // Given
        val card = requireNotNull(ContentId.parse("p:card/x"))
        val expected = "An entry of its folder's kind belongs there"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Told.KindNotFolder(PluginId.of("p"), "plugins/rules/p/cards/a.yaml", card, ContentKind("card"))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
