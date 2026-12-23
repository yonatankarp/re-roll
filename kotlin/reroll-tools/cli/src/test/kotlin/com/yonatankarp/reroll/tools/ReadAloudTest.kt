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

// The read-aloud shaping of engine/shell/read-aloud.ts, whose numbers these are.
class ReadAloudTest {
    @Test
    fun `game shorthand is read as it is said at the table`() {
        assertEquals(
            "Roll 2 D 6 plus 3, then D 20 minus 1 against D C 15 and A C 12; 3 hit points, 50 X P, a plus 1 sword.",
            spokenText("Roll 2d6 + 3, then d20−1 against DC 15 and AC 12; 3 HP, 50 XP, a +1 sword."),
        )
        assertEquals(
            "1 gold piece, 5 silver pieces and 2 platinum pieces, 30 feet away, 10 pounds of rope.",
            spokenText("1 gp, 5 sp and 2pp, 30 ft. away, 10 lb. of rope."),
        )
        assertEquals("A rift in the wall", spokenText("A rift in the wall"))
    }

    @Test
    fun `short sentences are read together, the first piece kept short and paragraphs paused for longer`() {
        val long = "This sentence is long enough that it is read by itself, with nothing else beside it."

        assertEquals(
            listOf(Piece("It creaks. Then it stops.", 0.0), Piece(long, 0.35), Piece("A second paragraph. Short.", 0.7)),
            piecesOf("It creaks.   Then it stops. $long\n\n  A second paragraph.\nShort.\n"),
        )
        assertEquals(listOf("ab", "cd ef"), groupSentences(listOf("ab", "cd", "ef"), first = 3))
    }

    @Test
    fun `a piece loses its own silence, keeps a short tail, fades at the cuts and waits its pause`() {
        val sound = FloatArray(1000) { 0.5f }
        val samples = FloatArray(500) + sound + FloatArray(5000)

        val out = evenOut(samples, SAMPLE_RATE, pause = 0.1)

        // 0.1 s of pause, the sound, then 0.06 s of what came after it.
        assertEquals(2400 + 1000 + 1440, out.size)
        assertContentEquals(FloatArray(2400), out.copyOfRange(0, 2400))
        assertEquals(0f, out[2400])
        assertEquals(0.5f, out[2400 + 120])
        assertEquals(0f, out.last())
    }

    @Test
    fun `each piece goes to the voice port in turn, in the voice asked for, and comes back as one clip`() {
        val asked = mutableListOf<String>()

        val clip = readAloud("Dawn breaks over the hills.\n\nThe road is long.", "bf_emma") { text, voice ->
            asked += "$voice: $text"
            FloatArray(SAMPLE_RATE) { 0.5f }
        }

        assertEquals(listOf("bf_emma: Dawn breaks over the hills.", "bf_emma: The road is long."), asked)
        assertEquals(SAMPLE_RATE * 2 + (0.7 * SAMPLE_RATE).roundToInt(), clip.size)
    }
}
