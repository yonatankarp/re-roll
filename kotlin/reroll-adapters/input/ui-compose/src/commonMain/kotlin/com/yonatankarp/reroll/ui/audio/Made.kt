package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Roll
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * A short sound of a fight's cue made in code from no file, as the old game made it: a heal's chime, a spell's shimmer
 * and a miss's whoosh, each of notes sliding in pitch and bursts of noise through a sweeping filter, every number the
 * old game's. Each is over within two thirds of a second.
 */
enum class Made(private val parts: List<Part>) {
    /** Three notes rising, a heal's chime. */
    Heal(listOf(1047f, 1319f, 1568f).mapIndexed { step, pitch -> Part.Note(pitch, pitch, step * 0.08f, 0.4f, 0.35f) }),

    /** Four notes rising over a hiss, a spell cast. */
    Cast(
        listOf(1319f, 1760f, 2093f, 2637f).mapIndexed { step, pitch -> Part.Note(pitch, pitch * 1.01f, step * 0.05f, 0.3f, 0.2f) } +
            Part.Hiss(Biquad.Kind.HighPass, 3000f, 7000f, 0f, 0.45f, 0.15f),
    ),

    /** A whoosh rising past the one missed, as the die lands. */
    Miss(listOf(Part.Hiss(Biquad.Kind.BandPass, 500f, 3500f, MISS_AT, 0.22f, 0.5f))),
    ;

    /** The sound, ready to play once, its noise drawn from [random]. */
    fun source(random: Random = Random.Default): Source {
        val playing = parts.map { it.start(random) }
        var frame = 0
        return Source { into, frames ->
            var wrote = 0
            while (wrote < frames && playing.any { !it.ended(frame) }) {
                val sample = playing.sumOf { it.next(frame).toDouble() }.toFloat()
                into[2 * wrote] = sample
                into[2 * wrote + 1] = sample
                frame += 1
                wrote += 1
            }
            wrote
        }
    }

    /** One part of a made sound, starting [at] seconds in. */
    internal sealed interface Part {
        val at: Float

        /** The part as it plays, sample by sample. */
        fun start(random: Random): Playing

        /** A sine note sliding from [from] to [to] hertz over [length] seconds, at [peak]. */
        data class Note(val from: Float, val to: Float, override val at: Float, val length: Float, val peak: Float) : Part {
            override fun start(random: Random): Playing {
                val swell = Swell(peak, NOTE_ATTACK, length)
                val slide = (to / from).toDouble().pow(1.0 / (length * RATE))
                val slid = (length * RATE).toInt()
                var pitch = from.toDouble()
                var phase = 0.0
                var played = 0
                return Playing((at * RATE).toInt(), swell) {
                    val sample = sin(2 * PI * phase)
                    phase = (phase + pitch / RATE) % 1.0
                    if (played++ < slid) pitch *= slide
                    sample.toFloat()
                }
            }
        }

        /** White noise through a [kind] filter sweeping from [from] to [to] hertz over [length] seconds, at [peak]. */
        data class Hiss(val kind: Biquad.Kind, val from: Float, val to: Float, override val at: Float, val length: Float, val peak: Float) : Part {
            override fun start(random: Random): Playing {
                val swell = Swell(peak, HISS_ATTACK, length)
                val filter = Biquad(kind, from, HISS_Q)
                val sweep = (to / from).toDouble().pow(1.0 / (length * RATE))
                val swept = (length * RATE).toInt()
                var frequency = from.toDouble()
                var played = 0
                return Playing((at * RATE).toInt(), swell) {
                    if (played++ < swept) frequency *= sweep
                    filter.frequency = frequency.toFloat()
                    filter.next(random.nextFloat() * 2 - 1)
                }
            }
        }
    }

    /** A part playing from frame [from], its [wave] at the level [swell] gives. */
    internal class Playing(private val from: Int, private val swell: Swell, private val wave: () -> Float) {
        /** Whether the part is over by [frame]. */
        fun ended(frame: Int): Boolean = frame >= from && swell.ended

        /** The part's sample at [frame]: nothing before it starts. */
        fun next(frame: Int): Float = if (frame < from || swell.ended) 0f else wave() * swell.next() * LEVEL
    }

    companion object {
        /** The sound [cue] makes as the board plays it, made in code: a heal or a rising, a spell cast, another fighter's attack missing. */
        fun of(cue: Cue): Made? = when (cue) {
            // A creature brought back sounds as the heal it is.
            is Cue.Healed, is Cue.Rose -> Heal
            is Cue.Cast -> Cast
            is Cue.Rolled -> Miss.takeIf { cue.attack != null && cue.roll.outcome == Roll.Outcome.Miss && !cue.roll.mine }
            is Cue.Hurt, is Cue.Gained, is Cue.Resisted, is Cue.Down, is Cue.Began, is Cue.Ended, is Cue.Turned,
            is Cue.Moved, is Cue.Legendary, is Cue.LegendaryResistance, is Cue.Lair, is Cue.Lost,
            -> null
        }
    }
}

/** How long into an attack's roll its miss sounds, as the die lands, as the old board timed it. */
private const val MISS_AT = 0.38f

private const val NOTE_ATTACK = 0.01f
private const val HISS_ATTACK = 0.005f
private const val HISS_Q = 1.5f

/**
 * The made sounds' level against the recorded stings': the old game played its recordings three times as loud as its
 * made sounds, and the stings play at half the volume here.
 */
private const val LEVEL = 0.5f / 3f
