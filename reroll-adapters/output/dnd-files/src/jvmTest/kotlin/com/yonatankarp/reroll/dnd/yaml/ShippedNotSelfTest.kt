package com.yonatankarp.reroll.dnd.yaml

import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// What the shipped SRD says "another creature" of (#345): Bardic Inspiration, Divine Spark, Step of the Wind's carry
// and Warding Bond carry `notSelf: true`; Lay on Hands and Preserve Life, whose words allow the user, do not.

/** The raw lines of the entry [id] of the SRD's [file], from its `- id:` line to the next one. */
internal fun entryText(file: String, id: String): String {
    val lines = SRD52.resolve(file).readText().lines()
    val start = lines.indexOfFirst { it.trim().removePrefix("- id:").trim().trim('"', '\'') == id && it.startsWith("- id:") }
    require(start >= 0) { "No $id in $file" }
    val end = lines.drop(start + 1).indexOfFirst { it.startsWith("- id:") }.let { if (it < 0) lines.size else start + 1 + it }
    return lines.subList(start, end).joinToString("\n")
}

class ShippedNotSelfTest {
    @Test
    fun `entries printed for another creature carry notSelf`() {
        // Given
        val rows = listOf(
            "features/bard.yaml" to "srd52:feature/bardic-inspiration",
            "features/core.yaml" to "srd52:feature/channel-divinity",
            "features/monk.yaml" to "srd52:feature/heightened-focus",
            "spells/core.yaml" to "srd52:spell/warding-bond",
        )
        val expected = rows.map { true }

        // When
        val actual = rows.map { (file, id) -> "notSelf: true" in entryText(file, id) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `entries printed for any creature leave it out`() {
        // Given
        val rows = listOf("features/paladin.yaml" to "srd52:feature/lay-on-hands", "features/core.yaml" to "srd52:feature/preserve-life")
        val expected = rows.map { false }

        // When
        val actual = rows.map { (file, id) -> "notSelf" in entryText(file, id) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monk's carrying is not told for notSelf`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/heightened-focus").notPlayed.map { it.at }.filter { it.endsWith("notSelf") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bardic inspiration is not told for notSelf`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/bardic-inspiration").notPlayed.map { it.at }.filter { it.endsWith("notSelf") }

        // Then
        assertEquals(expected, actual)
    }
}
