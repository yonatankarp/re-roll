package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** The headings each entry below is given, an anchor among them, in the order written. */
private val HEADINGS = listOf("b/0001-x#y", "b/0002-z")
private const val WRITTEN = "library: ['b/0001-x#y', 'b/0002-z']"

/** The first entry the SRD 5.2 ships in each of these folders, as `<folder>/<file>` and its id. */
private val SHIPPED = listOf(
    "backgrounds/core.yaml" to "srd52:background/soldier",
    "classes/barbarian.yaml" to "srd52:class/barbarian",
    "companions/core.yaml" to "srd52:companion/draconic-spirit",
    "diseases/core.yaml" to "srd52:disease/cackle-fever",
    "equipment/core.yaml" to "srd52:item/potion-of-healing",
    "feats/general.yaml" to "srd52:feat/ability-score-improvement",
    "features/barbarian.yaml" to "srd52:feature/rage",
    "monsters/core.yaml" to "srd52:monster/goblin-warrior",
    "pregens/core.yaml" to "srd52:pregen/fighter",
    "species/core.yaml" to "srd52:species/human",
    "subclasses/barbarian.yaml" to "srd52:subclass/path-of-the-berserker",
)

// The SRD's entry [id] in [file] given the headings: after its id, in the flow or the block style its file writes it.
private fun withHeadings(file: String, id: String): Map<ContentId, List<String>> {
    val storage = aShelf()
    val path = storage.resolve("plugins/rules/srd52/$file")
    val line = Regex("""(?m)^(\s*-?\s*)id: "?${Regex.escape(id)}"?(,?)$""")
    val text = path.readText()
    val match = requireNotNull(line.find(text)) { "No $id in $file" }
    val indent = " ".repeat(match.groupValues[1].length)
    val given = if (match.groupValues[2] == ",") "${match.value} $WRITTEN," else "${match.value}\n$indent$WRITTEN"
    path.writeText(text.replaceRange(match.range, given))
    val content = when (val read = storage.content()) {
        is Content.Read -> read
        is Content.Refused -> error("Refused: ${read.issues}")
    }
    val entry = requireNotNull(content.library.entry(requireNotNull(ContentId.parse(id)))) { "No entry $id" }
    return mapOf(entry.id to entry.library)
}

// Every kind of entry an adventure's run reads keeps the library headings its file writes, in that order, so the game
// can open the book where each is printed (spells and conditions are pinned in EntryLibraryTest).
class EveryKindKeepsLibraryTest {
    @Test
    fun `every kind the SRD ships keeps the headings its entry names`() {
        // Given
        val expected = SHIPPED.associate { (_, id) -> requireNotNull(ContentId.parse(id)) to HEADINGS }

        // When
        val actual = SHIPPED.map { (file, id) -> withHeadings(file, id) }.reduce(Map<ContentId, List<String>>::plus)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dungeon feature, an environmental effect and a supernatural gift keep the headings they name`() {
        // Given
        val expected = listOf(HEADINGS, HEADINGS, HEADINGS)

        // When
        val actual = listOf(
            readOf<DungeonFeatureEntry>("dungeon-features/f.yaml", "a:dungeon-feature/f", "{ id: 'a:dungeon-feature/f', name: F, source: Test, text: T, $WRITTEN }").library,
            readOf<EnvironmentalEffectEntry>("environmental-effects/e.yaml", "a:environmental-effect/e", "{ id: 'a:environmental-effect/e', name: E, source: Test, text: T, $WRITTEN }").library,
            readOf<SupernaturalGiftEntry>("supernatural-gifts/g.yaml", "a:supernatural-gift/g", "{ id: 'a:supernatural-gift/g', name: G, source: Test, text: T, $WRITTEN }").library,
        )

        // Then
        assertEquals(expected, actual)
    }
}
