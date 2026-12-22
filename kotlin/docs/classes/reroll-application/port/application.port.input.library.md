# `application.port.input.library`

The classes of `com.yonatankarp.reroll.application.port.input.library`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `RulingRef` {
        <<data>>
        +book: String
        +file: String
        +heading: String
    }
    class `RulingText` {
        <<sealed interface>>
    }
    class `RulingText.Readable` {
        <<data>>
        +markdown: String
    }
    class `RulingText.Unreadable` {
        <<data object>>
    }
    class `Rulings` {
        <<interface>>
        +on(book: String, section: String)* List#lt;RulingRef#gt;
        +read(ref: RulingRef)* RulingText
    }
    `RulingText` <|.. `RulingText.Readable`
    `RulingText` <|.. `RulingText.Unreadable`
```
