package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.json.fixtures.EVERY_KIND
import com.yonatankarp.reroll.json.fixtures.aRunStart
import com.yonatankarp.reroll.json.fixtures.aRunStartWith
import com.yonatankarp.reroll.json.fixtures.aSaveTextWith
import com.yonatankarp.reroll.json.fixtures.boutSaves
import com.yonatankarp.reroll.json.fixtures.everyKind
import com.yonatankarp.reroll.json.fixtures.theRunStart
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

// A save holding every kind of input, event, frame and effect, written and read: each under its own name, every list
// in its order, the rule system's own things namespaced with its id.
class EveryKindTest {
    @Test
    fun `a save holding every kind is written as the json that names each kind in order`() {
        // Given
        val expected = Json.parseToJsonElement(EVERY_KIND)

        // When
        val actual = Json.parseToJsonElement(boutSaves.write(everyKind).text)

        // Then
        assertEquals(expected, actual)
    }

    // The golden, with its spaces and line ends taken out, is the text written, key for key and byte for byte.
    @Test
    fun `a save holding every kind is written as the golden text in its order and nothing else`() {
        // Given
        val expected = Json.parseToJsonElement(EVERY_KIND).toString()

        // When
        val actual = boutSaves.write(everyKind).text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the json naming every kind in order reads as the save it says`() {
        // Given
        val expected = SaveFormat.Read.Saved(everyKind)

        // When
        val actual = boutSaves.read(SavedText(EVERY_KIND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save holding every kind reads back as it was written`() {
        // Given
        val expected = SaveFormat.Read.Saved(everyKind)

        // When
        val actual = boutSaves.read(boutSaves.write(everyKind))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story with no scene no encounter ended no end and no rest yet is written without them`() {
        // Given
        val expected = Json.parseToJsonElement(aSaveTextWith(listOf(aRunStartWith())).text)

        // When
        val actual = Json.parseToJsonElement(boutSaves.write(theRunStart).text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `secrets are written in the order they were revealed`() {
        // Given
        val revealed = setOf(aSecret("fixed-fight"), aSecret("bribed-judge"))
        val expected = Json.parseToJsonElement(
            aSaveTextWith(listOf(aRunStartWith("revealed" to """["fixed-fight","bribed-judge"]"""))).text,
        )

        // When
        val actual = Json.parseToJsonElement(boutSaves.write(aRunStart(aStoryThatRevealed(revealed))).text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beats are written in the order they fired`() {
        // Given
        val fired = setOf(aBeat("crowd-roars"), aBeat("bell-rings"), aBeat("towel-thrown"))
        val expected = Json.parseToJsonElement(
            aSaveTextWith(listOf(aRunStartWith("fired" to """["crowd-roars","bell-rings","towel-thrown"]"""))).text,
        )

        // When
        val actual = Json.parseToJsonElement(boutSaves.write(aRunStart(aStoryThatFired(fired))).text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flag set to false is written as false`() {
        // Given
        val cleared = Happened.OfStory(StoryEvent.FlagSet(FlagId(slug("walked")), false))
        val expected = Json.parseToJsonElement(
            aSaveTextWith(listOf(aRunStartWith(), """{"kind":"flagSet","flag":"walked","value":false}""")).text,
        )

        // When
        val actual = Json.parseToJsonElement(boutSaves.write(aRunStart(events = listOf(cleared))).text)

        // Then
        assertEquals(expected, actual)
    }

    private fun slug(text: String) = requireNotNull(Slug.parse(text))

    private fun aSecret(name: String) = Secret.Id(slug(name))

    private fun aBeat(name: String) = Beat.Id(slug(name))

    private fun aStoryThatRevealed(revealed: Set<Secret.Id>) = StoryState(
        null, emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), revealed, emptySet(), null, null,
    )

    private fun aStoryThatFired(fired: Set<Beat.Id>) = StoryState(
        null, emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), revealed = emptySet(), fired = fired,
        lastEncounter = null, ended = null,
    )
}
