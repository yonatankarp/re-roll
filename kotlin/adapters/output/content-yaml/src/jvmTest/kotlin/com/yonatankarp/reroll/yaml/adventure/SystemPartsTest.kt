package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

// The rule system is asked for its parts once each, and only of the story's parts that read well. A part it does
// not know or refuses is told just where the story would find it, among the names the story finds unknown, and
// everything else is checked all the same.
class SystemPartsTest {
    private fun anAdventureAskingTheSystem() = anAdventure(
        mapOf(
            "scenes.yaml" to "- id: start\n  text: S\n  textVariants: [{ when: { all: [{ kind: system, predicate: 'd6:nope', " +
                "args: 1 }, { kind: visited, scene: gone }] }, text: T }]\n  choices:\n" +
                "    - { label: Go, when: { any: [{ kind: visited, scene: gone2 }, { kind: system, predicate: 'd6:hasLuck', " +
                "args: { atLeast: 0 } }, { kind: clock, clock: c2, atMost: 1 }] }, effects: [{ kind: system, " +
                "effect: 'd6:nope', args: 1 }, { kind: goto, scene: nope }, { kind: system, effect: 'd6:gainLuck', " +
                "args: { amount: 0, x: 1 } }, { kind: goto, scene: nope2 }, $TO_END] }\n" +
                "    - { label: Roll, when: { kind: visited, scene: gone3 }, check: { risk: mid, x: 1 }, results: " +
                "{ notMiss: [{ kind: system, effect: 'd6:gainLuck', args: 3 }, $TO_END], miss: [{ kind: goto, scene: nope3 }] } }\n" +
                "    - { label: Fine, when: { kind: system, predicate: 'd6:hasLuck', args: { atLeast: 1 } }, check: " +
                "{ risk: high }, results: { notMiss: [{ kind: system, effect: 'd6:gainLuck', args: { amount: 2 } }, " +
                "$TO_END], miss: [$TO_END] } }\n" +
                "- { id: end, text: E }\n",
            "factions.yaml" to "- { id: f, name: F, goal: G, clocks: [{ id: c, label: L, max: 2, at: [{ value: 1, effects: " +
                "[{ kind: system, effect: 'd6:gainLuck', args: {} }, { kind: goto, scene: nope4 }] }] }] }\n",
            "variants.yaml" to "- { id: v, options: [{ id: o, effects: [{ kind: system, effect: 'd6:else', args: ~ }] }, " +
                "{ id: p, effects: [{ kind: advanceClock, clock: nope }] }] }\n",
            "encounters.yaml" to "- { id: e, foes: [a:foe/x], onDefeat: [{ kind: goto, scene: nope5 }, { kind: system, " +
                "effect: 'd6:gainLuck', args: { amount: 1.5 } }] }\n",
            "beats.yaml" to "- { id: b, scene: start, when: { kind: system, predicate: 'd6:hasLuck', " +
                "args: { atLeast: x, y: 1 } } }\n",
            "foes/a.yaml" to "- { id: a:foe/x, name: X, menace: 1 }\n",
        ),
    )

    @Test
    fun `what the system refuses is told where the story finds it`() {
        // Given
        val storage = anAdventureAskingTheSystem()
        val expected = inAdventure(
            "factions.yaml",
            "d6:gainLuck.amount: Invalid input: expected number, received undefined",
            "unknown scene \"nope4\"",
        ) + inAdventure(
            "variants.yaml",
            "system d6 has no story effect \"d6:else\"",
            "unknown clock \"nope\"",
        ) + inAdventure(
            "encounters.yaml",
            "unknown scene \"nope5\"",
            "d6:gainLuck.amount: Invalid input: expected int, received number",
        ) + inAdventure(
            "beats.yaml",
            "d6:hasLuck.atLeast: Invalid input: expected number, received string",
            "d6:hasLuck: Unrecognized key: \"y\"",
        ) + inAdventure(
            "scenes.yaml",
            "system d6 has no predicate \"d6:nope\"",
            "unknown scene \"gone\"",
            "unknown scene \"gone2\"",
            "d6:hasLuck.atLeast: Too small: expected number to be >=1",
            "unknown clock \"c2\"",
            "system d6 has no story effect \"d6:nope\"",
            "unknown scene \"nope\"",
            "d6:gainLuck.amount: Too small: expected number to be >=1",
            "d6:gainLuck: Unrecognized key: \"x\"",
            "unknown scene \"nope2\"",
            "unknown scene \"gone3\"",
            "start.check.risk: Invalid option: expected one of \"low\"|\"high\"",
            "start.check: Unrecognized key: \"x\"",
            "d6:gainLuck: Invalid input: expected object, received number",
            "unknown scene \"nope3\"",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the system is asked for each of its parts once in the order the story is checked`() {
        // Given
        val storage = anAdventureAskingTheSystem()
        val story = D6Story()
        val expected = listOf(
            "encounter e id,foes", "effect d6:gainLuck", "effect d6:else", "effect d6:gainLuck", "predicate d6:hasLuck",
            "predicate d6:nope", "predicate d6:hasLuck", "effect d6:nope", "effect d6:gainLuck", "check",
            "effect d6:gainLuck", "predicate d6:hasLuck", "check", "effect d6:gainLuck",
        )

        // When
        storage.read(story = story)
        val actual = story.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the system is not asked of a part that does not read well`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "scenes.yaml" to "- id: start\n  text: ''\n  textVariants: [{ when: { kind: system, predicate: 'd6:hasLuck', " +
                    "args: { atLeast: 1 } }, text: T }]\n  choices:\n    - { label: Roll, check: { risk: low }, results: " +
                    "{ notMiss: [{ kind: system, effect: 'd6:gainLuck', args: { amount: 1 } }], miss: [$TO_END] } }\n" +
                    "- id: end\n  text: E\n  choices:\n    - { label: Go, when: { kind: system, predicate: 'd6:hasLuck', " +
                    "args: { atLeast: 2 } }, effects: [{ kind: system, effect: 'd6:gainLuck', args: { amount: 2 } }, " +
                    "$TO_END], x: 1 }\n- { id: fine, text: F, choices: [{ label: Go, effects: [{ kind: system, " +
                    "effect: 'd6:gainLuck', args: { amount: 3 } }, { kind: goto, scene: fine }] }] }\n",
                "factions.yaml" to "- { id: f, name: '', goal: G, clocks: [{ id: c, label: L, max: 2, at: [{ value: 1, " +
                    "effects: [{ kind: system, effect: 'd6:gainLuck', args: {} }] }] }] }\n",
                "beats.yaml" to "- { id: b, scene: start, weight: 0, when: { kind: system, predicate: 'd6:hasLuck', args: {} } }\n",
            ),
        )
        val story = D6Story()
        val expected = inAdventure(
            "scenes.yaml",
            "0.text: Too small: expected string to have >=1 characters",
            "1.choices.0: Unrecognized key: \"x\"",
        ) + inAdventure("factions.yaml", "0.name: Too small: expected string to have >=1 characters") +
            inAdventure("beats.yaml", "0.weight: Too small: expected number to be >0") +
            inAdventure("adventure.yaml", "unknown scene \"start\"") +
            inAdventure(
                "scenes.yaml",
                "scene \"fine\" is unreachable",
                "no reachable ending: at least one scene must have no choices",
            ) to listOf("effect d6:gainLuck")

        // When
        val actual = storage.read(story = story).issues() to story.asked

        // Then
        assertEquals(expected, actual)
    }

    // A stand-in is a scene named longer than any text the files hold, keys too, so it is never one the adventure
    // writes: not the scene x-0 it leads to, nor the scene x-1 it has, nor the result written xxxxxxx-2.
    @Test
    fun `what stands in for a refusal is never a name the adventure writes`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "adventure.yaml" to "title: T\nstartScene: s\n",
                "scenes.yaml" to "- id: s\n  text: S\n  choices:\n    - { label: Go, effects: [{ kind: system, effect: n, " +
                    "args: 1 }, { kind: goto, scene: x-0 }, { kind: system, effect: m, args: 1 }, { kind: goto, scene: x-1 }, " +
                    "{ kind: goto, scene: e }] }\n    - { label: Roll, check: { risk: low }, results: { ' ': [{ kind: goto, " +
                    "scene: e }], xxxxxxx-2: [{ kind: goto, scene: e }], hit: [{ kind: goto, scene: e }], mixed: [{ kind: " +
                    "goto, scene: e }], miss: [{ kind: goto, scene: e }] } }\n- { id: e, text: E }\n- { id: x-1, text: X }\n",
            ),
        )
        val expected = inAdventure(
            "scenes.yaml",
            "system d6 has no story effect \"n\"",
            "unknown scene \"x-0\"",
            "system d6 has no story effect \"m\"",
            "scene \"s\": undeclared outcome \" \"",
            "scene \"s\": undeclared outcome \"xxxxxxx-2\"",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    // The one outcome of this system is called as a blank result would stand in, as no adventure's text can be.
    @Test
    fun `a part of the system named with nothing is one it does not have`() {
        // Given
        val storage = anAdventureWith(
            "scenes.yaml",
            aSceneOfChoices(
                listOf("{ label: L, when: { kind: system, predicate: '', args: 1 }, effects: [{ kind: system, effect: '', args: 1 }, $TO_END] }"),
            ),
        )
        val expected = inAdventure("scenes.yaml", "system d6 has no predicate \"\"", "system d6 has no story effect \"\"")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blank result never stands in as one of the systems outcomes`() {
        // Given
        // The first two names a stand-in would take, so the second is passed over too.
        val outcomes = listOf(Outcomes.Key("xxxxxxxxxxx-0"), Outcomes.Key("xxxxxxxxxxx-1"))
        val system = SystemDefinition(
            D6System.definition.id, D6System.definition.version, CaretRange.of("^1"), Outcomes(outcomes),
            D6System.definition.contentKinds,
        )
        val storage = anAdventure(
            mapOf(
                "adventure.yaml" to "title: T\nstartScene: s\n",
                "scenes.yaml" to "- id: s\n  text: S\n  choices: [{ label: Roll, check: { risk: low }, results: " +
                    "{ ' ': [{ kind: goto, scene: e }] } }]\n- { id: e, text: E }\n",
            ),
        )
        val expected = inAdventure(
            "scenes.yaml",
            "scene \"s\": undeclared outcome \" \"",
            "scene \"s\": outcome \"xxxxxxxxxxx-0\" is not covered",
            "scene \"s\": outcome \"xxxxxxxxxxx-1\" is not covered",
        )

        // When
        val actual = storage.read(system = system).issues()

        // Then
        assertEquals(expected, actual)
    }
}
