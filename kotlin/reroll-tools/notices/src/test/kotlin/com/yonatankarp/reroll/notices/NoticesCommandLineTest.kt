package com.yonatankarp.reroll.notices

import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// What the notices' command line writes, checks and refuses.
class NoticesCommandLineTest {
    @Test
    fun `with no argument it writes the notices into the repository`() {
        // Given
        val repository = aRepositoryWithASharedLicence()
        val told = StringBuilder()
        val expected = Triple(0, noticesOf("a-shared-licence.md"), "notices: 2 licence texts\n")

        // When
        val code = NoticesCommandLine(repository, told, StringBuilder()).run(emptyList())
        val actual = Triple(code, repository.resolve("THIRD_PARTY_NOTICES.md").readText(), told.toString())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the check passes notices as written and with windows line ends and fails a stale file`() {
        // Given
        val repository = aRepositoryWithASharedLicence()
        val notices = repository.resolve("THIRD_PARTY_NOTICES.md")
        val written = noticesOf("a-shared-licence.md")
        val expected = listOf(0, 0, 1)

        // When
        val actual = listOf(written, written.replace("\n", "\r\n"), "$written\nAn edit by hand\n").map {
            notices.writeText(it)
            NoticesCommandLine(repository, StringBuilder(), StringBuilder()).run(listOf("--check"))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unknown argument is told how it is used and exits 2`() {
        // Given
        val repository = aRepositoryWithASharedLicence()
        val told = StringBuilder()
        val expected = 2 to "Usage: notices [--check]\n"

        // When
        val code = NoticesCommandLine(repository, StringBuilder(), told).run(listOf("--write"))
        val actual = code to told.toString()

        // Then
        assertEquals(expected, actual)
    }
}
