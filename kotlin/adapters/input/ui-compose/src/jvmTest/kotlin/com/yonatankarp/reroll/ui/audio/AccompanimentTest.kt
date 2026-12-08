package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.ui.fixtures.Recordings
import com.yonatankarp.reroll.ui.fixtures.aRecordedWalk
import com.yonatankarp.reroll.ui.fixtures.aShortTone
import com.yonatankarp.reroll.ui.fixtures.aStereoChord
import com.yonatankarp.reroll.ui.fixtures.recordingOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// The old road with its wind and every stop's reading recorded, the game's own music and moments a short tone each,
// heard through the desktop's decoder. Each test hears one kind of sound alone, the others turned off.
class AccompanimentTest {
    private val dispatcher = StandardTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val mixer = Mixer(1f)
    private val nothing = SoundSettings(ambience = false, music = false, effects = false, narration = false)

    private fun anAccompaniment(
        settings: SoundSettings,
        recordings: Recordings = Recordings(mapOf(recordingOf("road") to aStereoChord())),
        gameSound: suspend (String) -> ByteArray? = { aShortTone() },
    ) = Accompaniment(mixer, recordings, gameSound, scope, dispatcher, settings)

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
        val accompaniment = anAccompaniment(nothing.copy(music = true, narration = true))
        accompaniment.follow(aRecordedWalk(), begun = true)
        heard()
        val expected = false

        // When
        accompaniment.leave()
        val actual = heard()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val TENTH = 4_800
        const val SILENCE = 1e-6f

        /** Bytes enough for the stream's heads but not its sound. */
        const val TORN = 120
    }
}
