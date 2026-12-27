package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

private const val NOT_SPDX = "licence: must be an SPDX licence expression such as GPL-3.0-or-later"

// The credit a manifest asks About to give, its attribution and an adventure's licence, is never a line of nothing.
class ManifestCreditTest {
    @Test
    fun `a blank attribution is told so for every kind of plugin`() {
        // Given
        val flaw = listOf("attribution: must not be blank")
        val world = tomeWith("kind", "kind: world").replace("system: d6@^1\n", "")
        val expected = listOf(TOME, TALE, world)
            .flatMap { manifest -> listOf("\"\"", "\"   \"").map { manifest + "attribution: $it\n" } }
            .associateWith { flaw }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a licence written with spaces around it is kept without them`() {
        // Given
        val expected = "MIT OR Apache-2.0"

        // When
        val actual = licenceOf(TALE + "licence: \"  $expected \"\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a licence another document defines is kept as its DocumentRef names it`() {
        // Given
        val expected = listOf("DocumentRef-spdx-tool-1.2:LicenseRef-MIT-Style-2", "(DocumentRef-a:LicenseRef-b OR MIT) AND LicenseRef-c")

        // When
        val actual = expected.map { licenceOf(TALE + "licence: \"$it\"\n") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a DocumentRef that names no LicenseRef is told so`() {
        // Given
        val expected = listOf("DocumentRef-x:MIT", "DocumentRef-x:", "DocumentRef-x:LicenseRef-")
            .associate { TALE + "licence: \"$it\"\n" to listOf(NOT_SPDX) }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a licence whose WITH names anything but one exception after an id is told so`() {
        // Given
        val expected = listOf("MIT WITH (X)", "MIT WITH A WITH B", "(MIT OR Apache-2.0) WITH X", "MIT WITH", "MIT WITH AND", "MIT WITH X+")
            .associate { TALE + "licence: \"$it\"\n" to listOf(NOT_SPDX) }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an exception is kept after an id in a group joined to others`() {
        // Given
        val expected = listOf("(Apache-2.0 WITH LLVM-exception) OR MIT", "GPL-2.0+ WITH Bison-exception-2.2 AND MIT")

        // When
        val actual = expected.map { licenceOf(TALE + "licence: \"$it\"\n") }

        // Then
        assertEquals(expected, actual)
    }
}
