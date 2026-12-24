# `ui.print`

The classes of `com.yonatankarp.reroll.ui.print`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Block` {
        <<sealed interface>>
    }
    class `Block.Section` {
        <<data>>
        +section: Sheet.Section
    }
    class `Block.Table` {
        <<data>>
        +columns: List#lt;Block.Table.Column#gt;
        +lines: List#lt;List#lt;String#gt;#gt;
        +title: String
    }
    class `Block.Table.Column` {
        <<data>>
        +head: String
        +share: Float
    }
    class `Ink` {
        <<data>>
        +height: Float
        +left: Float
        +text: String
        +top: Float
        +width: Float
    }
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
        +print(sheet: Sheet, scene: String?) Unit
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
    class `Printout` {
        <<data>>
        +abilities: List#lt;Sheet.Row#gt;
        +aside: List#lt;Block#gt;
        +beside: List#lt;Block#gt;
        +boxes: List#lt;Sheet.Row#gt;
        +fields: List#lt;Printout.Field#gt;
        +name: String
        +rest: List#lt;Block#gt;
        +tallies: List#lt;Tally#gt;
    }
    class `Printout.Field` {
        <<data>>
        +label: String
        +value: String
    }
    class `Tally` {
        <<data>>
        +counts: List#lt;Tally.Count#gt;
        +label: String
    }
    class `Tally.Count` {
        <<data>>
        +label: String
        +rings: Int
    }
    `Block` <|.. `Block.Section`
    `Block` <|.. `Block.Table`
    `Part` <|.. `Part.Across`
    `Part` <|.. `Part.Run`
    `Placed.Piece` <|.. `Placed.Piece.Heading`
    `Placed.Piece` <|.. `Placed.Piece.Row`
    `Placed.Piece` <|.. `Placed.Piece.Whole`
    `Block.Table` *-- `Block.Table.Column` : columns
    `PaperHolder` --> `Paper` : paper, shown
    `PaperHolder` --> `PrintCases` : cases
    `Placed` *-- `Placed.Column` : column
    `Placed` *-- `Placed.Piece` : piece
    `PrintCases` --> `PaperWay` : way
    `Printout` *-- `Printout.Field` : fields
    `Printout` --> `Block` : aside, beside, rest
    `Printout` --> `Tally` : tallies
    `Tally` *-- `Tally.Count` : counts
```
