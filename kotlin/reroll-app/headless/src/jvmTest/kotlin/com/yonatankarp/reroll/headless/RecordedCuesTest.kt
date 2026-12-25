package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Cue
import kotlin.test.Test
import kotlin.test.assertEquals

// What the board plays of the goblin ambush's fight, as its views were recorded: the cues each answer brought about in
// the live run are those recorded at the moment it reaches, but for what waits on something named. u8a and bot-6 leave
// the recording at the hero's Heroic Inspiration reroll, which rolls one d20 here and two there; what plays after it is
// compared with this game's own recording in RecordedAfterTheRerollTest.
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
    fun `the goblin warrior falling asleep from seed u8d plays as first recorded`() {
        assertPlayedAsRecorded("combat-gained", u8d.waitingOn("dnd5.5e:turn:player"), FIRST_CUES)
    }

    @Test
    fun `the second round from seed bot-6 plays as recorded up to its first die, the first drawn after the reroll`() {
        assertPlayedAsRecorded("combat-dying", bot6.waitingOn("dnd5.5e:turn:player:2"), upTo = BOT_6_BEFORE_THE_REROLLS_DICE)
    }

    @Test
    fun `the dagger thrown and the guiding bolt fly to their targets and the battleaxe swings within reach`() {
        // Given: how the board plays each attack the live fight brings about, a shot or a spell flying
        val expected = mapOf(
            "Throw Dagger" to setOf(Cue.Rolled.Attack.Style.Ranged),
            "Guiding Bolt" to setOf(Cue.Rolled.Attack.Style.Spell),
            "Battleaxe" to setOf(Cue.Rolled.Attack.Style.Melee),
        )

        // When
        val attacks = u8a.sessions.flatMap { it.cues }.filterIsInstance<Cue.Rolled>().mapNotNull { it.attack }
        val actual = attacks.groupBy({ it.name }, { it.style }).mapValues { it.value.toSet() }.filterKeys { it in expected }

        // Then
        assertEquals(expected, actual)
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
