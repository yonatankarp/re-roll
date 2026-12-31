package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.library.BookSections
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped goblin ambush, as the game is installed with it, draws its monsters' tokens by its own art index: the
// goblin warrior of the SRD and its own goblin chief, and no other monster of the run; and finds its battle maps'
// pictures in its own folder.
class LibraryWordsTokensTest {
    private fun wordsOfTheAmbush(): LibraryWords {
        val repository = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })
        val catalog = scanPlugins(Folders(repository), listOf("plugins"))
        val content = when (val selection = Selection.of(catalog.installed, PluginId.of("goblin-ambush"), listOf(InstalledDnd.definition))) {
            is Selection.Selected -> readContent(Folders(repository), catalog, selection, InstalledDnd.files, InstalledDnd.story)
            is Selection.Refused -> error("Refused: ${selection.findings}")
        }
        return when (content) {
            is Content.Read -> LibraryWords(content.library, content.tokens, content.portraits, content.roots.getValue(PluginId.of("goblin-ambush")), BookSections.under(Folders(repository), listOf("plugins")), content.classPictures, content.borrowingNone)
            is Content.Refused -> error("Refused: ${content.issues}")
        }
    }

    @Test
    fun `the ambush draws the goblin warrior and its chief by its own pictures, and the bugbear by none`() {
        // Given
        val words = wordsOfTheAmbush()
        val monsters = listOf("srd52:monster/goblin-warrior", "goblin-ambush:monster/chief", "srd52:monster/bugbear-warrior")
        val expected = listOf(
            "plugins/adventures/goblin-ambush/assets/goblin-warrior.webp",
            "plugins/adventures/goblin-ambush/assets/goblin-chief.webp",
            null,
        )

        // When
        val actual = monsters.map { words.token(requireNotNull(ContentId.parse(it)))?.path?.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ambush's road map, named as its battlemaps name it, is found under the ambush's own folder`() {
        // Given
        val expected = "plugins/adventures/goblin-ambush/assets/road-map.webp"

        // When
        val actual = wordsOfTheAmbush().picture("assets/road-map.webp")?.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture named above the ambush's folder is none, so nothing outside it is read`() {
        // Given
        val expected = null

        // When
        val actual = wordsOfTheAmbush().picture("../x.webp")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture named from the top of the storage is none, so a battlemap names only its own folder's`() {
        // Given
        val expected = null

        // When
        val actual = wordsOfTheAmbush().picture("/x.webp")

        // Then
        assertEquals(expected, actual)
    }
}
