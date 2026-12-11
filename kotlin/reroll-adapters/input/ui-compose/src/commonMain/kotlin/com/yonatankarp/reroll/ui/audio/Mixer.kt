package com.yonatankarp.reroll.ui.audio

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel

/**
 * The game's sounds mixed into one, at [volume], from 0 to 1, for everything. Each sound plays on a [Bus] at a gain of
 * its own, fading in and out in a straight line; each bus is at its level, or ducked under something to be heard over
 * it, and every change of a bus or of the volume glides there. What the game asks is taken from any thread and carried
 * out at the start of the next [render], on the thread that renders, so a sound never changes halfway through a block;
 * only the newest [ASKED_KEPT] asks wait for it, so a mixer whose speakers have stopped asking holds no more.
 */
class Mixer(volume: Float) {
    /** A sound being played, to fade out, stop or pause. */
    class Voice internal constructor(
        internal val source: Source,
        internal val bus: Bus,
        internal val gain: Float,
        internal val onEnd: () -> Unit,
    ) {
        internal val fade = Fade(0f)
        internal var paused = false
        internal var stopping = false
    }

    // shortcut: once the speakers stop, the sound stays gone until the game is opened again; reopening them is owed.
    private val asked = Channel<() -> Unit>(ASKED_KEPT, BufferOverflow.DROP_OLDEST)
    private val voices = mutableListOf<Voice>()
    private val master = Glide(volume, MASTER_SECONDS)
    private val buses = Bus.entries.associateWith { Glide(it.level, BUS_SECONDS) }
    private var scratch = FloatArray(0)
    private var mixed = Bus.entries.associateWith { FloatArray(0) }

    /**
     * Plays [source] on [bus] at [gain], fading in over [fadeIn] seconds; [onEnd] is told, on the thread that renders,
     * when it ends or is stopped.
     */
    fun play(source: Source, bus: Bus, gain: Float = 1f, fadeIn: Float = 0f, onEnd: () -> Unit = {}): Voice {
        val voice = Voice(source, bus, gain, onEnd)
        ask {
            voice.fade.to(1f, fadeIn)
            voices += voice
        }
        return voice
    }

    /** Fades [voice] out over [seconds], then stops it. */
    fun fadeOut(voice: Voice, seconds: Float) = ask {
        voice.fade.to(0f, seconds)
        voice.stopping = true
    }

    /** Holds [voice] where it is while [paused], silent, and lets it go on after. */
    fun pause(voice: Voice, paused: Boolean) = ask { voice.paused = paused }

    /** Brings [bus] down to its ducked share while [ducked], and back up after. */
    fun duck(bus: Bus, ducked: Boolean) = ask { buses.getValue(bus).target = bus.level * if (ducked) bus.ducked else 1f }

    /** Sets the volume of everything, from 0 to 1. */
    fun volume(level: Float) = ask { master.target = level.coerceIn(0f, 1f) }

    /**
     * The next [frames] frames of everything playing, the left and right samples of each side by side, unclipped. A
     * sound that throws anything but an exception or a failed check of its own is ended, and what it threw is passed on.
     */
    fun render(frames: Int): FloatArray {
        while (true) asked.tryReceive().getOrNull()?.invoke() ?: break
        if (scratch.size < frames * 2) {
            scratch = FloatArray(frames * 2)
            mixed = Bus.entries.associateWith { FloatArray(frames * 2) }
        }
        mixed.values.forEach { it.fill(0f, 0, frames * 2) }
        for (voice in voices.toList()) {
            if (voice.paused) continue
            // A sound that cannot be played on ends there, and the rest play on, whether it threw an exception or failed
            // one of its own checks; anything else thrown is passed on once the sound is gone, for the speakers to judge.
            var failure: Throwable? = null
            val read = try {
                voice.source.read(scratch, frames)
            } catch (thrown: Throwable) {
                if (thrown !is Exception && thrown !is AssertionError) failure = thrown
                0
            }
            val into = mixed.getValue(voice.bus)
            for (frame in 0 until read) {
                val level = voice.fade.next() * voice.gain
                into[frame * 2] += scratch[frame * 2] * level
                into[frame * 2 + 1] += scratch[frame * 2 + 1] * level
            }
            if (read < frames || voice.stopping && voice.fade.still) {
                voices -= voice
                voice.onEnd()
            }
            failure?.let { throw it }
        }
        val out = FloatArray(frames * 2)
        for (frame in 0 until frames) {
            var left = 0f
            var right = 0f
            for ((bus, glide) in buses) {
                val level = glide.next()
                left += mixed.getValue(bus)[frame * 2] * level
                right += mixed.getValue(bus)[frame * 2 + 1] * level
            }
            val volume = master.next()
            out[frame * 2] = left * volume
            out[frame * 2 + 1] = right * volume
        }
        return out
    }

    private fun ask(change: () -> Unit) {
        asked.trySend(change)
    }

    internal companion object {
        /** The most asks kept waiting for the next block, far more than a block's worth of the game's changes. */
        const val ASKED_KEPT = 256

        // A change of volume settles within a fraction of a second; a bus ducks and comes back more slowly.
        private const val MASTER_SECONDS = 0.05f
        private const val BUS_SECONDS = 0.3f
    }
}
