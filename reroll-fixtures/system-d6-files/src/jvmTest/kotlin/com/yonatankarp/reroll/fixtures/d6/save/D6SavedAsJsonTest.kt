package com.yonatankarp.reroll.fixtures.d6.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

// d6's own things written to a save and read back through its seam.
class D6SavedAsJsonTest {
    private val saves = JsonSaveFormat(D6Records)

    // A save of d6 whose log is the start with [event] alone.
    private fun aSaveWith(event: String) = SavedText(
        """{"formatVersion":1,"system":"d6","adventure":"goblin-ambush","seed":"s",""" +
            """"log":[{"input":{"kind":"start","settings":{}},"events":[$event]}]}""",
    )

    // A save of d6 whose log is the start alone, the system's state holding [luck].
    private fun aSaveWithLuck(luck: String) = aSaveWith(
        """{"kind":"runStarted","state":{"dice":{"a":1,"b":2,"c":3,"d":4},"stack":[],""" +
            """"story":{"visits":{},"flags":{},"clocks":{},"attitudes":{},"resources":{},"revealed":[],"fired":[]},""" +
            """"system":{"luck":$luck}}}""",
    )

    @Test
    fun `a save holding each of d6s things is written as the json that names each under d6`() {
        // Given
        val expected = Json.parseToJsonElement(EVERY_D6_KIND)

        // When
        val actual = Json.parseToJsonElement(saves.write(everyD6Kind).text)

        // Then
        assertEquals(expected, actual)
    }

    // The golden, with its spaces and line ends taken out, is the text written, key for key and byte for byte.
    @Test
    fun `a save holding each of d6s things is written as the golden text in its order and nothing else`() {
        // Given
        val expected = Json.parseToJsonElement(EVERY_D6_KIND).toString()

        // When
        val actual = saves.write(everyD6Kind).text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the json naming each of d6s things reads as the save it says`() {
        // Given
        val expected = SaveFormat.Read.Saved(everyD6Kind)

        // When
        val actual = saves.read(SavedText(EVERY_D6_KIND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a kind d6 does not have is refused as of an unknown kind`() {
        // Given
        val kinds = listOf("d6:round", "d6:chooseCost", "d6:gainLuck", "d6:madeUp")
        val expected = kinds.map { SaveFormat.Read.Unreadable(SaveFlaw.UnknownKind("save.log.0.events.0", it)) }

        // When
        val actual = kinds.map { saves.read(aSaveWith("""{"kind":"$it","actor":"player","by":1}""")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a field of d6s that does not read as what it holds is refused as malformed there`() {
        // Given
        val events = listOf(
            """{"kind":"framePushed","frame":{"kind":"d6:round","encounter":"roadside","remaining":["d6-base:foe/goblin","chief"]}}""",
            """{"kind":"framePushed","frame":{"kind":"d6:round","encounter":" ","remaining":[]}}""",
            """{"kind":"framePushed","frame":{"kind":"d6:payCost","encounter":"roadside","remaining":[],"cost":"bribe"}}""",
            """{"kind":"d6:luckChanged","actor":" ","by":1}""",
            """{"kind":"d6:luckChanged","actor":"player","by":"one"}""",
            """{"kind":"framePushed","frame":{"kind":"applyEffects","effects":[{"kind":"d6:gainLuck","amount":0}]}}""",
        )
        val expected = listOf(
            "frame.remaining.1", "frame.encounter", "frame.cost", "actor", "by", "frame.effects.0",
        ).map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.0.$it")) }

        // When
        val actual = events.map { saves.read(aSaveWith(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `luck held by an actor with no name or written as no whole number is refused as malformed at that name`() {
        // Given
        val lucks = listOf("""{"player":1," ":2}""", """{"player":"1"}""", """{"player":1.5}""")
        val expected = listOf(" ", "player", "player")
            .map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.0.state.system.luck.$it")) }

        // When
        val actual = lucks.map { saves.read(aSaveWithLuck(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `luck written with a point or an exponent reads as luck written plainly`() {
        // Given
        val expected = listOf("1", "1000", "-2").map { saves.read(aSaveWithLuck("""{"player":$it}""")) }

        // When
        val actual = listOf("1.0", "1e3", "-2.0").map { saves.read(aSaveWithLuck("""{"player":$it}""")) }

        // Then
        assertEquals(expected, actual)
    }

    // 2^53 - 1, the furthest from 0 a double holds every whole number to.
    @Test
    fun `luck as far from 0 as 2 to the 53rd less 1 is read`() {
        // Given
        val lucks = listOf("9007199254740991", "-9007199254740991")
        val expected = lucks.map { true }

        // When
        val actual = lucks.map { saves.read(aSaveWithLuck("""{"player":$it}""")) is SaveFormat.Read.Saved }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `luck further from 0 than 2 to the 53rd less 1 is refused as malformed at that name`() {
        // Given
        val lucks = listOf("9007199254740992", "-9007199254740992", "1e16", "9223372036854775808")
        val expected = lucks.map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.0.state.system.luck.player")) }

        // When
        val actual = lucks.map { saves.read(aSaveWithLuck("""{"player":$it}""")) }

        // Then
        assertEquals(expected, actual)
    }
}
