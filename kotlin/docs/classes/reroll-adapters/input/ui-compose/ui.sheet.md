# `ui.sheet`

The classes of `com.yonatankarp.reroll.ui.sheet`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Mark` {
        <<enum>>
        Success
        Failure
        Hit
        Miss
        +glyph: Glyph
        +good: Boolean
        +word: String
    }
```
