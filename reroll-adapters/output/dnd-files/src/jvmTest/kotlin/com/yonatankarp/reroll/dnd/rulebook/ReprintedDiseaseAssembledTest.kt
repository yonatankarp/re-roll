package com.yonatankarp.reroll.dnd.rulebook

import kotlin.test.Test
import kotlin.test.assertEquals

// An older edition's disease that reprints a 2024 one, written as the 2014 Basic Rules write theirs: reference only,
// never in the rulebook a run plays by.
private val REPRINT = "- { id: 'a:disease/old-plague', reprint: 'srd52:disease/sewer-plague', name: Old Plague, " +
    "source: Test, text: T, library: [L], automation: text }\n"

class ReprintedDiseaseAssembledTest {
    @Test
    fun `an older edition's disease reprinted in 2024 is reference only, never a disease the rules play`() {
        // Given
        val files = mapOf("diseases/d.yaml" to REPRINT)

        // When
        val rulebook = rulebookWith(files)

        // Then
        assertEquals(null, rulebook.disease(id("a:disease/old-plague")))
    }

    @Test
    fun `a story exposing the party to an older edition's reprinted disease does not play`() {
        // Given
        val expected = listOf(Assembled.Finding.NotPlayed(id("a:disease/old-plague"), null))
        val scenes = "- id: start\n  text: S\n  choices:\n    - label: L\n      effects:\n" +
            "        - { kind: system, effect: \"dnd5.5e:contagion\", args: { disease: 'a:disease/old-plague' } }\n" +
            "        - { kind: goto, scene: end }\n- id: end\n  text: E\n"

        // When
        val actual = findingsWith(mapOf("diseases/d.yaml" to REPRINT, "scenes.yaml" to scenes))

        // Then
        assertEquals(expected, actual)
    }
}
