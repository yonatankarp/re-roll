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
            "title: Too small: expected string to have >=1 characters",
            "levels: Too small: expected string to have >=1 characters",
            "startScene: Invalid input: expected string, received number",
            "resources.Gold: Invalid key in record",
            "resources.ok: Invalid input: expected int, received number",
            "resources.fine: Too small: expected number to be >=0",
            "party.size: Too big: expected number to be <=8",
            "party.companions: Too small: expected array to have >=1 items",
            "party: names fewer companions than the party needs",
            "Unrecognized key: \"x\"",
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
                "party.companions.0.name: Too small: expected string to have >=1 characters",
                "party: Unrecognized key: \"x\"",
                "party: names fewer companions than the party needs",
            ),
            "{ size: 1.5, companions: [{ name: A, pronouns: b }] }" to
                listOf("party.size: Invalid input: expected int, received number"),
            "{ size: 0 }" to listOf("party.size: Too small: expected number to be >=1"),
            "~" to listOf("party: Invalid input: expected object, received null"),
            "{ size: 8.5, companions: [{ name: A, pronouns: b }] }" to
                listOf("party.size: Invalid input: expected int, received number"),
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
                "blurb: Too small: expected string to have >=1 characters",
                "setting: must be lowercase words with dashes",
                "resources: Invalid input: expected record, received array",
            ),
            listOf("Invalid input: expected object, received array"),
            listOf("Invalid input: expected object, received null"),
            listOf("startScene: Invalid input: expected string, received undefined"),
            listOf("Invalid input: expected object, received undefined"),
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
        val expected = inAdventure("adventure.yaml", "title: Invalid input: expected string, received undefined")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }
}
