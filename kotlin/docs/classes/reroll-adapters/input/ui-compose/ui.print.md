# `ui.print`

The classes of `com.yonatankarp.reroll.ui.print`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Paper` {
        <<data>>
        +notice: Notice?
        +official: Boolean
        +working: Boolean
    }
    class `PaperHolder` {
        +fill(sheet: Sheet) Unit
        +look() Unit
        +paper: StateFlow#lt;Paper#gt;
        +print(sheet: Sheet) Unit
    }
    class `PaperWay` {
        <<enum>>
        PrintOrSave
        ShareOrPrint
        +description(title: String) String
        +label: String
    }
    class `Part` {
        <<sealed interface>>
    }
    class `Part.Across` {
        <<data>>
        +height: Int
    }
    class `Part.Run` {
        <<data>>
        +heading: Int
        +rows: List#lt;Int#gt;
    }
    class `Pieces.Across` {
        +heading(continued: Boolean) Placeable?
        +part: Part.Across
        +row(row: Int) Placeable?
        +whole: Placeable
    }
    class `Pieces.Run` {
        +heading(continued: Boolean) Placeable
        +part: Part.Run
        +row(row: Int) Placeable
        +whole: Placeable?
    }
    class `Placed` {
        <<data>>
        +column: Placed.Column
        +page: Int
        +piece: Placed.Piece
        +top: Int
    }
    class `Placed.Column` {
        <<enum>>
        Across
        Left
        Right
    }
    class `Placed.Piece` {
        <<sealed interface>>
        +part: Int
    }
    class `Placed.Piece.Heading` {
        <<data>>
        +continued: Boolean
        +part: Int
    }
    class `Placed.Piece.Row` {
        <<data>>
        +part: Int
        +row: Int
    }
    class `Placed.Piece.Whole` {
        <<data>>
        +part: Int
    }
    class `PrintCases` {
        +fill: FillOfficialSheet
        +find: FindOfficialSheet
        +print: PrintSheet
        +way: PaperWay
    }
    `Part` <|.. `Part.Across`
    `Part` <|.. `Part.Run`
    `Pieces` <|.. `Pieces.Across`
    `Pieces` <|.. `Pieces.Run`
    `Placed.Piece` <|.. `Placed.Piece.Heading`
    `Placed.Piece` <|.. `Placed.Piece.Row`
    `Placed.Piece` <|.. `Placed.Piece.Whole`
    `PaperHolder` --> `Paper` : paper, shown
    `PaperHolder` --> `PrintCases` : cases
    `Pieces.Across` --> `Part.Across` : part
    `Pieces.Run` --> `Part.Run` : part
    `Placed` *-- `Placed.Column` : column
    `Placed` *-- `Placed.Piece` : piece
    `PrintCases` --> `PaperWay` : way
```
