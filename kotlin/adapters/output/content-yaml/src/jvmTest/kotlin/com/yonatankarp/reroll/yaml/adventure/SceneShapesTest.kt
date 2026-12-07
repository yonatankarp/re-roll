package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

// A scene, and each of its choices, is read key by key; one that does not read well is left out, each flaw told at
// its place. A choice is read as a direct choice and as a check: what one way reads whole is taken; failing that,
// the flaws of the one way that read it as what it asks for; failing that, only that it is no choice.
class SceneShapesTest {
    @Test
    fun `each flaw of a scene is told at its place and a scene with one is left out`() {
        // Given
        val storage = anAdventureWith(
            "scenes.yaml",
            "- { id: start, text: S }\n" +
                "- { id: Start, text: '', title: '', textVariants: [{ text: x }], ambience: loud, rest: 1, " +
                "art: '../x', y: 2, b: 3 }\n" +
                "- x\n- [1]\n- { id: art, text: A, art: 'assets/../x' }\n" +
                "- { id: fine, text: F, title: T, art: assets/a.png, ambience: cave, rest: false }\n" +
                "- { id: bare, text: B, art: 'assets/' }\n- { id: colon, text: C, art: 'assets/a:b' }\n" +
                "- { id: dot, text: D, art: 'assets/./x' }\n" +
                "- { id: said, text: S, textVariants: [{ when: { kind: flag, flag: f }, text: '' }] }\n" +
                "- { id: slash, text: B, art: 'assets/a\\b' }\n",
        )
        val expected = inAdventure(
            "scenes.yaml",
            "1.id: must be lowercase words with dashes",
            "1.title: Too small: expected string to have >=1 characters",
            "1.text: Too small: expected string to have >=1 characters",
            "1.textVariants.0.when: Invalid input",
            "1.art: must be a relative path inside assets/",
            "1.art: must not contain . or .. segments",
            "1.ambience: Invalid option: expected one of \"wind\"|\"cave\"|\"town\"|\"rain\"|\"storm\"|\"campfire\"|" +
                "\"sea\"|\"swamp\"|\"temple\"|\"interior\"|\"none\"",
            "1.rest: Invalid input: expected boolean, received number",
            "1: Unrecognized keys: \"y\", \"b\"",
            "2: Invalid input: expected object, received string",
            "3: Invalid input: expected object, received array",
            "4.art: must not contain . or .. segments",
            "6.art: must be a relative path inside assets/",
            "7.art: must be a relative path inside assets/",
            "8.art: must not contain . or .. segments",
            "9.textVariants.0.text: Too small: expected string to have >=1 characters",
            "10.art: must be a relative path inside assets/",
            "scene \"fine\": missing asset \"assets/a.png\"",
            "scene \"fine\" is unreachable",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    // A key that may be left out is told its shape when it is written as nothing.
    @Test
    fun `a key that may be left out is not left out by writing nothing under it`() {
        // Given
        val storage = anAdventureWith(
            "scenes.yaml",
            "- { id: start, text: S, textVariants: ~ }\n- { id: b, text: S, choices: ~ }\n- { id: c, text: S, rest: ~ }\n" +
                "- { id: d, text: S, title: ~ }\n- { id: e, text: S, art: ~ }\n",
        )
        val expected = inAdventure(
            "scenes.yaml",
            "0.textVariants: Invalid input: expected array, received null",
            "1.choices: Invalid input: expected array, received null",
            "2.rest: Invalid input: expected boolean, received null",
            "3.title: Invalid input: expected string, received null",
            "4.art: Invalid input: expected string, received null",
        ) + inAdventure("adventure.yaml", "unknown scene \"start\"") +
            inAdventure("scenes.yaml", "no reachable ending: at least one scene must have no choices")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    // A record's names may be empty, and an empty name keeps its place in what is told: after a dot, before the next.
    @Test
    fun `an empty name in a map of names keeps its place in what is told`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "adventure.yaml" to "title: T\nstartScene: start\nresources: { '': 2 }\n",
                "scenes.yaml" to aSceneOfChoices(
                    listOf(
                        "{ label: L, check: { risk: low }, results: { '': [{ kind: goto, scene: Bad }], " +
                            "hit: [$TO_END], mixed: [$TO_END], miss: [$TO_END] } }",
                    ),
                ),
            ),
        )
        val expected = inAdventure("adventure.yaml", "resources.: Invalid key in record") +
            inAdventure("scenes.yaml", "0.choices.0.results..0.scene: must be lowercase words with dashes")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scenes picture is looked for among its plugins files`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "scenes.yaml" to "- { id: start, text: S, art: assets/start.png, choices: [{ label: Go, effects: [$TO_END] }] }\n" +
                    "- { id: end, text: E, art: assets/gone.png }\n",
                "assets/start.png" to "x",
            ),
        )
        val expected = inAdventure("scenes.yaml", "scene \"end\": missing asset \"assets/gone.png\"")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice is told what keeps it from being either kind of choice`() {
        // Given
        val choices = listOf(
            "{ label: Go, effects: [{ kind: goto, scene: end, x: 1 }] }",
            "{ label: Go, effects: [$TO_END], x: 1 }",
            "{ id: '12', label: Go, effects: [$TO_END] }",
            "{ id: A, label: Go, effects: [$TO_END] }",
            "{ label: Go, effects: [] }",
            "{ label: Go, check: { risk: low }, results: { hit: [] } }",
            "{ effects: [$TO_END] }",
            "{ label: Go, effects: [$TO_END], check: {}, results: {} }",
            "x",
            "{ label: Go, check: 1, results: [] }",
            "{ label: Go, effects: [{ kind: nope }] }",
            "{ label: Go, effects: [{ kind: advanceClock, clock: c, by: 1.5 }] }",
            "{ label: Go, effects: [{ kind: advanceClock, clock: c, by: 0 }] }",
            "{ label: '', effects: [$TO_END] }",
            "{ label: Go, results: { hit: [$TO_END] } }",
            "{ label: Go, effects: [$TO_END] }",
        )
        val storage = anAdventureWith("scenes.yaml", aSceneOfChoices(choices))
        val expected = inAdventure(
            "scenes.yaml",
            "0.choices.0.effects.0: Unrecognized key: \"x\"",
            "0.choices.1: Unrecognized key: \"x\"",
            "0.choices.2.id: must not be a number, which would read as a choice's place",
            "0.choices.3.id: must be lowercase words with dashes",
            "0.choices.4.effects: Too small: expected array to have >=1 items",
            "0.choices.5.results.hit: Too small: expected array to have >=1 items",
            "0.choices.6: Invalid input",
            "0.choices.7: Invalid input",
            "0.choices.8: Invalid input",
            "0.choices.9: Invalid input",
            "0.choices.10: Invalid input",
            "0.choices.11: Invalid input",
            "0.choices.12.effects.0.by: Too small: expected number to be >=1",
            "0.choices.13.label: Too small: expected string to have >=1 characters",
            "0.choices.14: Invalid input",
        ) + inAdventure("adventure.yaml", "unknown scene \"start\"") + inAdventure(
            "scenes.yaml",
            "scene \"end\" is unreachable",
            "no reachable ending: at least one scene must have no choices",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }
}

/** A choice that goes to the scene end. */
internal const val TO_END = "{ kind: goto, scene: end }"

/** The scene start, whose choices are [choices] as written, then the scene end, which ends the adventure. */
internal fun aSceneOfChoices(choices: List<String>): String =
    "- id: start\n  text: S\n  choices:\n" + choices.joinToString("") { "    - $it\n" } + "- { id: end, text: E }\n"
