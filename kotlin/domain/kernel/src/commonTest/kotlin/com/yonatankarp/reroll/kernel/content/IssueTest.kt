package com.yonatankarp.reroll.kernel.content

import kotlin.test.Test
import kotlin.test.assertEquals

class IssueTest {
    // The output of the TypeScript formatIssue (engine/kernel/issues.ts) for each row, captured by oracle-2b.ts. It
    // prints an empty file name as no file at all, and a blank one as it stands.
    @Test
    fun `prints the plugin then the file if any then the message`() {
        // Given
        val rows = listOf(
            Issue("p", "f.yaml", "m") to "[p] f.yaml: m",
            Issue("p", null, "m") to "[p] m",
            Issue("p", "", "m") to "[p] m",
            Issue("p", " ", "m") to "[p]  : m",
        )
        val expected = rows.map { it.second }

        // When
        val actual = rows.map { it.first.toString() }

        // Then
        assertEquals(expected, actual)
    }
}
