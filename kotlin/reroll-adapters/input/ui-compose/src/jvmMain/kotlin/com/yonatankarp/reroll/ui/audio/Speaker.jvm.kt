package com.yonatankarp.reroll.ui.audio

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import kotlin.concurrent.thread

/**
 * The desktop's speakers, through Java's own sound: a line of 16-bit stereo at 48,000 frames a second, fed by a thread
 * of its own that asks for the next block each time the line has room for it. None when the system has no line to
 * give, as on a machine with no sound device; a line that fails while it plays, by throwing or by taking less than it
 * was given, falls silent, and a mix that fails is a moment of silence.
 */
actual fun openSpeaker(fill: (frames: Int) -> FloatArray): Speaker? {
    val format = AudioFormat(RATE.toFloat(), BITS, CHANNELS, true, false)
    val line = try {
        AudioSystem.getSourceDataLine(format).apply {
            open(format, BLOCK * BYTES_A_FRAME * BLOCKS_HELD)
            start()
        }
    } catch (_: LineUnavailableException) {
        return null
    } catch (_: IllegalArgumentException) {
        return null
    } catch (_: SecurityException) {
        return null
    }
    val speaker = LineSpeaker({ bytes -> line.write(bytes, 0, bytes.size) }, line::close)
    thread(isDaemon = true, name = "Re-roll sound") { speaker.feed(fill) }
    return speaker
}

/**
 * Speakers fed through [write], which takes a block of 16-bit sound and tells how many of its bytes it took, until
 * they are closed or the line fails, and then let go through [release].
 */
internal class LineSpeaker(private val write: (ByteArray) -> Int, private val release: () -> Unit) : Speaker {
    @Volatile
    private var open = true

    fun feed(fill: (frames: Int) -> FloatArray) {
        try {
            while (open) {
                val bytes = toPcm16(mixed(fill))
                // A line that takes less than a whole block has failed, or stopped, without saying so: it would
                // otherwise be fed as fast as the mix can be made.
                if (write(bytes) < bytes.size) break
            }
        } catch (_: RuntimeException) {
            // The line itself failed: the game goes on without sound.
            Unit
        } finally {
            release()
        }
    }

    // A mix that fails is a block of silence and the next block is asked for; a failing machine is not hidden.
    private fun mixed(fill: (frames: Int) -> FloatArray): FloatArray = try {
        fill(BLOCK)
    } catch (failure: Throwable) {
        if (failure is VirtualMachineError) throw failure
        FloatArray(BLOCK * CHANNELS)
    }

    override fun close() {
        open = false
    }
}

private const val BITS = 16
private const val CHANNELS = 2
private const val BYTES_A_FRAME = 4

// About 21 milliseconds a block, and four held, so a busy moment does not stutter and a change is heard within a tenth of a second.
private const val BLOCK = 1024
private const val BLOCKS_HELD = 4
