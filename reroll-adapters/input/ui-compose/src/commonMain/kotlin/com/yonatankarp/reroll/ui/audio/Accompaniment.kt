package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.ReadSound
import com.yonatankarp.reroll.application.port.input.sound.Sound
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * The sound of a run, played into [mixer] as the player's [settings] allow: the sound of the place the scene stands in,
 * crossfading from one place to the next; the music the scene's mood asks for,
 * crossfading from one piece to the next and looped; a short sound for each moment, and for each of a fight's cues as the
 * board plays it; and, with narration on, each new
 * scene read aloud from its recording, read through [readSound], the ambience and the music ducked under it (the ambience
 * under a fight too), stopped
 * by the next answer and started again only by a new scene. The game's own sounds are read by [gameSound], by name,
 * and every sound is decoded through a decoder [decoders] makes for its channels. What it reads it reads in [scope]
 * on [worker], off the thread that draws; it is told what happens on the thread [scope] works on. A sound that is
 * missing, damaged, or cannot be decoded on this platform is not heard, and nothing else changes.
 */
class Accompaniment(
    private val mixer: Mixer,
    private val readSound: ReadSound,
    private val gameSound: suspend (String) -> ByteArray?,
    private val scope: CoroutineScope,
    private val worker: CoroutineContext,
    settings: SoundSettings,
    private val decoders: (Int) -> OpusDecoder? = ::opusDecoder,
) : Accompanist {
    private var settings = settings
    private var session: Session? = null
    private var place = Ambience.None
    private var soundscape: Mixer.Voice? = null
    private var placeAsked = 0
    private var mood = Mood.None
    private var music: Mixer.Voice? = null
    private var musicAsked = 0
    private var reading: SoundPath? = null
    private var narrator: Mixer.Voice? = null
    private var narrationAsked = 0
    private var answered = 0
    private val tracks = mutableMapOf<String, OggOpus.Read?>()

    override fun follow(session: Session, begun: Boolean) {
        val stings = Sting.between(this.session, session, begun)
        this.session = session
        if (settings.effects) stings.forEach(::play)
        apply()
    }

    override fun cue(cue: Cue) {
        if (!settings.effects) return
        Sting.of(cue).forEach(::play)
        Made.of(cue)?.let { made -> if (session != null) mixer.play(made.source(), Bus.Effects) }
    }

    /** Plays on as [next] now says. */
    fun settle(next: SoundSettings) {
        settings = next
        mixer.volume(next.volume)
        apply()
    }

    override fun leave(session: Session?) {
        // The very session, not an equal one: a save loaded over its own run brings an equal session.
        if (session !== this.session) return
        this.session = null
        playPlace(Ambience.None, AT_ONCE)
        playMood(Mood.None, AT_ONCE)
        read(null)
        duck()
    }

    private fun apply() {
        val now = session ?: return
        playPlace(if (settings.ambience) now.ambience else Ambience.None, PLACE_FADE)
        playMood(if (settings.music) Mood.of(now.ambience, fighting = now.combat != null, ended = now.ended != null) else Mood.None, MUSIC_FADE)
        // Any answer stops the narrator; only a new scene starts it again.
        if (now.inputs.size != answered) {
            answered = now.inputs.size
            stopNarrator()
        }
        read(now.reading.takeIf { settings.narration && now.scene != null })
        duck()
    }

    private fun playPlace(next: Ambience, fade: Float) {
        if (next == place) return
        place = next
        soundscape?.let { mixer.fadeOut(it, fade) }
        soundscape = null
        val asked = ++placeAsked
        // A place's noise is made off the thread that draws; one made after another place was asked for is not heard.
        quietly {
            val made = withContext(worker) { Soundscape.of(next) } ?: return@quietly
            if (asked == placeAsked) soundscape = mixer.play(made, Bus.Ambience, fadeIn = fade)
        }
    }

    private fun playMood(next: Mood, fade: Float) {
        if (next == mood) return
        mood = next
        music?.let { mixer.fadeOut(it, fade) }
        music = null
        val asked = ++musicAsked
        val track = next.track ?: return
        quietly {
            val stream = ownSound(track) ?: return@quietly
            val source = sourceOf(stream, looping = true) ?: return@quietly
            if (asked == musicAsked) music = mixer.play(source, Bus.Music, fadeIn = fade)
        }
    }

    private fun play(sting: Sting) = quietly {
        val stream = ownSound(sting.sound) ?: return@quietly
        val source = sourceOf(stream, looping = false) ?: return@quietly
        if (session != null) mixer.play(source, Bus.Effects, gain = sting.gain)
    }

    // A recording asked again goes on as it is; any other is read from its start, or silence is.
    private fun read(path: SoundPath?) {
        if (path == reading) return
        reading = path
        stopNarrator()
        path ?: return
        val asked = narrationAsked
        quietly {
            val stream = streamOf(withContext(worker) { readSound(path) }.bytes) ?: return@quietly
            val source = sourceOf(stream, looping = false) ?: return@quietly
            if (asked != narrationAsked) return@quietly
            lateinit var voice: Mixer.Voice
            voice = mixer.play(source, Bus.Narration, onEnd = { scope.launch { if (narrator === voice) stopNarrator() } })
            narrator = voice
            duck()
        }
    }

    private fun stopNarrator() {
        narrationAsked += 1
        narrator?.let { mixer.fadeOut(it, AT_ONCE) }
        narrator = null
        duck()
    }

    // The ambience is brought down under a fight or a reading, the music under a reading only, so a fight is heard over its place.
    private fun duck() {
        mixer.duck(Bus.Ambience, session?.combat != null || narrator != null)
        mixer.duck(Bus.Music, narrator != null)
    }

    // The game's own sounds are read once each.
    private suspend fun ownSound(name: String): OggOpus.Read? =
        tracks.getOrPut(name) { streamOf(withContext(worker) { gameSound(name) }) }

    private suspend fun streamOf(bytes: ByteArray?): OggOpus.Read? = bytes?.let {
        when (val read = withContext(worker) { readOggOpus(it) }) {
            is OggOpus.Read -> read
            is OggOpus.Refused -> null
        }
    }

    private fun sourceOf(stream: OggOpus.Read, looping: Boolean): Source? =
        decoders(stream.head.channels)?.let { OpusSource(stream, it, looping) }

    // A sound that cannot be read or played is not heard, and the game goes on.
    private fun quietly(job: suspend () -> Unit) {
        scope.launch {
            try {
                job()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
            }
        }
    }

    /** The bytes of a sound found, or none for one that is missing. */
    private val Sound.bytes: ByteArray?
        get() = when (this) {
            is Sound.Found -> bytes
            Sound.Missing -> null
        }

    private companion object {
        const val PLACE_FADE = 1.5f
        const val MUSIC_FADE = 2f
        const val AT_ONCE = 0f
    }
}
