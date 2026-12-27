package com.yonatankarp.reroll.notices

import java.nio.file.Files
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The licence texts a folder carries.
class LicenceTextsTest {
    @Test
    fun `a text is trimmed of a byte order mark at its end and keeps a file separator there`() {
        // Given
        val folder = Files.createTempDirectory("licences").also {
            it.resolve("COPYING").writeText("Licence﻿\n")
            it.resolve("LICENSE").writeText("Licence\u001C\n")
        }
        val expected = listOf("Licence", "Licence\u001C")

        // When
        val actual = licenceTexts(folder)

        // Then
        assertEquals(expected, actual)
    }
}
