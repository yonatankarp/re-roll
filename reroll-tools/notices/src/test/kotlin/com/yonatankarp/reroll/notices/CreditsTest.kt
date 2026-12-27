package com.yonatankarp.reroll.notices

import java.nio.file.Files
import kotlin.io.path.createDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The credits files a repository holds, and what each lists.
class CreditsTest {
    @Test
    fun `a folder linked to from the plugins is followed for its credits`() {
        // Given
        val elsewhere = Files.createTempDirectory("elsewhere").also { it.resolve("credits.json").writeText("[]\n") }
        val repository = aRepository {
            folder.resolve("plugins/adventures").createDirectories()
            folder.resolve("plugins/adventures/linked").createSymbolicLinkPointingTo(elsewhere)
        }
        val expected = listOf("plugins/adventures/linked/credits.json")

        // When
        val actual = creditFiles(repository)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changes that are null are none and changes that are not text are refused`() {
        // Given
        val repository = aRepository {
            file("plugins/a/credits.json", """[{"file":"a.ogg","title":"A","author":"B","source":"C","licence":"CC0-1.0","changes":null}]""")
            file("plugins/b/credits.json", """[{"file":"b.ogg","title":"A","author":"B","source":"C","licence":"CC0-1.0","changes":3}]""")
        }
        val expected = listOf("", "plugins/b/credits.json lists a credit whose changes are not text")

        // When
        val actual = listOf("plugins/a/credits.json", "plugins/b/credits.json").map { file ->
            runCatching { creditsIn(repository, file).single().changes }.getOrElse { it.message }
        }

        // Then
        assertEquals(expected, actual)
    }
}
