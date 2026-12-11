package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.json.fixtures.aRunStartWith
import com.yonatankarp.reroll.json.fixtures.aSaveTextWith
import com.yonatankarp.reroll.json.fixtures.boutSaves
import kotlin.test.Test
import kotlin.test.assertEquals

// Saves whose log holds what no run could have logged: each is refused at the first place found, with what was found
// there, never half read and never thrown.
class DamagedLogTest {
    @Test
    fun `an event of a kind nothing here knows is refused as of an unknown kind where it stands`() {
        // Given
        val events = listOf("""{"kind":"sceneEntered","scene":"gate"}""", """{"kind":"madeUp"}""")
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.UnknownKind("save.log.0.events.1", "madeUp"))

        // When
        val actual = boutSaves.read(aSaveTextWith(events))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a kind of another rule system or of none the system knows is refused as of an unknown kind`() {
        // Given
        val kinds = listOf("d6:winded", "bout:madeUp", "bout:", "bout", ":winded", "winded")
        val expected = kinds.map { SaveFormat.Read.Unreadable(SaveFlaw.UnknownKind("save.log.0.events.0", it)) }

        // When
        val actual = kinds.map { boutSaves.read(aSaveTextWith(listOf("""{"kind":"$it","by":1}"""))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frame resume or effect of a kind the system does not know is refused where it stands`() {
        // Given
        val events = listOf(
            """{"kind":"framePushed","frame":{"kind":"bout:winded","by":1}}""",
            """{"kind":"framePushed","frame":{"kind":"waiting","decision":{"id":"d","actor":"player","prompt":"P",""" +
                """"options":[{"id":"o","label":"O"}],"resume":{"kind":"bout:exchange","encounter":"ring"}}}}""",
            """{"kind":"framePushed","frame":{"kind":"afterEncounter","encounter":"ring","effects":[{"kind":"bout:bell"}]}}""",
        )
        val expected = listOf(
            SaveFlaw.UnknownKind("save.log.0.events.0.frame", "bout:winded"),
            SaveFlaw.UnknownKind("save.log.0.events.0.frame.decision.resume", "bout:exchange"),
            SaveFlaw.UnknownKind("save.log.0.events.0.frame.effects.0", "bout:bell"),
        ).map { SaveFormat.Read.Unreadable(it) }

        // When
        val actual = events.map { boutSaves.read(aSaveTextWith(listOf(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an input of a kind nothing here knows is refused as of an unknown kind`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.UnknownKind("save.log.1.input", "restart"))

        // When
        val actual = boutSaves.read(aSaveTextWith(answers = listOf("""{"kind":"restart"}""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer naming no option or no decision is refused as malformed where it names none`() {
        // Given
        val answers = listOf(
            """{"kind":"answer","decision":"scene:gate","option":" "}""",
            """{"kind":"answer","decision":"scene:gate","option":""}""",
            """{"kind":"answer","decision":"scene:gate"}""",
            """{"kind":"answer","decision":" ","option":"0"}""",
            """{"kind":"answer","option":"0"}""",
        )
        val expected = listOf(
            "save.log.1.input.option", "save.log.1.input.option", "save.log.1.input.option", "save.log.1.input",
            "save.log.1.input.decision",
        ).map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed(it)) }

        // When
        val actual = answers.map { boutSaves.read(aSaveTextWith(answers = listOf(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a field of another shape than its kind holds is refused as malformed at that field`() {
        // Given
        val events = listOf(
            """{"kind":"flagSet","flag":"entered","value":"yes"}""",
            """{"kind":"flagSet","flag":"entered","value":"true"}""",
            """{"kind":"clockAdvanced","clock":"crowd","value":"3"}""",
            """{"kind":"clockAdvanced","clock":"crowd","value":2.5}""",
            """{"kind":"sceneEntered","scene":"Gate"}""",
            """{"kind":"diceRolled","rolls":{},"dice":{"a":1,"b":2,"c":3,"d":4}}""",
            """{"kind":"diceRolled","rolls":[{"below":0,"value":1}],"dice":{"a":1,"b":2,"c":3}}""",
            """{"kind":"bout:winded","by":"much"}""",
            """{"kind":"encounterEnded","encounter":"ring","outcome":"draw"}""",
            """{"kind":7}""",
            """[]""",
        )
        val expected = listOf(
            "events.0.value", "events.0.value", "events.0.value", "events.0.value", "events.0.scene", "events.0.rolls",
            "events.0.dice.d", "events.0.by", "events.0.outcome", "events.0.kind", "events.0",
        ).map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.$it")) }

        // When
        val actual = events.map { boutSaves.read(aSaveTextWith(listOf(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a field its kind needs that is left out is refused as malformed at that field`() {
        // Given
        val events = listOf(
            """{"kind":"clueRevealed","secret":"fixed-fight"}""",
            aRunStartWith("resources" to null),
        )
        val expected = listOf("events.0.text", "events.0.state.story.resources")
            .map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.$it")) }

        // When
        val actual = events.map { boutSaves.read(aSaveTextWith(listOf(it))) }

        // Then
        assertEquals(expected, actual)
    }

    // The story counts in Int: 2147483647 at the most.
    @Test
    fun `a whole number past what the story counts to is refused as malformed there`() {
        // Given
        val values = listOf("2147483648", "4294967297", "2.147483648e9")
        val expected = values.map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.0.value")) }

        // When
        val actual = values.map { boutSaves.read(aSaveTextWith(listOf("""{"kind":"clockAdvanced","clock":"crowd","value":$it}"""))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole number as far as the story counts reads`() {
        // Given
        val values = listOf("2147483647", "2.147483647e9")
        val expected = values.map { true }

        // When
        val actual = values.map {
            boutSaves.read(aSaveTextWith(listOf("""{"kind":"clockAdvanced","clock":"crowd","value":$it}"""))) is SaveFormat.Read.Saved
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thing its domain cannot hold is refused as malformed at the thing`() {
        // Given
        val events = listOf(
            """{"kind":"clockAdvanced","clock":"crowd","value":0}""",
            """{"kind":"diceRolled","rolls":[],"dice":{"a":1,"b":2,"c":3,"d":4}}""",
            """{"kind":"framePushed","frame":{"kind":"applyEffects","effects":[]}}""",
            """{"kind":"framePushed","frame":{"kind":"waiting","decision":{"id":"d","actor":"player","prompt":"P",""" +
                """"options":[{"id":"o","label":" "}],"resume":{"kind":"bout:bell","encounter":"ring"}}}}""",
        )
        val expected = listOf("events.0", "events.0", "events.0.frame", "events.0.frame.decision.options.0")
            .map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.$it")) }

        // When
        val actual = events.map { boutSaves.read(aSaveTextWith(listOf(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name or an item of the story that names nothing is refused as malformed at that name or item`() {
        // Given
        val events = listOf(
            aRunStartWith("flags" to """{"entered":true,"Walked":false}"""),
            aRunStartWith("revealed" to """["fixed-fight","Fixed Fight"]"""),
            aRunStartWith("visits" to """{"gate":1,"ropes":"twice"}"""),
            aRunStartWith("restedIn" to """{"scene":"Ropes","visit":1}"""),
            aRunStartWith("restedIn" to """{"scene":"ropes","visit":0}"""),
        )
        val expected = listOf("story.flags.Walked", "story.revealed.1", "story.visits.ropes", "story.restedIn.scene", "story.restedIn")
            .map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.0.state.$it")) }

        // When
        val actual = events.map { boutSaves.read(aSaveTextWith(listOf(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story that writes its scene encounter end and rest as null reads as one that leaves them out`() {
        // Given
        val nones = arrayOf("scene" to "null", "lastEncounter" to "null", "ended" to "null", "restedIn" to "null")
        val expected = boutSaves.read(aSaveTextWith(listOf(aRunStartWith())))

        // When
        val actual = boutSaves.read(aSaveTextWith(listOf(aRunStartWith(*nones))))

        // Then
        assertEquals(expected, actual)
    }
}
