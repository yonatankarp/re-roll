package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.Piece
import com.yonatankarp.reroll.tools.narration.SAMPLE_RATE
import com.yonatankarp.reroll.tools.narration.evenOut
import com.yonatankarp.reroll.tools.narration.groupSentences
import com.yonatankarp.reroll.tools.narration.piecesOf
import com.yonatankarp.reroll.tools.narration.readAloud
import com.yonatankarp.reroll.tools.narration.spokenText
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

// How a text is shaped for reading aloud: what it is said as, its pieces, their pauses and their edges.
class ReadAloudTest {
    @Test
    fun `game shorthand is read as it is said at the table`() {
        // Given
        val expected = mapOf(
            "Roll 2d6 + 3, then d20−1 against DC 15 and AC 12; 3 HP, 50 XP, a +1 sword." to
                "Roll 2 D 6 plus 3, then D 20 minus 1 against D C 15 and A C 12; 3 hit points, 50 X P, a plus 1 sword.",
            "1 gp, 5 sp and 2pp, 30 ft. away, 10 lb. of rope." to
                "1 gold piece, 5 silver pieces and 2 platinum pieces, 30 feet away, 10 pounds of rope.",
            "A rift in the wall" to "A rift in the wall",
        )

        // When
        val actual = expected.keys.associateWith(::spokenText)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `short sentences are read together, the first piece kept short and paragraphs paused for longer`() {
        // Given
        val long = "This sentence is long enough that it is read by itself, with nothing else beside it."
        val text = "It creaks.   Then it stops. $long\n\n  A second paragraph.\nShort.\n"
        val expected = listOf(Piece("It creaks. Then it stops.", 0.0), Piece(long, 0.35), Piece("A second paragraph. Short.", 0.7))

        // When
        val actual = piecesOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sentence just under sixty characters is read with the long one after it`() {
        // Given
        val opening = "The old manor stands at the end of a long road, its windows dark and its gate hanging open."
        val crow = "A crow watches from the high wall and does not fly off."
        val gate = "Beyond the gate the drive winds up between dead hedges toward the front door."
        val expected = listOf(Piece(opening, 0.0), Piece("$crow $gate", 0.35))

        // When
        val actual = piecesOf("$opening $crow $gate")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first piece has a room of its own`() {
        // Given
        val sentences = listOf("ab", "cd", "ef")
        val expected = listOf("ab", "cd ef")

        // When
        val actual = groupSentences(sentences, first = 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece loses its own silence, keeps a short tail, fades at the cuts and waits its pause`() {
        // Given
        val sound = FloatArray(1000) { 0.5f }
        val samples = FloatArray(500) + sound + FloatArray(5000)
        // 0.1 s of pause, the sound, then 0.06 s of what came after it.
        val pause = 2400
        val expectedSize = pause + 1000 + 1440
        val expectedPause = FloatArray(pause)
        val expectedCut = 0f
        val expectedPastTheFade = 0.5f

        // When
        val actual = evenOut(samples, SAMPLE_RATE, pause = 0.1)
        val actualPause = actual.copyOfRange(0, pause)
        val actualStart = actual[pause]
        val actualPastTheFade = actual[pause + 120]
        val actualEnd = actual.last()

        // Then
        assertEquals(expectedSize, actual.size)
        assertContentEquals(expectedPause, actualPause)
        assertEquals(expectedCut, actualStart)
        assertEquals(expectedPastTheFade, actualPastTheFade)
        assertEquals(expectedCut, actualEnd)
    }

    @Test
    fun `a sound that runs to the end of its piece still fades out`() {
        // Given
        val samples = FloatArray(500) + FloatArray(1000) { 0.5f }
        val expectedSize = 1000
        val expectedEnd = 0f

        // When
        val actual = evenOut(samples, SAMPLE_RATE, pause = 0.0)
        val actualEnd = actual.last()

        // Then
        assertEquals(expectedSize, actual.size)
        assertEquals(expectedEnd, actualEnd)
    }

    @Test
    fun `each piece goes to the voice port in turn, in the voice asked for, and comes back as one clip`() {
        // Given
        val text = "Dawn breaks over the hills.\n\nThe road is long."
        val expectedAsked = listOf("bf_emma: Dawn breaks over the hills.", "bf_emma: The road is long.")
        val expectedSize = SAMPLE_RATE * 2 + (0.7 * SAMPLE_RATE).roundToInt()
        val actualAsked = mutableListOf<String>()

        // When
        val actual = readAloud(text, "bf_emma") { piece, voice ->
            actualAsked += "$voice: $piece"
            FloatArray(SAMPLE_RATE) { 0.5f }
        }

        // Then
        assertEquals(expectedAsked, actualAsked)
        assertEquals(expectedSize, actual.size)
    }
}
