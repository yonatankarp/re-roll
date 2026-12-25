package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.Recordings
import com.yonatankarp.reroll.ui.fixtures.THE_CHIEFS_SWING
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.aRecordedWalk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

// The sounds the old game made in code for a heal, a spell cast and a miss: the chief's scimitar missing Tobin, the
// wizard's own dagger missing the chief, Tobin healed and Bram casting. Heard alone, the game's own recordings missing,
// so only what is made in code sounds.
class MadeSoundsTest {
    private val dispatcher = StandardTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val effects = SoundSettings(ambience = false, music = false, effects = true, narration = false)
    private val mixer = Mixer(effects.volume)

    private val walk = aRecordedWalk()

    private fun anAccompaniment(settings: SoundSettings) =
        Accompaniment(mixer, Recordings(emptyMap()), { null }, scope, dispatcher, settings).also { it.follow(walk, begun = true) }

    /** How many tenths of a second, of the next [tenths], something is heard in, once what was asked is read. */
    private fun tenthsHeard(tenths: Int): Int {
        scope.testScheduler.advanceUntilIdle()
        return (1..tenths).count { mixer.render(TENTH).any { abs(it) > SILENCE } }
    }

    /** Every sample of [made], played out to its end, in one channel. */
    private fun samplesOf(made: Made): FloatArray {
        val source = made.source(Random(SEED))
        val into = FloatArray(2 * SECOND)
        val frames = source.read(into, SECOND)
        return FloatArray(frames) { into[2 * it] }
    }

    @Test
    fun `a heal, a rising, a spell cast and another's attack missing each make their sound, and nothing else does`() {
        // Given
        val expected = listOf(Made.Heal, Made.Heal, Made.Cast, Made.Miss, null, null, null, null, null)

        // When
        val actual = listOf(
            Cue.Healed(TOBIN, 5, "Tobin regains 5 hit points."),
            Cue.Rose(TOBIN, "Tobin is revived."),
            Cue.Cast(BRAM),
            Cue.Rolled(THE_CHIEF, TOBIN, THE_CHIEFS_SWING, SCIMITAR),
            Cue.Rolled(ActorId.PLAYER, THE_CHIEF, THE_DAGGER_THROWN.copy(outcome = Roll.Outcome.Miss), DAGGER),
            Cue.Rolled(THE_CHIEF, TOBIN, THE_CHIEFS_SWING.copy(outcome = Roll.Outcome.Hit), SCIMITAR),
            Cue.Rolled(THE_CHIEF, null, THE_CHIEFS_SWING.copy(outcome = Roll.Outcome.Failure)),
            Cue.Hurt(THE_CHIEF, 9, "Goblin Chief takes 9 slashing damage."),
            Cue.Lost(THE_CHIEF, "Goblin Chief's attack with Scimitar is lost: Tobin is down."),
        ).map(Made::of)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal chimes first at the old game's 1047 hertz`() {
        // Given: its first note alone sounds for 80ms, crossing nothing twice in each of its 1047 cycles a second
        val expected = (2 * 1047 * 0.08).toInt() / 10

        // When
        val firstNote = samplesOf(Made.Heal).take(SECOND * 8 / 100)
        val actual = firstNote.zipWithNext().count { (a, b) -> (a < 0f) != (b < 0f) } / 10

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each sound ends within two thirds of a second, as the old game's did`() {
        // Given
        val expected = listOf(true, true, true)

        // When
        val actual = Made.entries.map { samplesOf(it).size in 1..SECOND * 2 / 3 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss is silent until the die lands, 380ms in`() {
        // Given
        val expected = true to true

        // When
        val samples = samplesOf(Made.Miss)
        val actual = samples.take(SECOND * 38 / 100).all { it == 0f } to samples.drop(SECOND * 38 / 100).any { abs(it) > SILENCE }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal played on the board is heard once with the effects on`() {
        // Given: the heal's chime alone, played once on the Effects bus of a mixer of its own; it draws no noise, so it
        // sounds the same each time
        val accompaniment = anAccompaniment(effects)
        val expected = Mixer(effects.volume).also { it.play(Made.Heal.source(), Bus.Effects) }.render(SECOND).toList()

        // When
        accompaniment.cue(TOBIN_HEALED)
        scope.testScheduler.advanceUntilIdle()
        val actual = mixer.render(SECOND).toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast and a miss played on the board are heard with the effects on`() {
        // Given
        val accompaniment = anAccompaniment(effects)
        val expected = true to true

        // When
        accompaniment.cue(Cue.Cast(BRAM))
        val cast = tenthsHeard(10) > 0
        accompaniment.cue(Cue.Rolled(THE_CHIEF, TOBIN, THE_CHIEFS_SWING, SCIMITAR))
        val actual = cast to (tenthsHeard(10) > 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing made is heard with the effects off`() {
        // Given
        val accompaniment = anAccompaniment(effects.copy(effects = false))
        val expected = 0

        // When
        listOf(TOBIN_HEALED, Cue.Cast(BRAM), Cue.Rolled(THE_CHIEF, TOBIN, THE_CHIEFS_SWING, SCIMITAR)).forEach(accompaniment::cue)
        val actual = tenthsHeard(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing made is heard with the volume right down`() {
        // Given
        val accompaniment = anAccompaniment(effects)
        accompaniment.settle(effects.copy(volume = 0f))
        tenthsHeard(10) // a second for the volume to glide right down
        val expected = 0

        // When
        accompaniment.cue(TOBIN_HEALED)
        val actual = tenthsHeard(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal played after the run is left is not heard`() {
        // Given
        val accompaniment = anAccompaniment(effects)
        accompaniment.leave(walk)
        val expected = 0

        // When
        accompaniment.cue(TOBIN_HEALED)
        val actual = tenthsHeard(10)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val TOBIN = ActorId("companion-1")
        val BRAM = ActorId("companion-2")
        val SCIMITAR = Cue.Rolled.Attack("Scimitar", Cue.Rolled.Attack.Style.Melee)
        val DAGGER = Cue.Rolled.Attack("Throw Dagger", Cue.Rolled.Attack.Style.Ranged)
        val TOBIN_HEALED = Cue.Healed(TOBIN, 5, "Tobin regains 5 hit points.")
        const val SECOND = 48_000
        const val TENTH = 4_800
        const val SEED = 7
        const val SILENCE = 1e-6f
    }
}
