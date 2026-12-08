package com.yonatankarp.reroll.ui.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * A two-pole filter of the sound passing through it, letting through what lies below, above or around its [frequency],
 * shaped by [q]; the frequency may be moved as it plays.
 */
internal class Biquad(private val kind: Kind, frequency: Float, private val q: Float = DEFAULT_Q) {
    /** What a filter lets through, and how its Q shapes it. */
    enum class Kind {
        /** What lies below the frequency, peaking there by the Q in decibels. */
        LowPass {
            override fun alpha(sine: Double, q: Float) = sine / (2 * 10.0.pow(q / DECIBELS))
            override fun numerator(cosine: Double, alpha: Double) =
                Triple((1 - cosine) / 2, 1 - cosine, (1 - cosine) / 2)
        },

        /** What lies above the frequency, peaking there by the Q in decibels. */
        HighPass {
            override fun alpha(sine: Double, q: Float) = sine / (2 * 10.0.pow(q / DECIBELS))
            override fun numerator(cosine: Double, alpha: Double) =
                Triple((1 + cosine) / 2, -(1 + cosine), (1 + cosine) / 2)
        },

        /** A band around the frequency, as narrow as the Q is high, at its full level at the frequency itself. */
        BandPass {
            override fun alpha(sine: Double, q: Float) = sine / (2 * q)
            override fun numerator(cosine: Double, alpha: Double) = Triple(alpha, 0.0, -alpha)
        },
        ;

        /** The width term at a frequency whose angle has [sine]. */
        abstract fun alpha(sine: Double, q: Float): Double

        /** The three feed-forward terms, before they are scaled. */
        abstract fun numerator(cosine: Double, alpha: Double): Triple<Double, Double, Double>
    }

    /** The frequency the filter turns on, in hertz, kept within what the rate can carry. */
    var frequency = frequency
        set(value) {
            if (value == field) return
            field = value
            tune()
        }

    private var b0 = 0.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    init {
        tune()
    }

    /** The filtered sample for the next one in, [sample]. */
    fun next(sample: Float): Float {
        val out = b0 * sample + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1
        x1 = sample.toDouble()
        y2 = y1
        y1 = out
        return out.toFloat()
    }

    private fun tune() {
        val angle = 2 * PI * frequency.coerceIn(LOWEST, RATE / 2f - 1f) / RATE
        val cosine = cos(angle)
        val alpha = kind.alpha(sin(angle), q)
        val (n0, n1, n2) = kind.numerator(cosine, alpha)
        val a0 = 1 + alpha
        b0 = n0 / a0
        b1 = n1 / a0
        b2 = n2 / a0
        a1 = -2 * cosine / a0
        a2 = (1 - alpha) / a0
    }

    private companion object {
        const val DEFAULT_Q = 1f
        const val DECIBELS = 20.0
        const val LOWEST = 1f
    }
}
