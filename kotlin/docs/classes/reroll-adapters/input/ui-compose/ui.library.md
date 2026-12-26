# `ui.library`

The classes of `com.yonatankarp.reroll.ui.library`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `LibraryCases` {
        +list: ListBooks
        +read: ReadSection
        +rulings: Rulings
    }
    class `LibraryHolder` {
        +closeSection() Unit
        +openBook(id: String) Unit
        +read(section: LibraryBook.Section) Unit
        +retry() Unit
        +ruling(ref: RulingRef) RulingText
        +screen: StateFlow#lt;LibraryScreen#gt;
        +search(query: String) Unit
    }
    class `LibraryScreen` {
        <<sealed interface>>
    }
    class `LibraryScreen.Failed` {
        <<data>>
        +attempt: Int
        +notice: Notice
    }
    class `LibraryScreen.Listed` {
        <<data>>
        +book: LibraryBook?
        +books: List#lt;LibraryBook#gt;
        +found: List#lt;LibraryBook.Section#gt;
        +open: String?
        +query: String
        +reading: LibraryScreen.Reading?
        +unopened: List#lt;ShelvedBook.Unopened#gt;
    }
    class `LibraryScreen.Listing` {
        <<data object>>
    }
    class `LibraryScreen.Reading` {
        <<data>>
        +book: String
        +rulings: List#lt;RulingRef#gt;
        +section: LibraryBook.Section
        +text: SectionText?
        +title: String
    }
    class `PageBlock` {
        <<sealed interface>>
    }
    class `PageBlock.Cell` {
        <<data>>
        +runs: List#lt;PageBlock.Run#gt;
    }
    class `PageBlock.Heading` {
        <<data>>
        +text: String
    }
    class `PageBlock.Item` {
        <<data>>
        +runs: List#lt;PageBlock.Run#gt;
    }
    class `PageBlock.Paragraph` {
        <<data>>
        +runs: List#lt;PageBlock.Run#gt;
    }
    class `PageBlock.Run` {
        <<data>>
        +bold: Boolean
        +italic: Boolean
        +text: String
    }
    class `PageBlock.Table` {
        <<data>>
        +header: List#lt;PageBlock.Cell#gt;
        +rows: List#lt;List#lt;PageBlock.Cell#gt;#gt;
    }
    `LibraryScreen` <|.. `LibraryScreen.Failed`
    `LibraryScreen` <|.. `LibraryScreen.Listed`
    `LibraryScreen` <|.. `LibraryScreen.Listing`
    `PageBlock` <|.. `PageBlock.Heading`
    `PageBlock` <|.. `PageBlock.Item`
    `PageBlock` <|.. `PageBlock.Paragraph`
    `PageBlock` <|.. `PageBlock.Table`
    `LibraryHolder` --> `LibraryCases` : cases
    `LibraryHolder` --> `LibraryScreen` : screen, shown
    `LibraryScreen.Listed` --> `LibraryScreen.Reading` : reading
    `PageBlock.Cell` --> `PageBlock.Run` : runs
    `PageBlock.Item` --> `PageBlock.Run` : runs
    `PageBlock.Paragraph` --> `PageBlock.Run` : runs
    `PageBlock.Table` --> `PageBlock.Cell` : header, rows
```
