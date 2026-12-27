package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

private const val START = "title: T\nstartScene: start\n"

// What adventure.yaml says of the adventure as a whole is read key by key, the keys it may not have told last and
// whether its party names enough companions after them. Only an adventure.yaml that reads well gives the story a
// start, so none of what is asked of the start is told without one.
class AdventureInfoTest {
    @Test
    fun `each flaw of what the adventure says of itself is told in the order its keys are read`() {
        // Given
        val storage = anAdventureWith(
            "adventure.yaml",
            "title: ''\nstartScene: 1\nresources: { Gold: -1, ok: 1.5, fine: -2 }\nparty: { size: 9, companions: [] }\n" +
                "levels: ''\nx: 1\n",
        )
        val expected = inAdventure(
            "adventure.yaml",
            "title: must be at least 1 character long",
            "levels: must be at least 1 character long",
            "startScene: expected text, found a number",
            "resources.Gold: not a key allowed here",
            "resources.ok: must be a whole number",
            "resources.fine: must be at least 0",
            "party.size: must be at most 8",
            "party.companions: must list at least 1 item",
            "party: names fewer companions than the party needs",
            "unknown key \"x\"",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party is told it names too few companions only when its size and companions are what it asks for`() {
        // Given
        val parties = listOf(
            "{ size: 6, companions: [{ name: A, pronouns: b }] }" to
                listOf("party: names fewer companions than the party needs"),
            "{ size: 8, companions: [{ name: '', pronouns: p }], x: 1 }" to listOf(
                "party.companions.0.name: must be at least 1 character long",
                "party: unknown key \"x\"",
                "party: names fewer companions than the party needs",
            ),
            "{ size: 1.5, companions: [{ name: A, pronouns: b }] }" to
                listOf("party.size: must be a whole number"),
            "{ size: 0 }" to listOf("party.size: must be at least 1"),
            "~" to listOf("party: expected a map, found null"),
            "{ size: 8.5, companions: [{ name: A, pronouns: b }] }" to
                listOf("party.size: must be a whole number"),
            "{ size: 7 }" to emptyList(),
            "{ size: 8 }" to listOf("party: names fewer companions than the party needs"),
            "{ companions: [{ name: A, pronouns: b }] }" to listOf("party: names fewer companions than the party needs"),
            "{ companions: [{ name: A, pronouns: b }, { name: C, pronouns: d }] }" to
                listOf("party: names fewer companions than the party needs"),
            "{ size: 3, companions: [{ name: A, pronouns: b }, { name: C, pronouns: d }] }" to emptyList(),
            "{ size: 2, companions: [{ name: A, pronouns: b }] }" to emptyList(),
        )
        val expected = parties.map { (_, messages) -> inAdventure("adventure.yaml", *messages.toTypedArray()) }

        // When
        val actual = parties.map { (party) -> anAdventureWith("adventure.yaml", "${START}party: $party\n").read().issues() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure file that is no map or is not there is told what it is`() {
        // Given
        val files = listOf("blurb: ''\nsetting: X\nresources: [1]\n$START", "- 1\n", "", "title: T\n", null)
        val expected = listOf(
            listOf(
                "blurb: must be at least 1 character long",
                "setting: must be lowercase words with dashes",
                "resources: expected a map, found a list",
            ),
            listOf("expected a map, found a list"),
            listOf("expected a map, found null"),
            listOf("startScene: missing, expected text"),
            listOf("missing, expected a map"),
        ).map { inAdventure("adventure.yaml", *it.toTypedArray()) }

        // When
        val actual = files.map { anAdventureWith("adventure.yaml", it).read().issues() }

        // Then
        assertEquals(expected, actual)
    }

    // Its title is shown on the menu, not kept here, but an adventure is still told it has none.
    @Test
    fun `an adventure that does not say its title is told so`() {
        // Given
        val storage = anAdventureWith("adventure.yaml", "startScene: start\n")
        val expected = inAdventure("adventure.yaml", "title: missing, expected text")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }
}
