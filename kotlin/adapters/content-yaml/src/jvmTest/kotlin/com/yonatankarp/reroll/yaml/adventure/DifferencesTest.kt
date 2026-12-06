package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

// What this game refuses that the old one takes, each a recorded difference: a choice whose label is only spaces,
// which a choice cannot be built with; weights that add up past what a roll can be taken below.
class DifferencesTest {
    @Test
    fun `a choice labelled with nothing but spaces is refused`() {
        // Given
        val storage = anAdventureWith("scenes.yaml", aSceneOfChoices(listOf("{ label: '  ', effects: [$TO_END] }")))
        val expected = inAdventure("scenes.yaml", "0.choices.0.label: must not be blank") +
            inAdventure("adventure.yaml", "unknown scene \"start\"") + inAdventure(
                "scenes.yaml",
                "scene \"end\" is unreachable",
                "no reachable ending: at least one scene must have no choices",
            )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a variant whose options weigh more in all than a roll can be is refused`() {
        // Given
        val option = "{ id: o, weight: 1073741824, effects: [{ kind: setFlag, flag: f }] }"
        val storage = anAdventureWith(
            "variants.yaml",
            "- { id: light, options: [{ id: o, weight: 2147483646, effects: [{ kind: setFlag, flag: f }] }, " +
                "{ id: p, effects: [{ kind: setFlag, flag: f }] }] }\n" +
                "- { id: heavy, options: [$option, $option] }\n- { id: heavier, options: [$option, $option, $option] }\n",
        )
        val expected = inAdventure(
            "variants.yaml",
            "variant \"heavy\": its options weigh more than 2147483647 in all",
            "variant \"heavier\": its options weigh more than 2147483647 in all",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beats that weigh more in all than a roll can be are refused once`() {
        // Given
        val beats = listOf(2147483646, 1).withIndex().joinToString("") { (place, weight) ->
            "- { id: b$place, scene: start, weight: $weight }\n"
        }
        val heavy = "$beats- { id: c, scene: start }\n"
        val expected = listOf(emptyList(), inAdventure("beats.yaml", "beats weigh more than 2147483647 in all"))

        // When
        val actual = listOf(beats, heavy).map { anAdventureWith("beats.yaml", it).read().issues() }

        // Then
        assertEquals(expected, actual)
    }
}
