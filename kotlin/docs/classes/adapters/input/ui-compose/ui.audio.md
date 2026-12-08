# `ui.audio`

The classes of `com.yonatankarp.reroll.ui.audio`, in `adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Accompaniment` {
        +follow(session: Session, begun: Boolean) Unit
        +leave() Unit
        +settle(next: SoundSettings) Unit
    }
    class `Accompanist` {
        <<interface>>
        +follow(session: Session, begun: Boolean)* Unit
        +leave()* Unit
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
    class `Mixer` {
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
        None
        +of(ambience: Ambience, ended: Boolean)$ Mood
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
    class `SoundSettings` {
        <<data>>
        +ambience: Boolean
        +effects: Boolean
        +music: Boolean
        +narration: Boolean
        +volume: Float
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
        +between(before: Session?, after: Session, begun: Boolean)$ Sting?
        +sound: String
    }
    `Accompanist` <|.. `Accompaniment`
    `OggOpus` <|.. `OggOpus.Read`
    `OggOpus` <|.. `OggOpus.Refused`
    `Source` <|.. `OpusSource`
    `Accompaniment` --> `Mixer.Voice` : music, narrator
    `Accompaniment` --> `Mixer` : mixer
    `Accompaniment` --> `Mood` : mood
    `Accompaniment` --> `OggOpus.Read` : tracks
    `Accompaniment` --> `OpusDecoder` : decoders
    `Accompaniment` --> `SoundSettings` : settings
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
```
