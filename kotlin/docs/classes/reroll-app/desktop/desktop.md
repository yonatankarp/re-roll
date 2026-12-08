# `desktop`

The classes of `com.yonatankarp.reroll.desktop`, in `reroll-app/desktop`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `PreferencesFile` {
        +read() Preferences
        +write(preferences: Preferences) Unit
    }
    class `RandomSeeds` {
        <<object>>
        +next() Seed
    }
    class `ThisComputer` {
        +handOver(update: Update, bytes: ByteArray) Result#lt;Unit#gt;
        +platform: Platform?
        +sweep() Unit
        +version: Version
    }
    `SeedSource` <|.. `RandomSeeds`
    `ThisMachine` <|.. `ThisComputer`
```
