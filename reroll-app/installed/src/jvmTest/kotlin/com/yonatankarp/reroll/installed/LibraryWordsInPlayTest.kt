package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.dnd.view.words.InPlay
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

// How much of the shipped SRD's general feats the rules play, as a level's feat pick tells it: Ability Score
// Improvement grants no feature and is nothing but its two increases, which play in full; Grappler raises Strength or
// Dexterity in full beside a feature its file marks as partly played.
class LibraryWordsInPlayTest {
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
    fun `ability score improvement is in play, as its increases play in full`() {
        // Given
        val abilityScoreImprovement = requireNotNull(ContentId.parse("srd52:feat/ability-score-improvement"))
        val expected = InPlay.Full

        // When
        val actual = wordsOfTheAmbush().inPlay(abilityScoreImprovement)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappler is partly in play, as its feature is though its increase plays in full`() {
        // Given
        val grappler = requireNotNull(ContentId.parse("srd52:feat/grappler"))
        val expected = InPlay.Partly

        // When
        val actual = wordsOfTheAmbush().inPlay(grappler)

        // Then
        assertEquals(expected, actual)
    }
}
