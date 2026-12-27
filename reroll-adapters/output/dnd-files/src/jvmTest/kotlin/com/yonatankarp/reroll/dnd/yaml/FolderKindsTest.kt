package com.yonatankarp.reroll.dnd.yaml

import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertEquals

// Each content folder read holds one kind of entry, whose ids carry it, as the content reader checks them.
class FolderKindsTest {
    @Test
    fun `each folder read holds the kind its entries' ids carry`() {
        // Given
        val expected = mapOf(
            "classes" to "class",
            "subclasses" to "subclass",
            "species" to "species",
            "backgrounds" to "background",
            "feats" to "feat",
            "features" to "feature",
            "spells" to "spell",
            "equipment" to "item",
            "monsters" to "monster",
            "pregens" to "pregen",
            "conditions" to "condition",
            "companions" to "companion",
            "dungeon-features" to "dungeon-feature",
            "environmental-effects" to "environmental-effect",
            "diseases" to "disease",
            "supernatural-gifts" to "supernatural-gift",
        )

        // When
        val actual = DndFiles.folderKinds

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every entry the SRD ships in a folder read carries that folder's kind`() {
        // Given
        val folders = DndFiles.folderKinds.keys.filter { SRD52.resolve(it).exists() }
        val expected = folders.associateWith { setOf(DndFiles.folderKinds.getValue(it)) }

        // When
        val actual = folders.associateWith { folder -> shippedIds(folder).map { it.kind }.toSet() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry whose id carries another kind than its folder's is refused`() {
        // Given
        val expected = listOf("id \"a:spell/x\" must start with \"a:${DndFiles.folderKinds.getValue("conditions")}/\"")

        // When
        val actual = toldOf("conditions/c.yaml", "{ id: 'a:spell/x', name: X, source: Here, text: X. }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no folder read is a folder of a kind not read`() {
        // Given
        val expected = emptySet<String>()

        // When
        val actual = DndFiles.folderKinds.keys intersect UNPLAYED_KINDS.keys

        // Then
        assertEquals(expected, actual)
    }
}
