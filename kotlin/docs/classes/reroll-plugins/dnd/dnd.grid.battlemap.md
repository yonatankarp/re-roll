# `dnd.grid.battlemap`

The classes of `com.yonatankarp.reroll.dnd.grid.battlemap`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Battlemap` {
        ~monsterStarts: List#lt;Square#gt;
        +of(columns: Int, rows: Int, codes: List#lt;String#gt;, party: List#lt;Square#gt;, monsters: List#lt;Square#gt;, picture: Picture?)$ Battlemap.Result
        +picture: Picture?
        +place(party: List#lt;ActorId#gt;, monsters: List#lt;ActorId#gt;) Placement
        +terrain: Terrain
    }
    class `Battlemap.Finding` {
        <<sealed interface>>
    }
    class `Battlemap.Finding.ColumnsOutOfRange` {
        <<data>>
        +columns: Int
    }
    class `Battlemap.Finding.MonstersOutOfReach` {
        <<data object>>
    }
    class `Battlemap.Finding.NoStarts` {
        <<data>>
        +side: Battlemap.Side
    }
    class `Battlemap.Finding.RowsOutOfRange` {
        <<data>>
        +rows: Int
    }
    class `Battlemap.Finding.StartNotOpen` {
        <<data>>
        +side: Battlemap.Side
        +square: Square
    }
    class `Battlemap.Finding.UnknownCode` {
        <<data>>
        +row: Int
    }
    class `Battlemap.Finding.WrongRowCount` {
        <<data>>
        +rows: Int
        +written: Int
    }
    class `Battlemap.Finding.WrongRowLength` {
        <<data>>
        +columns: Int
        +row: Int
        +written: Int
    }
    class `Battlemap.Result` {
        <<sealed interface>>
    }
    class `Battlemap.Result.Built` {
        +battlemap: Battlemap
    }
    class `Battlemap.Result.Refused` {
        +findings: List#lt;Battlemap.Finding#gt;
    }
    class `Battlemap.Side` {
        <<enum>>
        Party
        Monsters
    }
    class `Picture` {
        <<data>>
        value Id(name: String)
        +corner: Square
        +id: Picture.Id
        +of(image: String, crop: Picture.Crop, columns: Int, rows: Int)$ Picture
    }
    class `Picture.Crop` {
        <<data>>
        +height: Int
        +width: Int
        +x: Int
        +y: Int
    }
    class `Placement` {
        +grid: GridSize
        ~onMap(grid: GridSize, ids: List#lt;ActorId#gt;, starts: List#lt;Square#gt;, taken: Set#lt;Square#gt;)$ Map#lt;ActorId, Square#gt;
        +parse(grid: GridSize, positions: Map#lt;ActorId, Square#gt;)$ Placement?
        +positions: Map#lt;ActorId, Square#gt;
        +sides(party: List#lt;ActorId#gt;, enemies: List#lt;ActorId#gt;)$ Placement
    }
    `Battlemap.Finding` <|.. `Battlemap.Finding.ColumnsOutOfRange`
    `Battlemap.Finding` <|.. `Battlemap.Finding.MonstersOutOfReach`
    `Battlemap.Finding` <|.. `Battlemap.Finding.NoStarts`
    `Battlemap.Finding` <|.. `Battlemap.Finding.RowsOutOfRange`
    `Battlemap.Finding` <|.. `Battlemap.Finding.StartNotOpen`
    `Battlemap.Finding` <|.. `Battlemap.Finding.UnknownCode`
    `Battlemap.Finding` <|.. `Battlemap.Finding.WrongRowCount`
    `Battlemap.Finding` <|.. `Battlemap.Finding.WrongRowLength`
    `Battlemap.Result` <|.. `Battlemap.Result.Built`
    `Battlemap.Result` <|.. `Battlemap.Result.Refused`
    `Battlemap.Finding.NoStarts` --> `Battlemap.Side` : side
    `Battlemap.Finding.StartNotOpen` --> `Battlemap.Side` : side
    `Battlemap.Result.Built` --> `Battlemap` : battlemap
    `Battlemap.Result.Refused` --> `Battlemap.Finding` : findings
    `Battlemap` --> `Picture` : picture
```
