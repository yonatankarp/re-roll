package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

// What the story finds wrong with the parts that read well is told in the file of the part it is about, in the order
// the story looks: ids taken twice; what happens away from the scenes; what NPCs know, clues and beats; scene by
// scene and choice by choice; the start; what cannot be come to.
class StoryFindingsTest {
    @Test
    fun `everything the story finds is told in its file and in the order it looks`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "adventure.yaml" to "title: T\nstartScene: nowhere\nresources: { gold: 1 }\n",
                "scenes.yaml" to "- id: start\n  text: S\n" +
                    "  textVariants: [{ when: { kind: visited, scene: gone }, text: T }]\n  choices:\n" +
                    "    - { label: Roll, when: { kind: clock, clock: nope, atLeast: 1 }, check: { risk: low }, results: " +
                    "{ hit: [{ kind: adjustResource, resource: silver, by: 1 }], odd: [$TO_END], notMiss: [$TO_END] } }\n" +
                    "    - { label: Go, effects: [{ kind: adjustAttitude, npc: nobody, by: 1 }, " +
                    "{ kind: startEncounter, encounter: none }, { kind: reveal, secret: hidden }, $TO_END] }\n" +
                    "- { id: end, text: E }\n" +
                    "- { id: island, text: I, choices: [{ label: Loop, effects: [{ kind: goto, scene: island }] }] }\n" +
                    "- { id: end, text: E }\n",
                "npcs.yaml" to "- { id: n, name: N, pronouns: p, motive: m, knows: [nope] }\n" +
                    "- { id: n, name: N, pronouns: p, motive: m }\n",
                "factions.yaml" to "- { id: f, name: F, goal: G, clocks: [{ id: c, label: L, max: 2, at: [{ value: 1, " +
                    "effects: [{ kind: goto, scene: nope }] }] }, { id: c, label: L, max: 1 }] }\n" +
                    "- { id: f, name: F, goal: G }\n",
                "secrets.yaml" to "- { id: s, truth: T, clues: [{ scene: start, text: C }, { scene: nope, text: D }] }\n" +
                    "- { id: s, truth: T, clues: [{ scene: start, text: C }, { scene: end, text: D }] }\n",
                "encounters.yaml" to "- { id: e, foes: [a:foe/x], onVictory: [{ kind: advanceClock, clock: nope }] }\n" +
                    "- { id: e, foes: [a:foe/y] }\n",
                "variants.yaml" to "- { id: v, options: [{ id: o, effects: [{ kind: reveal, secret: nope }] }, " +
                    "{ id: p, effects: [$TO_END] }] }\n" +
                    "- { id: v, options: [{ id: o, effects: [$TO_END] }, { id: p, effects: [$TO_END] }] }\n",
                "beats.yaml" to "- { id: b, scene: nope, when: { kind: attitude, npc: nope, atMost: 1 } }\n" +
                    "- { id: b, scene: start }\n",
                "foes/a.yaml" to "- { id: a:foe/x, name: X, menace: 1 }\n- { id: a:foe/y, name: Y, menace: 1 }\n",
            ),
        )
        val expected = inAdventure("scenes.yaml", "duplicate id \"end\"") +
            inAdventure("npcs.yaml", "duplicate id \"n\"") +
            inAdventure("factions.yaml", "duplicate id \"c\"", "duplicate id \"f\"") +
            inAdventure("secrets.yaml", "duplicate id \"s\"") +
            inAdventure("encounters.yaml", "duplicate id \"e\"") +
            inAdventure("variants.yaml", "duplicate id \"v\"") +
            inAdventure("beats.yaml", "duplicate id \"b\"") +
            inAdventure("factions.yaml", "unknown scene \"nope\"") +
            inAdventure("variants.yaml", "unknown secret \"nope\"") +
            inAdventure("encounters.yaml", "unknown clock \"nope\"") +
            inAdventure("npcs.yaml", "unknown secret \"nope\"") +
            inAdventure("secrets.yaml", "unknown scene \"nope\"") +
            inAdventure("beats.yaml", "unknown scene \"nope\"", "unknown NPC \"nope\"") +
            inAdventure(
                "scenes.yaml",
                "unknown scene \"gone\"",
                "unknown clock \"nope\"",
                "scene \"start\": undeclared outcome \"odd\"",
                "scene \"start\": outcome \"hit\" is covered twice",
                "scene \"start\": outcome \"miss\" is not covered",
                "unknown resource \"silver\"",
                "unknown NPC \"nobody\"",
                "unknown encounter \"none\"",
                "unknown secret \"hidden\"",
            ) +
            inAdventure("adventure.yaml", "unknown scene \"nowhere\"") +
            inAdventure("scenes.yaml", "scene \"island\" is unreachable")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a threshold above its clocks max is told after what happens away from the scenes`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "factions.yaml" to "- { id: f, name: F, goal: G, clocks: [{ id: c, label: L, max: 2, at: [" +
                    "{ value: 3, effects: [{ kind: goto, scene: nope }] }, { value: 2, effects: [{ kind: goto, scene: start }] }, " +
                    "{ value: 5, effects: [{ kind: goto, scene: start }] }] }] }\n" +
                    "- { id: g, name: G, goal: G, clocks: [{ id: d, label: L, max: 1, at: " +
                    "[{ value: 4, effects: [{ kind: goto, scene: start }] }] }] }\n",
                "variants.yaml" to "- { id: v, options: [{ id: o, effects: [{ kind: goto, scene: nope2 }] }, " +
                    "{ id: p, effects: [{ kind: goto, scene: start }] }] }\n",
                "npcs.yaml" to "- { id: n, name: N, pronouns: p, motive: m, knows: [nope] }\n" +
                    "- { id: n, name: N, pronouns: p, motive: m }\n",
                "encounters.yaml" to "- { id: e, foes: [a:foe/x], onFlee: [{ kind: goto, scene: nope3 }] }\n",
                "foes/a.yaml" to "- { id: a:foe/x, name: X, menace: 1 }\n",
            ),
        )
        val expected = inAdventure("npcs.yaml", "duplicate id \"n\"") +
            inAdventure("factions.yaml", "unknown scene \"nope\"") +
            inAdventure("variants.yaml", "unknown scene \"nope2\"") +
            inAdventure("encounters.yaml", "unknown scene \"nope3\"") +
            inAdventure(
                "factions.yaml",
                "clock \"c\": 3 is above its max",
                "clock \"c\": 5 is above its max",
                "clock \"d\": 4 is above its max",
            ) +
            inAdventure("npcs.yaml", "unknown secret \"nope\"")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a threshold above its clocks max is told when nothing else is wrong`() {
        // Given
        val storage = anAdventureWith(
            "factions.yaml",
            "- { id: f, name: F, goal: G, clocks: [{ id: c, label: L, max: 2, at: " +
                "[{ value: 3, effects: [{ kind: goto, scene: start }] }] }] }\n",
        )
        val expected = inAdventure("factions.yaml", "clock \"c\": 3 is above its max")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    // Each choice's id is its scene's alone, so a later choice with an earlier one's id is told ahead of the rest of
    // that choice.
    @Test
    fun `a choice with the id of one before it in its scene is told where that choice is checked`() {
        // Given
        val storage = anAdventureWith(
            "scenes.yaml",
            aSceneOfChoices(
                listOf(
                    "{ id: go, label: Go, effects: [$TO_END] }",
                    "{ id: go, label: Go, when: { kind: visited, scene: gone }, effects: [{ kind: goto, scene: nope }] }",
                    "{ id: roll, label: Roll, check: { risk: low }, results: { notMiss: [$TO_END], miss: [$TO_END] } }",
                    "{ id: go, label: Again, check: { risk: x }, results: { hit: [$TO_END] } }",
                    "{ id: roll, label: R, effects: [$TO_END] }",
                    "{ id: roll, label: Q, when: { all: [{ kind: visited, scene: gone4 }] }, check: { risk: x }, " +
                        "results: { notMiss: [$TO_END], miss: [$TO_END] } }",
                    "{ id: go, label: P, when: { any: [{ kind: visited, scene: gone5 }] }, effects: [$TO_END] }",
                ),
            ) + "- id: other\n  text: O\n  choices:\n    - { id: go, label: Go, effects: [$TO_END] }\n",
        )
        val expected = inAdventure(
            "scenes.yaml",
            "scene \"start\": duplicate choice id \"go\"",
            "unknown scene \"gone\"",
            "unknown scene \"nope\"",
            "scene \"start\": duplicate choice id \"go\"",
            "start.check.risk: Invalid option: expected one of \"low\"|\"high\"",
            "scene \"start\": outcome \"mixed\" is not covered",
            "scene \"start\": outcome \"miss\" is not covered",
            "scene \"start\": duplicate choice id \"roll\"",
            "scene \"start\": duplicate choice id \"roll\"",
            "unknown scene \"gone4\"",
            "start.check.risk: Invalid option: expected one of \"low\"|\"high\"",
            "scene \"start\": duplicate choice id \"go\"",
            "unknown scene \"gone5\"",
            "scene \"other\" is unreachable",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a result whose name is blank is no outcome and is told in the order the results are written`() {
        // Given
        val storage = anAdventureWith(
            "scenes.yaml",
            aSceneOfChoices(
                listOf(
                    "{ label: Roll, check: { risk: low }, results: { odd: [$TO_END], ' ': [{ kind: goto, scene: nope }], " +
                        "hit: [$TO_END], '': [$TO_END], mixed: [$TO_END], miss: [$TO_END] } }",
                ),
            ),
        )
        val expected = inAdventure(
            "scenes.yaml",
            "scene \"start\": undeclared outcome \"odd\"",
            "scene \"start\": undeclared outcome \" \"",
            "scene \"start\": undeclared outcome \"\"",
            "unknown scene \"nope\"",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    // Without what adventure.yaml says there is no start, so nothing is asked of what can be come to from it, and
    // no resource is counted, so every one named is unknown.
    @Test
    fun `an adventure that does not say where it starts is not asked what can be come to`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "adventure.yaml" to "title: ''\nstartScene: nowhere\nresources: { gold: 1 }\n",
                "scenes.yaml" to "- id: start\n  text: S\n  choices: [{ label: Go, effects: " +
                    "[{ kind: adjustResource, resource: gold, by: 1 }, { kind: goto, scene: nope }] }]\n" +
                    "- { id: island, text: I, choices: [{ label: Loop, effects: [{ kind: goto, scene: island }] }] }\n",
            ),
        )
        val expected = inAdventure("adventure.yaml", "title: Too small: expected string to have >=1 characters") +
            inAdventure("scenes.yaml", "unknown resource \"gold\"", "unknown scene \"nope\"")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure without its adventure file is told only that`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "adventure.yaml" to null,
                "scenes.yaml" to "- { id: island, text: I, choices: [{ label: Loop, effects: [{ kind: goto, scene: island }] }] }\n",
            ),
        )
        val expected = inAdventure("adventure.yaml", "Invalid input: expected object, received undefined")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }
}
