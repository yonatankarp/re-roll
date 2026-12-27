package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.ui.fixtures.LONG_REST
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.Recordings
import com.yonatankarp.reroll.ui.fixtures.aHush
import com.yonatankarp.reroll.ui.fixtures.aRecordedWalk
import com.yonatankarp.reroll.ui.fixtures.aShortTone
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals

// Which of the game's own sounds a moment, or a fight on the page, asks for, and that the Music and Effects switches
// keep them unasked. Each sound is a short tone, and each name asked is kept in order, a name asked once only.
class MomentSoundsTest {
    private val dispatcher = StandardTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val nothing = SoundSettings(ambience = false, music = false, effects = false, narration = false)
    private val asked = mutableListOf<String>()

    private fun anAccompaniment(
        settings: SoundSettings,
        mixer: Mixer = Mixer(settings.volume),
        sounds: (String) -> ByteArray = { aShortTone() },
    ) = Accompaniment(
        mixer,
        Recordings(),
        { name ->
            asked += name
            sounds(name)
        },
        scope,
        dispatcher,
        settings,
    )

    /** The game's own sounds asked for, once what was asked is read. */
    private fun soundsAsked(): List<String> {
        scope.testScheduler.advanceUntilIdle()
        return asked.toList()
    }

    /** How loud the moment between [before] and [after] is heard, as the root-mean-square of its first tenth of a second. */
    private fun loudnessOf(before: Session, after: Session): Double {
        val mixer = Mixer(nothing.volume)
        val accompaniment = anAccompaniment(nothing.copy(effects = true), mixer)
        accompaniment.follow(before, begun = true)
        accompaniment.follow(after, begun = false)
        scope.testScheduler.advanceUntilIdle()
        val samples = mixer.render(TENTH)
        return sqrt(samples.sumOf { it.toDouble() * it } / samples.size)
    }

    @Test
    fun `the fight's music plays while a fight is on the page`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(music = true))
        val expected = listOf("music-combat")

        // When
        accompaniment.follow(aWalkInTheFight(), begun = true)
        val actual = soundsAsked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight's music gives way to the scene's once the fight is over`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(music = true))
        accompaniment.follow(aWalkInTheFight(), begun = true)
        val expected = listOf("music-combat", "music-explore")

        // When
        accompaniment.follow(aRecordedWalk(), begun = false)
        val actual = soundsAsked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no music is asked for once the story has ended`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(music = true))
        val expected = emptyList<String>()

        // When
        accompaniment.follow(aRecordedWalk(at = "home"), begun = true)
        val actual = soundsAsked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight's music fades in over the scene's rather than cutting in`() {
        // Given
        val mixer = Mixer(nothing.volume)
        val accompaniment = anAccompaniment(nothing.copy(music = true), mixer) { if (it == "music-combat") aShortTone() else aHush() }
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        scope.testScheduler.advanceUntilIdle()
        mixer.render(PAST_THE_MUSIC_FADE)
        accompaniment.follow(road.copy(fight = aWalkInTheFight().combat), begun = false)
        scope.testScheduler.advanceUntilIdle()
        val expected = true

        // When
        val asTheFightBegins = rootMeanSquare(mixer.render(TENTH))
        mixer.render(PAST_THE_MUSIC_FADE)
        val actual = asTheFightBegins < rootMeanSquare(mixer.render(TENTH)) / 4

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no fight music is asked for with the music off`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(effects = true))
        val expected = emptyList<String>()

        // When
        accompaniment.follow(aWalkInTheFight(), begun = true)
        val actual = soundsAsked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest taken at the camp is heard with the effects on`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(effects = true))
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        val expected = listOf("rest")

        // When
        accompaniment.follow(road.walkedTo("road").copy(answered = LONG_REST), begun = false)
        val actual = soundsAsked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest taken at the camp is not heard with the effects off`() {
        // Given
        val accompaniment = anAccompaniment(nothing)
        val road = aRecordedWalk()
        accompaniment.follow(road, begun = true)
        val expected = emptyList<String>()

        // When
        accompaniment.follow(road.walkedTo("road").copy(answered = LONG_REST), begun = false)
        val actual = soundsAsked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware bought at the stall rings the coins`() {
        // Given
        val accompaniment = anAccompaniment(nothing.copy(effects = true))
        accompaniment.follow(aWalkAtTamsStall(), begun = true)
        val expected = listOf("coins")

        // When
        accompaniment.follow(aWalkAtTamsStall("shop-after-buying").copy(taken = 1, answered = THE_DAGGER), begun = false)
        val actual = soundsAsked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the coins ring at under two thirds of a page's level`() {
        // Given
        val road = aRecordedWalk()
        val stall = aWalkAtTamsStall()
        val bought = aWalkAtTamsStall("shop-after-buying").copy(taken = 1, answered = THE_DAGGER)
        val expected = COINS_TO_PAGE

        // When
        val actual = loudnessOf(stall, bought) / loudnessOf(road, road.walkedTo("fight"))

        // Then
        assertEquals(expected, actual, absoluteTolerance = LEVEL_TOLERANCE)
    }

    @Test
    fun `a rest is heard at a page's level`() {
        // Given
        val road = aRecordedWalk()
        val expected = REST_TO_PAGE

        // When
        val actual = loudnessOf(road, road.walkedTo("road").copy(answered = LONG_REST)) / loudnessOf(road, road.walkedTo("fight"))

        // Then
        assertEquals(expected, actual, absoluteTolerance = LEVEL_TOLERANCE)
    }

    private fun rootMeanSquare(samples: FloatArray): Double = sqrt(samples.sumOf { it.toDouble() * it } / samples.size)

    private companion object {
        /** The dagger Tam sells, the ware the recorded purchase bought. */
        val THE_DAGGER = RecordedView.of("shop").shop.buy.first { it.name == "Dagger" }.option

        const val TENTH = 4_800

        /** Two seconds for the music to fade in, and a tenth more. */
        const val PAST_THE_MUSIC_FADE = 100_800

        /** A rest's level over a page's: both a moment's. */
        const val REST_TO_PAGE = 1.0

        /** The coins' level over a moment's: 0.315 over 0.5. */
        const val COINS_TO_PAGE = 0.63
        const val LEVEL_TOLERANCE = 0.01
    }
}
