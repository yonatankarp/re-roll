package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

// The table of a shipped d6 adventure is handed the content of its run: the entries that play, by precedence and id,
// and each foe's menace, which d6 reads and does not play, told at its place.
class ShippedContentTest {
    private fun handedOpening(adventure: String): D6Tables {
        val tables = D6Tables()
        d6Adventures(repository, PACKS, tables = tables).open(PluginId.of(adventure))
        return tables
    }

    @Test
    fun `the goblin ambush's table is handed its own foe first then the base's and the override's by id`() {
        // Given
        val expected = listOf(
            "goblin-ambush:foe/chief", "d6-base:foe/ghost", "d6-base:foe/goblin", "d6-override:trick/nasty-fighting",
        )

        // When
        val actual = handedOpening("goblin-ambush").contents.single().entries.map { "${it.id}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the haunted house's table is handed the base's entries by id`() {
        // Given
        val expected = listOf("d6-base:foe/ghost", "d6-base:foe/goblin", "d6-base:trick/dirty-fighting")

        // When
        val actual = handedOpening("haunted-house").contents.single().entries.map { "${it.id}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each foe's menace is told as not played yet in the order the plugins load`() {
        // Given
        val expected = listOf(
            menace("d6-base", "kotlin/testing/d6/rules/d6-base/foes/common.yaml", "0.menace"),
            menace("d6-base", "kotlin/testing/d6/rules/d6-base/foes/common.yaml", "1.menace"),
            menace("goblin-ambush", "kotlin/testing/d6/adventures/goblin-ambush/foes/local.yaml", "0.menace"),
        )

        // When
        val actual = handedOpening("goblin-ambush").contents.single().notPlayed

        // Then
        assertEquals(expected, actual)
    }

    private fun menace(plugin: String, file: String, at: String) = Content.NotPlayed(PluginId.of(plugin), file, at, "menace")
}
