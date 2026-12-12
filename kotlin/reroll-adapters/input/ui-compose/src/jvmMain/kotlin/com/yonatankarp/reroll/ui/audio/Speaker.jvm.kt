package com.yonatankarp.reroll.ui.audio

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import kotlin.concurrent.thread

/**
 * The desktop's speakers, through Java's own sound: a line of 16-bit stereo at 48,000 frames a second, fed by a thread
 * of its own that asks for the next block each time the line has room for it. None when the system has no line to
 * give, as on a machine with no sound device; a line that fails while it plays, by throwing or by taking less than it
 * was given, as when its device is unplugged, is let go and another asked for in its place, and a mix that fails is a
 * moment of silence.
 */
actual fun openSpeaker(fill: (frames: Int) -> FloatArray): Speaker? {
    val speaker = LineSpeaker(desktopLine() ?: return null, ::desktopLine)
    thread(isDaemon = true, name = "Re-roll sound") { speaker.feed(fill) }
    return speaker
}

// The system's default line, opened and started, or none when it has none to give.
private fun desktopLine(): SoundLine? {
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
    return object : SoundLine {
        override fun write(bytes: ByteArray) = line.write(bytes, 0, bytes.size)

        override fun release() = line.close()
    }
}

/**
 * Speakers fed through [first] until it fails, which lets it go; while they are open, a line [reopen] gives is fed in
 * its place after each [rest], so the game is heard again once a device answers. Closed, they let their line go and
 * open no other.
 */
internal class LineSpeaker(
    private val first: SoundLine,
    private val reopen: () -> SoundLine?,
    private val rest: () -> Unit = { Thread.sleep(REOPEN_AFTER) },
) : Speaker {
    @Volatile
    private var open = true

    fun feed(fill: (frames: Int) -> FloatArray) {
        var line: SoundLine? = first
        while (true) {
            line?.let { play(it, fill) }
            if (!open) return
            rest()
            line = if (open) opened() else return
        }
    }

    // A system that fails while its devices change gives no line this time, and is asked again after the next rest.
    private fun opened(): SoundLine? = try {
        reopen()
    } catch (_: RuntimeException) {
        null
    }

    private fun play(line: SoundLine, fill: (frames: Int) -> FloatArray) {
        try {
            while (open) {
                val bytes = toPcm16(mixed(fill))
                // A line that takes less than a whole block has failed, or stopped, without saying so: it would
                // otherwise be fed as fast as the mix can be made.
                if (line.write(bytes) < bytes.size) break
            }
        } catch (_: RuntimeException) {
            // The line itself failed: another is asked for.
            Unit
        } finally {
            line.release()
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

// A line is asked for again a second after one fails: soon enough to be heard as a device comes back, seldom enough to
// cost nothing while none does.
private const val REOPEN_AFTER = 1000L
