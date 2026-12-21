package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.ui.audio.Biquad.Kind.BandPass
import com.yonatankarp.reroll.ui.audio.Biquad.Kind.HighPass
import com.yonatankarp.reroll.ui.audio.Biquad.Kind.LowPass
import kotlin.random.Random

/**
 * The sound of a place, made as it plays and from no file: beds of looped noise through filters and held notes, some
 * slowly swaying, and short sounds (drips, crackles, clinks, thunder) at moments [random] picks, so nothing repeats;
 * cave and temple sounds ring in an [Echo]. Heard in both ears alike, and never ending by itself.
 */
internal class Soundscape private constructor(ambience: Ambience, private val random: Random) : Source {
    private class Placed(val layer: Layer, val ringing: Boolean)

    /** Something to make once [left] frames have gone, then again or not as [make] sets. */
    private class Timer(var left: Int, val make: () -> Unit) {
        var done = false
    }

    private val noise = FloatArray(NOISE_SECONDS * RATE) { random.nextFloat() * 2 - 1 }
    private val layers = mutableListOf<Placed>()
    private val timers = mutableListOf<Timer>()
    private val stone = Echo()

    init {
        compose(ambience)
    }

    override fun read(into: FloatArray, frames: Int): Int {
        for (frame in 0 until frames) {
            tick()
            var dry = 0f
            var ringing = 0f
            var ended = false
            for (placed in layers) {
                val sample = placed.layer.next()
                if (placed.ringing) ringing += sample else dry += sample
                ended = ended || placed.layer.ended
            }
            if (ended) layers.removeAll { it.layer.ended }
            val out = (dry + stone.next(ringing)).coerceIn(-1f, 1f)
            into[frame * 2] = out
            into[frame * 2 + 1] = out
        }
        return frames
    }

    private fun tick() {
        var fired = false
        for (index in timers.indices) {
            val timer = timers[index]
            timer.left -= 1
            if (timer.left > 0) continue
            timer.make()
            fired = true
        }
        if (fired) timers.removeAll { it.done }
    }

    private fun compose(ambience: Ambience) {
        when (ambience) {
            Ambience.Wind -> wind(1f)
            Ambience.Cave -> cave()
            Ambience.Town -> town()
            Ambience.Rain -> rain(heavy = false)
            Ambience.Storm -> storm()
            Ambience.Campfire -> campfire()
            Ambience.Sea -> sea()
            Ambience.Swamp -> swamp()
            Ambience.Temple -> temple()
            Ambience.Interior -> interior()
            Ambience.None -> Unit
        }
    }

    private fun wind(strength: Float) {
        bed(BandPass, 500f, 0.8f, 0.5f * strength).apply {
            swayFrequency(0.07f, 250f)
            swayGain(0.11f, 0.25f * strength)
        }
        bed(LowPass, 180f, 0.5f, 0.6f * strength).swayGain(0.05f, 0.25f * strength)
    }

    private fun cave() {
        tone(Layer.Tone.Wave.Sine, 55f, 0.12f)
        tone(Layer.Tone.Wave.Sine, 55.4f, 0.12f)
        tone(Layer.Tone.Wave.Sine, 82.6f, 0.05f)
        bed(LowPass, 220f, 0.7f, 0.35f).swayGain(0.04f, 0.15f)
        every(1_200, 4_500) {
            val pitch = between(1_100f, 2_200f)
            ping(pitch, pitch * 0.55f, 0.09f, between(0.15f, 0.35f), ringing = true)
        }
    }

    private fun town() {
        // Voices: bands of noise in the range of speech, each rising and falling at a talking pace.
        for ((band, rate) in listOf(450f to 3.1f, 800f to 4.3f, 1_300f to 5.2f, 2_000f to 3.7f)) {
            bed(BandPass, band, 3f, 0.25f).apply {
                swayGain(rate, 0.18f)
                swayFrequency(rate / 7, band * 0.15f)
            }
        }
        bed(LowPass, 300f, 0.5f, 0.2f)
        every(2_500, 8_000) {
            val pitch = between(2_400f, 3_600f)
            ping(pitch, pitch * 0.98f, 0.25f, between(0.05f, 0.12f))
        }
    }

    private fun rain(heavy: Boolean) {
        bed(BandPass, 2_500f, 0.4f, if (heavy) 0.6f else 0.4f)
        bed(HighPass, 6_000f, 0.5f, if (heavy) 0.2f else 0.12f)
        every(30, if (heavy) 90 else 160) {
            burst(BandPass, between(2_000f, 5_000f), 0.02f, between(0.1f, 0.35f))
        }
    }

    private fun storm() {
        rain(heavy = true)
        wind(0.8f)
        every(12_000, 30_000) {
            burst(LowPass, between(90f, 160f), between(2.5f, 5f), 1.2f)
            burst(LowPass, 500f, 0.4f, 0.5f)
        }
    }

    private fun campfire() {
        bed(LowPass, 350f, 0.6f, 0.5f).swayGain(0.3f, 0.15f)
        every(40, 350) { burst(HighPass, between(1_500f, 4_500f), between(0.004f, 0.02f), between(0.1f, 0.6f)) }
        every(1_500, 6_000) { burst(BandPass, between(600f, 1_200f), 0.06f, 0.8f) }
    }

    private fun sea() {
        // Swells: surf that rises and falls about every eight seconds, over a low roll.
        bed(LowPass, 900f, 0.6f, 0.3f).apply {
            swayGain(0.12f, 0.28f)
            swayFrequency(0.12f, 500f)
        }
        bed(LowPass, 160f, 0.5f, 0.45f).swayGain(0.06f, 0.2f)
        bed(HighPass, 5_000f, 0.5f, 0.04f)
        // A gull now and then: a high cry that falls away, and another just after.
        every(9_000, 25_000) {
            val pitch = between(1_500f, 2_000f)
            ping(pitch, pitch * 0.7f, 0.35f, 0.05f)
            later(380) { ping(pitch * 1.05f, pitch * 0.75f, 0.3f, 0.04f) }
        }
    }

    private fun swamp() {
        bed(LowPass, 250f, 0.6f, 0.25f)
        // Insects: a high band that pulses quickly, and slowly comes and goes.
        bed(BandPass, 4_200f, 8f, 0.12f).apply {
            swayGain(23f, 0.1f)
            swayFrequency(0.05f, 400f)
        }
        // Frogs: a few low croaks together.
        every(2_500, 7_000) {
            val pitch = between(110f, 170f)
            repeat(2 + random.nextInt(3)) { croak -> later(croak * 160) { ping(pitch * 1.3f, pitch, 0.12f, 0.25f) } }
        }
        // Something stirs the water.
        every(1_500, 5_000) { burst(LowPass, between(300f, 600f), 0.15f, 0.2f) }
    }

    private fun temple() {
        // A held drone on a fifth, and a far bell now and then, in a stone echo.
        for ((pitch, gain) in listOf(98f to 0.08f, 147f to 0.05f, 196f to 0.025f)) {
            tone(Layer.Tone.Wave.Triangle, pitch, gain).swayGain(0.03f + pitch / 10_000, gain * 0.5f)
        }
        bed(LowPass, 300f, 0.5f, 0.15f)
        every(14_000, 32_000) {
            val pitch = between(380f, 520f)
            for ((ratio, peak) in listOf(1f to 0.18f, 2.76f to 0.07f, 5.4f to 0.03f)) {
                ping(pitch * ratio, pitch * ratio * 0.995f, 4f, peak, ringing = true)
            }
        }
    }

    private fun interior() {
        // Room tone: a low hush, and the odd creak of wood or a shifting log.
        bed(LowPass, 140f, 0.5f, 0.35f)
        bed(BandPass, 600f, 0.5f, 0.03f)
        every(6_000, 18_000) {
            val pitch = between(180f, 320f)
            ping(pitch, pitch * between(0.8f, 1.2f), between(0.25f, 0.5f), 0.05f)
        }
        every(10_000, 30_000) { burst(BandPass, between(400f, 900f), 0.08f, 0.15f) }
    }

    // Each bed starts at its own point in the noise, so layers don't share a pattern.
    private fun bed(kind: Biquad.Kind, frequency: Float, q: Float, gain: Float): Layer.Bed =
        Layer.Bed(noise, random.nextInt(noise.size), Biquad(kind, frequency, q), gain).also { layers += Placed(it, false) }

    private fun tone(wave: Layer.Tone.Wave, pitch: Float, gain: Float): Layer.Tone =
        Layer.Tone(wave, pitch, gain).also { layers += Placed(it, false) }

    private fun burst(kind: Biquad.Kind, frequency: Float, length: Float, peak: Float) {
        layers += Placed(Layer.Burst(noise, random.nextInt(noise.size), Biquad(kind, frequency), length, peak), false)
    }

    private fun ping(from: Float, to: Float, length: Float, peak: Float, ringing: Boolean = false) {
        layers += Placed(Layer.Ping(from, to, length, peak), ringing)
    }

    /** Calls [make] again and again, [low] to [high] milliseconds apart, for as long as the soundscape plays. */
    private fun every(low: Int, high: Int, make: () -> Unit) {
        lateinit var timer: Timer
        timer = Timer(framesBetween(low, high)) {
            make()
            timer.left = framesBetween(low, high)
        }
        timers += timer
    }

    /** Calls [make] once, [after] milliseconds from now. */
    private fun later(after: Int, make: () -> Unit) {
        lateinit var timer: Timer
        timer = Timer(after * FRAMES_A_MILLISECOND) {
            make()
            timer.done = true
        }
        timers += timer
    }

    private fun framesBetween(low: Int, high: Int): Int = (between(low.toFloat(), high.toFloat()) * FRAMES_A_MILLISECOND).toInt()

    private fun between(low: Float, high: Float): Float = low + random.nextFloat() * (high - low)

    companion object {
        /** The sound of [ambience] at the moments [random] picks, or none for a place with no sound of its own. */
        fun of(ambience: Ambience, random: Random = Random.Default): Soundscape? =
            if (ambience == Ambience.None) null else Soundscape(ambience, random)

        private const val NOISE_SECONDS = 4
        private const val FRAMES_A_MILLISECOND = RATE / 1_000
    }
}
