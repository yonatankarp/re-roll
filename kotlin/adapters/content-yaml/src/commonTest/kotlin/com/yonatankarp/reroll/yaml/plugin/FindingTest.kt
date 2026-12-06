package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A finding says something is wrong, so one that says nothing is wrong cannot be made.
class FindingTest {
    private val file = "plugins/rules/tome/plugin.yaml"

    @Test
    fun `a finding of nothing wrong cannot be made`() {
        // Given
        val expected = listOf(
            "A manifest whose id is its folder's name is of its folder",
            "A manifest of its folder's kind belongs there",
            "A value of the shape expected is of the right shape",
            "A copy is in a folder of its own",
        )

        // When
        val actual = listOf(
            { Catalog.Finding.IdNotFolder("tome", file, PluginId.of("tome")) },
            { Catalog.Finding.KindNotFolder("tome", file, Kind.Rules, KindFolder.Rules) },
            { Problem.WrongShape(Shape.Text, Shape.Text) },
            { Catalog.Finding.InstalledTwice("tome", file, "plugins/rules/tome") },
        ).map { assertFailsWith<IllegalArgumentException> { it() }.message }

        // Then
        assertEquals(expected, actual)
    }
}
