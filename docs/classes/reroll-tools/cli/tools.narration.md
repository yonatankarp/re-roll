# `tools.narration`

The classes of `com.yonatankarp.reroll.tools.narration`, in `reroll-tools/cli`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ClipEncoder` {
        <<interface>>
        +encode(samples: FloatArray, out: Path)* Unit
    }
    class `FfmpegOpusEncoder` {
        +encode(samples: FloatArray, out: Path) Unit
    }
    class `KokoroSynthesizer` {
        +read(text: String, voice: String) FloatArray
    }
    class `ModelFile` {
        <<data>>
        +name: String
        +sha256: String
        +url: String
    }
    class `ModelFiles` {
        +ensure(file: ModelFile) Path
    }
    class `NarratedText` {
        <<data>>
        +scene: String
        +text: String
    }
    class `NarrationClip` {
        <<data>>
        +model: String
        +scene: String
        +seconds: Double
        +voice: String
    }
    class `NarrationPlan` {
        +keep: List#lt;String#gt;
        +listed: Map#lt;String, NarrationClip#gt;
        +make: Map#lt;String, NarratedText#gt;
        +stale: List#lt;String#gt;
    }
    class `Piece` {
        <<data>>
        +pause: Double
        +text: String
    }
    class `SpeechSynthesizer` {
        <<interface>>
        +read(text: String, voice: String)* FloatArray
    }
    `ClipEncoder` <|.. `FfmpegOpusEncoder`
    `SpeechSynthesizer` <|.. `KokoroSynthesizer`
    `KokoroSynthesizer` --> `ModelFiles` : files
    `NarrationPlan` --> `NarratedText` : make
    `NarrationPlan` --> `NarrationClip` : listed
```
