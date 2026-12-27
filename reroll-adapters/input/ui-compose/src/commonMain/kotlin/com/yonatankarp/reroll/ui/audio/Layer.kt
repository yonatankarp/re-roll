package com.yonatankarp.reroll.ui.audio

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** One part of a soundscape, sample by sample, in one channel: a bed held under it, or a short sound over it. */
internal sealed interface Layer {
    /** Whether the part has ended and is heard no more. */
    val ended: Boolean

    /** The part's next sample. */
    fun next(): Float

    /** Looped [noise], from [start], through [filter] at [gain], held as long as the soundscape plays. */
    class Bed(private val noise: FloatArray, start: Int, private val filter: Biquad, private val gain: Float) : Layer {
        private val centre = filter.frequency
        private var at = start
        private var frequencySway: Sway? = null
        private var gainSway: Sway? = null

        override val ended = false

        /** Moves the filter's frequency [depth] hertz either way, [rate] times a second. */
        fun swayFrequency(rate: Float, depth: Float) {
            frequencySway = Sway(rate, depth)
        }

        /** Moves the level [depth] either way, [rate] times a second. */
        fun swayGain(rate: Float, depth: Float) {
            gainSway = Sway(rate, depth)
        }

        override fun next(): Float {
            frequencySway?.let { filter.frequency = centre + it.next() }
            val sample = filter.next(noise[at])
            at = (at + 1) % noise.size
            return sample * (gain + (gainSway?.next() ?: 0f))
        }
    }

    /** A held note of [wave] at [pitch] hertz and [gain], as long as the soundscape plays. */
    class Tone(private val wave: Wave, private val pitch: Float, private val gain: Float) : Layer {
        /** The shape of a note's wave. */
        enum class Wave {
            /** The pure tone of a hum. */
            Sine {
                override fun at(phase: Double) = sin(2 * PI * phase)
            },

            /** A reedier tone, rising and falling in straight lines. */
            Triangle {
                override fun at(phase: Double) = when {
                    phase < QUARTER -> 4 * phase
                    phase < 3 * QUARTER -> 2 - 4 * phase
                    else -> 4 * phase - 4
                }
            },
            ;

            /** The wave's sample at [phase], from 0 to 1 through one cycle, starting at nothing on its way up. */
            abstract fun at(phase: Double): Double
        }

        private var phase = 0.0
        private var gainSway: Sway? = null

        override val ended = false

        /** Moves the level [depth] either way, [rate] times a second. */
        fun swayGain(rate: Float, depth: Float) {
            gainSway = Sway(rate, depth)
        }

        override fun next(): Float {
            val sample = wave.at(phase)
            phase = (phase + pitch / RATE) % 1.0
            return (sample * (gain + (gainSway?.next() ?: 0f))).toFloat()
        }
    }

    /** A short burst of [noise], from [start], through [filter], swelling to [peak] and gone by [length] seconds. */
    class Burst(
        private val noise: FloatArray,
        start: Int,
        private val filter: Biquad,
        length: Float,
        peak: Float,
    ) : Layer {
        private val swell = Swell(peak, BURST_ATTACK, length)
        private var at = start

        override val ended get() = swell.ended

        override fun next(): Float {
            val sample = filter.next(noise[at])
            at = (at + 1) % noise.size
            return sample * swell.next()
        }
    }

    /** A short note falling from [from] to [to] hertz over [length] seconds, like a drip or a clink, at [peak]. */
    class Ping(from: Float, to: Float, length: Float, peak: Float) : Layer {
        private val swell = Swell(peak, PING_ATTACK, length)
        private val frames = (length * RATE).toInt().coerceAtLeast(1)
        private val fall = (to / from).toDouble().pow(1.0 / frames)
        private var pitch = from.toDouble()
        private var frame = 0
        private var phase = 0.0

        override val ended get() = swell.ended

        override fun next(): Float {
            val sample = sin(2 * PI * phase)
            phase = (phase + pitch / RATE) % 1.0
            if (frame < frames) pitch *= fall
            frame += 1
            return (sample * swell.next()).toFloat()
        }
    }
}

private const val QUARTER = 0.25
private const val BURST_ATTACK = 0.003f
private const val PING_ATTACK = 0.004f
