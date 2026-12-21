package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.Recordings
import com.yonatankarp.reroll.ui.fixtures.aHush
import com.yonatankarp.reroll.ui.fixtures.aRecordedWalk
import com.yonatankarp.reroll.ui.fixtures.aShortTone
import com.yonatankarp.reroll.ui.fixtures.aStereoChord
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.recordingOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals

// The old road with its wind and every stop's reading recorded, the game's own music and moments a short tone each,
// heard through the desktop's decoder. Each test hears one kind of sound alone, the others turned off.
class AccompanimentTest {
    private val dispatcher = StandardTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val nothing = SoundSettings(ambience = false, music = false, effects = false, narration = false)

    // At the settings' own volume, as the game makes it, so settling on them changes nothing but what was asked.
    private val mixer = Mixer(nothing.volume)

    private fun anAccompaniment(
        settings: SoundSettings,
        recordings: Recordings = Recordings(mapOf(recordingOf("road") to aStereoChord())),
        gameSound: suspend (String) -> ByteArray? = { aShortTone() },
    ) = Accompaniment(mixer, recordings, gameSound, scope, dispatcher, settings)

    /** The root-mean-square level of the next half second. */
    private fun loudness(): Double {
        val samples = mixer.render(TENTH * 5)
        return sqrt(samples.sumOf { it.toDouble() * it } / samples.size)
    }

    /** Whether anything is heard in the next tenth of a second, once what was asked is read. */
    private fun heard(): Boolean {
        scope.testScheduler.advanceUntilIdle()
        return mixer.render(TENTH).any { abs(it) > SILENCE }
    }

    @Test
    fun `music plays under the scene`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(music = true))
        val expected = true

        // When
        accompaniment.follow(aRecordedWalk(), begun = true)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wind is heard behind the old road`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(ambience = true))
        val expected = true

        // When
        accompaniment.follow(aRecordedWalk(), begun = true)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ambience turned off fades the place away`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(ambience = true))
        accompaniment.follow(aRecordedWalk(), begun = true)
        heard()
        val expected = false

        // When
        accompaniment.settle(nothing)
        mixer.render(PAST_THE_PLACE_FADE)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the place is brought down under a reading and back up after it`() {
        // Given
        val accompaniment = anAccompaniment(
            nothing.copy(ambience = true, narration = true),
            recordings = Recordings(mapOf(recordingOf("road") to aHush())),
        )
        accompaniment.follow(aRecordedWalk(), begun = true)
        scope.testScheduler.advanceUntilIdle()
        mixer.render(PAST_THE_PLACE_FADE)
        val underTheReading = loudness()
        val expected = true

        // When
        accompaniment.settle(nothing.copy(ambience = true))
        mixer.render(TENTH * 3)
        val actual = loudness() > underTheReading * 2

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the place is brought down under a fight and back up after it`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(ambience = true))
        val road = aRecordedWalk()
        accompaniment.follow(road.copy(fight = aWalkInTheFight().combat), begun = true)
        scope.testScheduler.advanceUntilIdle()
        mixer.render(PAST_THE_PLACE_FADE)
        val underTheFight = loudness()
        val expected = true

        // When
        accompaniment.follow(road, begun = false)
        mixer.render(TENTH * 3)
        val actual = loudness() > underTheFight * 2

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the music is brought down under a reading and back up after it`() {
        // Given
        val accompaniment = anAccompaniment(
            nothing.copy(music = true, narration = true),
            recordings = Recordings(mapOf(recordingOf("road") to aHush())),
        )
        accompaniment.follow(aRecordedWalk(), begun = true)
        scope.testScheduler.advanceUntilIdle()
        mixer.render(PAST_THE_MUSIC_FADE)
        val underTheReading = loudness()
        val expected = true

        // When
        accompaniment.settle(nothing.copy(music = true))
        mixer.render(TENTH * 3)
        val actual = loudness() > underTheReading * 2

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight's music is not brought down under the fight`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(music = true))
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        scope.testScheduler.advanceUntilIdle()
        mixer.render(PAST_THE_MUSIC_FADE)
        val theScenesMusic = loudness()
        val expected = true

        // When
        accompaniment.follow(road.copy(fight = aWalkInTheFight().combat), begun = false)
        scope.testScheduler.advanceUntilIdle()
        mixer.render(PAST_THE_MUSIC_FADE)
        val actual = loudness() > theScenesMusic / 2

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the place comes back up once a reading has ended by itself`() {
        // Given
        val accompaniment = anAccompaniment(
            nothing.copy(ambience = true, narration = true),
            recordings = Recordings(mapOf(recordingOf("road") to aHush())),
        )
        accompaniment.follow(aRecordedWalk(), begun = true)
        scope.testScheduler.advanceUntilIdle()
        mixer.render(TO_THE_HUSH_S_LAST_HALF_SECOND)
        val underTheReading = loudness()
        val expected = true

        // When
        mixer.render(TENTH)
        scope.testScheduler.advanceUntilIdle()
        mixer.render(TENTH * 3)
        val actual = loudness() > underTheReading * 2

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `music turned off while its piece is still being read is not heard`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(music = true))
        val expected = false

        // When
        accompaniment.follow(aRecordedWalk(), begun = true)
        accompaniment.settle(nothing)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ambience turned off while its place is still being made is not heard`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(ambience = true))
        val expected = false

        // When
        accompaniment.follow(aRecordedWalk(), begun = true)
        accompaniment.settle(nothing)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the volume turned right down brings everything down within half a second`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(music = true))
        accompaniment.follow(aRecordedWalk(), begun = true)
        scope.testScheduler.advanceUntilIdle()
        mixer.render(PAST_THE_MUSIC_FADE)
        val atFullVolume = loudness()
        val expected = true

        // When
        accompaniment.settle(nothing.copy(music = true, volume = 0f))
        mixer.render(TENTH * 5)
        val actual = loudness() < atFullVolume / 100

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a moment's sound read after the run is left is not heard`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(effects = true))
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        val expected = false

        // When
        val fight = road.walkedTo("fight")
        accompaniment.follow(fight, begun = false)
        accompaniment.leave(fight)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is heard with every sound turned off`() {
        // Given
        val accompaniment = anAccompaniment(nothing)
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        val expected = false

        // When
        accompaniment.follow(road.walkedTo("fight"), begun = false)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page turns as the story comes to a new scene`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(effects = true))
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        val expected = true

        // When
        accompaniment.follow(road.walkedTo("fight"), begun = false)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blow played on the board is heard with the effects on`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(effects = true))
        accompaniment.follow(aRecordedWalk(), begun = true)
        val expected = true

        // When
        accompaniment.cue(THE_CHIEFS_WOUND)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blow played on the board is not heard with the effects off`() {
        // Given
        val accompaniment = anAccompaniment(nothing)
        accompaniment.follow(aRecordedWalk(), begun = true)
        val expected = false

        // When
        accompaniment.cue(THE_CHIEFS_WOUND)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the scene is read aloud from its recording`() {
        // Given
        val recordings = Recordings(mapOf(recordingOf("road") to aStereoChord()))
        val accompaniment = anAccompaniment(nothing.copy(narration = true), recordings)
        val expected = listOf(recordingOf("road")) to true

        // When
        accompaniment.follow(aRecordedWalk(), begun = true)
        val actual = recordings.asked to heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene with no recording is not read and the game goes on`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(narration = true), Recordings())
        val expected = false

        // When
        accompaniment.follow(aRecordedWalk(), begun = true)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged recording is not read and the game goes on`() {
        // Given
        val torn = aStereoChord().copyOf(TORN)
        val accompaniment = anAccompaniment(nothing.copy(narration = true), Recordings(mapOf(recordingOf("road") to torn)))
        val expected = false

        // When
        accompaniment.follow(aRecordedWalk(), begun = true)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a game sound that cannot be read is not heard and the game goes on`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(music = true, effects = true), gameSound = { error("No such sound") })
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        val expected = false

        // When
        accompaniment.follow(road.walkedTo("fight"), begun = false)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that stays in the scene stops its reading`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(narration = true))
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        heard()
        val expected = false

        // When
        accompaniment.follow(road.walkedTo("road"), begun = false)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `narration turned off stops the reading`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(narration = true))
        accompaniment.follow(aRecordedWalk(), begun = true)
        heard()
        val expected = false

        // When
        accompaniment.settle(nothing)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run left falls silent at once`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(ambience = true, music = true, narration = true))
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        heard()
        val expected = false

        // When
        accompaniment.leave(road)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run let go after another is loaded over it leaves the loaded run heard`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(ambience = true, music = true, narration = true))
        val left = aRecordedWalk()
        accompaniment.follow(left, begun = true)
        accompaniment.follow(aRecordedWalk(), begun = true)
        heard()
        val expected = true

        // When
        accompaniment.leave(left)
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEFS_WOUND = Cue.Hurt(ActorId("rearguard:chief-1"), 9, "Goblin Chief takes 9 slashing damage.")

        const val TENTH = 4_800

        /** A second and a half for the place's sound to fade, and a tenth more. */
        const val PAST_THE_PLACE_FADE = 76_800

        /** Two seconds for the music to fade in, and a tenth more. */
        const val PAST_THE_MUSIC_FADE = 100_800

        /** Four and a half seconds into the hush, a recording five seconds long. */
        const val TO_THE_HUSH_S_LAST_HALF_SECOND = 216_000
        const val SILENCE = 1e-6f

        /** Bytes enough for the stream's heads but not its sound. */
        const val TORN = 120
    }
}
