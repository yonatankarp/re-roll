package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD 5.2 as it ships, with a skills folder, which a run leaves unread, holding [items].
private fun aRunWithSkills(items: String): Content.Read<*, *, *, *, *> {
    val storage = aShelf()
    storage.resolve("plugins/rules/srd52/skills").createDirectories().resolve("s.yaml").writeText(items)
    return when (val read = storage.content()) {
        is Content.Read -> read
        is Content.Refused -> error("Refused: ${read.issues}")
    }
}

private fun id(text: String) = requireNotNull(ContentId.parse(text))

// A run never plays a skill's entry, but what the run links of its books names the headings a skill's entry does, so
// the run reads them from the files of a folder it leaves unread, as written, and nothing else of them.
class UnreadHeadingsTest {
    @Test
    fun `each entry of a folder the run leaves unread gives its headings by id, in the order written`() {
        // Given
        val content = aRunWithSkills(
            "- { id: 'srd52:skill/athletics', name: Athletics, library: ['b/0028-skills#athletics', 'b/0001-x'] }\n" +
                "- { id: 'srd52:skill/stealth', name: Stealth }\n",
        )
        val expected = mapOf(
            id("srd52:skill/athletics") to listOf("b/0028-skills#athletics", "b/0001-x"),
            id("srd52:skill/stealth") to emptyList(),
        )

        // When
        val actual = content.headingsIn("skills")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id written again keeps the headings it was first written with`() {
        // Given
        val content = aRunWithSkills(
            "- { id: 'srd52:skill/athletics', name: Athletics, library: ['b/0028-skills#athletics'] }\n" +
                "- { id: 'srd52:skill/athletics', name: Athletics, library: ['b/0009-again'] }\n",
        )
        val expected = mapOf(id("srd52:skill/athletics") to listOf("b/0028-skills#athletics"))

        // When
        val actual = content.headingsIn("skills")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder the run reads, or one no plugin holds, gives no headings`() {
        // Given
        val content = aRunWithSkills("- { id: 'srd52:skill/athletics', name: Athletics, library: ['b/0028-skills'] }\n")
        val expected = listOf(emptyMap<ContentId, List<String>>(), emptyMap())

        // When
        val actual = listOf(content.headingsIn("monsters"), content.headingsIn("lookups"))

        // Then
        assertEquals(expected, actual)
    }
}
