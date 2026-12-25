# `ui.audio`

The classes of `com.yonatankarp.reroll.ui.audio`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Accompaniment` {
        +cue(cue: Cue) Unit
        +follow(session: Session, begun: Boolean) Unit
        +leave(session: Session?) Unit
        +settle(next: SoundSettings) Unit
    }
    class `Accompanist` {
        <<interface>>
        +cue(cue: Cue)* Unit
        +follow(session: Session, begun: Boolean)* Unit
        +leave(session: Session?)* Unit
    }
    class `Biquad` {
        +frequency: Float
        +next(sample: Float) Float
    }
    class `Biquad.Kind` {
        <<enum>>
        LowPass
        HighPass
        BandPass
        +alpha(sine: Double, q: Float)* Double
        +numerator(cosine: Double, alpha: Double)* Triple#lt;Double, Double, Double#gt;
    }
    class `Biquad.Kind.BandPass` {
        +alpha(arg0: Double, arg1: Float) Double
        +numerator(arg0: Double, arg1: Double) Triple#lt;Double, Double, Double#gt;
    }
    class `Biquad.Kind.HighPass` {
        +alpha(arg0: Double, arg1: Float) Double
        +numerator(arg0: Double, arg1: Double) Triple#lt;Double, Double, Double#gt;
    }
    class `Biquad.Kind.LowPass` {
        +alpha(arg0: Double, arg1: Float) Double
        +numerator(arg0: Double, arg1: Double) Triple#lt;Double, Double, Double#gt;
    }
    class `Bus` {
        <<enum>>
        Ambience
        Music
        Effects
        Narration
        +ducked: Float
        +level: Float
    }
    class `Echo` {
        +next(sample: Float) Float
    }
    class `Fade` {
        +next() Float
        +still: Boolean
        +to(target: Float, seconds: Float) Unit
    }
    class `Glide` {
        +next() Float
        +target: Float
        +value: Float
    }
    class `Layer` {
        <<sealed interface>>
        +ended: Boolean
        +next()* Float
    }
    class `Layer.Bed` {
        +ended: Boolean
        +next() Float
        +swayFrequency(rate: Float, depth: Float) Unit
        +swayGain(rate: Float, depth: Float) Unit
    }
    class `Layer.Burst` {
        +ended: Boolean
        +next() Float
    }
    class `Layer.Ping` {
        +ended: Boolean
        +next() Float
    }
    class `Layer.Tone` {
        +ended: Boolean
        +next() Float
        +swayGain(rate: Float, depth: Float) Unit
    }
    class `Layer.Tone.Wave` {
        <<enum>>
        Sine
        Triangle
        +at(phase: Double)* Double
    }
    class `Layer.Tone.Wave.Sine` {
        +at(arg0: Double) Double
    }
    class `Layer.Tone.Wave.Triangle` {
        +at(arg0: Double) Double
    }
    class `LineSpeaker` {
        +close() Unit
        +feed(fill: Function1#lt;Int, FloatArray#gt;) Unit
    }
    class `Made` {
        <<enum>>
        Heal
        Cast
        Miss
        +of(cue: Cue)$ Made?
        +source(random: Random) Source
    }
    class `Made.Part` {
        <<sealed interface>>
        +at: Float
        +start(random: Random)* Made.Playing
    }
    class `Made.Part.Hiss` {
        <<data>>
        +at: Float
        +from: Float
        +kind: Biquad.Kind
        +length: Float
        +peak: Float
        +start(random: Random) Made.Playing
        +to: Float
    }
    class `Made.Part.Note` {
        <<data>>
        +at: Float
        +from: Float
        +length: Float
        +peak: Float
        +start(random: Random) Made.Playing
        +to: Float
    }
    class `Made.Playing` {
        +ended(frame: Int) Boolean
        +next(frame: Int) Float
    }
    class `Mixer` {
        +ASKED_KEPT: Int$
        +duck(bus: Bus, ducked: Boolean) Unit
        +fadeOut(voice: Mixer.Voice, seconds: Float) Unit
        +pause(voice: Mixer.Voice, paused: Boolean) Unit
        +play(source: Source, bus: Bus, gain: Float, fadeIn: Float, onEnd: Function0#lt;Unit#gt;) Mixer.Voice
        +render(frames: Int) FloatArray
        +volume(level: Float) Unit
    }
    class `Mixer.Voice` {
        ~bus: Bus
        ~fade: Fade
        ~gain: Float
        ~onEnd: Function0#lt;Unit#gt;
        ~paused: Boolean
        ~source: Source
        ~stopping: Boolean
    }
    class `Mood` {
        <<enum>>
        Explore
        Tension
        Combat
        None
        +of(ambience: Ambience, fighting: Boolean, ended: Boolean)$ Mood
        +track: String?
    }
    class `OggFlaw` {
        <<enum>>
        NotOgg
        NotOpus
        Damaged
        Truncated
        OtherStream
    }
    class `OggOpus` {
        <<sealed interface>>
    }
    class `OggOpus.Read` {
        +frames: Long
        +head: OpusHead
        +packets: List#lt;ByteArray#gt;
        +skipped: List#lt;OggFlaw#gt;
    }
    class `OggOpus.Refused` {
        <<data>>
        +flaw: OggFlaw
    }
    class `OpusDecoder` {
        <<interface>>
        +decode(packet: ByteArray, into: ShortArray)* Int
        +reset()* Unit
    }
    class `OpusHead` {
        +channels: Int
        +gain: Int
        +loudness: Float
        +parse(packet: ByteArray)$ OpusHead?
        +preSkip: Int
    }
    class `OpusSource` {
        +read(into: FloatArray, frames: Int) Int
    }
    class `SoundLine` {
        <<interface>>
        +release()* Unit
        +write(bytes: ByteArray)* Int
    }
    class `SoundSettings` {
        <<data>>
        +ambience: Boolean
        +effects: Boolean
        +music: Boolean
        +narration: Boolean
        +volume: Float
    }
    class `Soundscape` {
        +of(ambience: Ambience, random: Random)$ Soundscape?
        +read(into: FloatArray, frames: Int) Int
    }
    class `Source` {
        <<interface>>
        +read(into: FloatArray, frames: Int)* Int
    }
    class `Speaker` {
        <<interface>>
        +close()* Unit
    }
    class `Sting` {
        <<enum>>
        Page
        Victory
        Defeat
        Dice
        Hit
        Critical
        Down
        Step
        Turn
        Status
        Resist
        Legendary
        Lair
        FightBegun
        FightOver
        Rest
        Shop
        LevelUp
        Coins
        +between(before: Session?, after: Session, begun: Boolean)$ List#lt;Sting#gt;
        +gain: Float
        +of(cue: Cue)$ List#lt;Sting#gt;
        +sound: String
    }
    class `Sway` {
        +next() Float
    }
    class `Swell` {
        +ended: Boolean
        +next() Float
    }
    `Accompanist` <|.. `Accompaniment`
    `Biquad.Kind` <|-- `Biquad.Kind.BandPass`
    `Biquad.Kind` <|-- `Biquad.Kind.HighPass`
    `Biquad.Kind` <|-- `Biquad.Kind.LowPass`
    `Layer.Tone.Wave` <|-- `Layer.Tone.Wave.Sine`
    `Layer.Tone.Wave` <|-- `Layer.Tone.Wave.Triangle`
    `Layer` <|.. `Layer.Bed`
    `Layer` <|.. `Layer.Burst`
    `Layer` <|.. `Layer.Ping`
    `Layer` <|.. `Layer.Tone`
    `Made.Part` <|.. `Made.Part.Hiss`
    `Made.Part` <|.. `Made.Part.Note`
    `OggOpus` <|.. `OggOpus.Read`
    `OggOpus` <|.. `OggOpus.Refused`
    `Source` <|.. `OpusSource`
    `Source` <|.. `Soundscape`
    `Speaker` <|.. `LineSpeaker`
    `Accompaniment` --> `Mixer.Voice` : music, narrator, soundscape
    `Accompaniment` --> `Mixer` : mixer
    `Accompaniment` --> `Mood` : mood
    `Accompaniment` --> `OggOpus.Read` : tracks
    `Accompaniment` --> `OpusDecoder` : decoders
    `Accompaniment` --> `SoundSettings` : settings
    `Biquad` *-- `Biquad.Kind` : kind
    `Echo` --> `Biquad` : dull
    `Layer.Bed` --> `Biquad` : filter
    `Layer.Bed` --> `Sway` : frequencySway, gainSway
    `Layer.Burst` --> `Biquad` : filter
    `Layer.Burst` --> `Swell` : swell
    `Layer.Ping` --> `Swell` : swell
    `Layer.Tone` *-- `Layer.Tone.Wave` : wave
    `Layer.Tone` --> `Sway` : gainSway
    `LineSpeaker` --> `SoundLine` : first, reopen
    `Made.Part.Hiss` --> `Biquad.Kind` : kind
    `Made.Playing` --> `Swell` : swell
    `Made` *-- `Made.Part` : parts
    `Mixer.Voice` --> `Bus` : bus
    `Mixer.Voice` --> `Fade` : fade
    `Mixer.Voice` --> `Source` : source
    `Mixer` *-- `Mixer.Voice` : voices
    `Mixer` --> `Bus` : buses, mixed
    `Mixer` --> `Glide` : buses, master
    `OggOpus.Read` --> `OggFlaw` : skipped
    `OggOpus.Read` --> `OpusHead` : head
    `OggOpus.Refused` --> `OggFlaw` : flaw
    `OpusSource` --> `OggOpus.Read` : stream
    `OpusSource` --> `OpusDecoder` : decoder
    `Soundscape` --> `Echo` : stone
```
