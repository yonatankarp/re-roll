# `desktop`

The classes of `com.yonatankarp.reroll.desktop`, in `reroll-app/desktop`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `DesktopFolder` {
        +open() Unit
        +pickZip() ByteArray?
    }
    class `PreferencesFile` {
        +read() Preferences
        +write(preferences: Preferences) Unit
    }
    class `PreferencesKeeper` {
        +chosen(preferences: Preferences) Unit
        +kept: Preferences
        +quit(exit: Function0#lt;Unit#gt;) Unit
        +resized(width: Int, height: Int) Unit
    }
    class `RandomSeeds` {
        <<object>>
        +next() Seed
    }
    class `ScreenRoom` {
        +least() Dimension
        +opening(kept: Preferences.Window?) DpSize
    }
    class `SeenChaptersFile` {
        +markSeen(run: String, chapter: String) Unit
        +seen(run: String) Set#lt;String#gt;
    }
    class `ThisComputer` {
        +handOver(update: Update, bytes: ByteArray) Result#lt;Unit#gt;
        +platform: Platform?
        +sweep() Unit
        +version: Version
    }
    `ContentFolder` <|.. `DesktopFolder`
    `SeedSource` <|.. `RandomSeeds`
    `SeenChapters` <|.. `SeenChaptersFile`
    `ThisMachine` <|.. `ThisComputer`
```
