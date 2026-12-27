# `application.port.input.library`

The classes of `com.yonatankarp.reroll.application.port.input.library`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `BookSection` {
        <<data>>
        +anchor: String?
        +book: String
        +file: String
        +heading: String
        +section: String
    }
    class `LibraryBook` {
        <<data>>
        +id: String
        +licence: String?
        +sections: List#lt;LibraryBook.Section#gt;
        +title: String
    }
    class `LibraryBook.Section` {
        <<data>>
        +file: String
        +heading: String
        +path: List#lt;String#gt;
    }
    class `ListBooks` {
        <<interface>>
        +list()* List#lt;ShelvedBook#gt;
    }
    class `ReadSection` {
        <<interface>>
        +read(book: String, file: String, anchor: String?)* SectionText
        +readAloud(book: String, file: String, anchor: String?)* List#lt;String#gt;
    }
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
    class `SectionText` {
        <<sealed interface>>
    }
    class `SectionText.Readable` {
        <<data>>
        +markdown: String
    }
    class `SectionText.Unreadable` {
        <<data object>>
    }
    class `ShelvedBook` {
        <<sealed interface>>
        +id: String
    }
    class `ShelvedBook.Opened` {
        <<data>>
        +book: LibraryBook
        +id: String
    }
    class `ShelvedBook.Unopened` {
        <<data>>
        +id: String
        +why: String
    }
    `RulingText` <|.. `RulingText.Readable`
    `RulingText` <|.. `RulingText.Unreadable`
    `SectionText` <|.. `SectionText.Readable`
    `SectionText` <|.. `SectionText.Unreadable`
    `ShelvedBook` <|.. `ShelvedBook.Opened`
    `ShelvedBook` <|.. `ShelvedBook.Unopened`
    `LibraryBook` *-- `LibraryBook.Section` : sections
    `ShelvedBook.Opened` --> `LibraryBook` : book
```
