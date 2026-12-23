package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session
import kotlin.test.Test
import kotlin.test.assertEquals

// What the board plays of the goblin ambush's fight, as its views were recorded: the cues each answer brought about in
// the live run are those recorded at the moment it reaches, but for what waits on something named.
class RecordedCuesTest {
    @Test
    fun `the fight beginning plays as recorded`() {
        assertPlayedAsRecorded("combat-begun", u8a.waitingOn("dnd5.5e:reaction:player:initiative"))
    }

    @Test
    fun `the first round up to the hero's turn plays as recorded`() {
        assertPlayedAsRecorded("combat-first-round", u8a.waitingOn("dnd5.5e:turn:player"))
    }

    @Test
    fun `the hero's dagger striking plays as recorded`() {
        assertPlayedAsRecorded("combat-struck", u8a.waitingOn("dnd5.5e:turn:player:1:b0"))
    }

    @Test
    fun `the second round up to the hero's turn plays as recorded`() {
        assertPlayedAsRecorded("combat-round-two", u8a.waitingOn("dnd5.5e:turn:player:2"))
    }

    @Test
    fun `the fight won plays as recorded`() {
        assertPlayedAsRecorded("combat-won", u8a.waitingOn("dnd5.5e:found:5"))
    }

    @Test
    fun `the goblin warrior falling asleep from seed u8d plays as first recorded`() {
        assertPlayedAsRecorded("combat-gained", u8d.waitingOn("dnd5.5e:turn:player"), FIRST_CUES)
    }

    @Test
    fun `the hero and lys falling and the hero healed from seed bot-6 play as recorded, up to lys's death save`() {
        assertPlayedAsRecorded("combat-dying", bot6.waitingOn("dnd5.5e:turn:player:2"), upTo = LYS_DEATH_SAVE)
    }

    /** The cues of [session] are those recorded at [name], of the [kinds] recorded when given, the first [upTo] when given. */
    private fun assertPlayedAsRecorded(name: String, session: Session, kinds: Set<String>? = null, upTo: Int? = null) {
        // Given
        val recorded = recordedView(name).at("cues").items().let { if (upTo == null) it else it.take(upTo) }

        // When
        val shown = session.cues.recorded().let { if (upTo == null) it else it.take(upTo) }
        val (expected, actual) = comparableCues(recorded, shown, kinds)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }
}
