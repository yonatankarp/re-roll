# `dnd.grid`

The classes of `com.yonatankarp.reroll.dnd.grid`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Area` {
        +aimedAt(shape: Area.Shape, origin: Square, aim: Square)$ Area
        +contains(point: Square) Boolean
        +fromSelf(shape: Area.Shape, origin: Square, toward: Direction)$ Area
    }
    class `Area.Shape` {
        <<sealed interface>>
    }
    class `Area.Shape.Cone` {
        <<data>>
        +length: Int
    }
    class `Area.Shape.Cube` {
        <<data>>
        +side: Int
    }
    class `Area.Shape.Emanation` {
        <<data>>
        +radius: Int
    }
    class `Area.Shape.Line` {
        <<data>>
        +length: Int
        +width: Int
    }
    class `Area.Shape.Ring` {
        <<data>>
        +radius: Int
    }
    class `Area.Shape.Sphere` {
        <<data>>
        +radius: Int
    }
    class `Area.Shape.Wall` {
        <<data>>
        +length: Int
        +width: Int
    }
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
    class `Cover` {
        <<enum>>
        None
        Half
        ThreeQuarters
        Total
        +acBonus: Int
    }
    class `Direction` {
        <<enum>>
        North
        NorthEast
        East
        SouthEast
        South
        SouthWest
        West
        NorthWest
        +between(origin: Square, aim: Square)$ Direction?
        ~dx: Int
        ~dy: Int
    }
    class `GridSize` {
        <<data>>
        +aimsAround(origin: Square) List#lt;Square#gt;
        +aimsWithin(origin: Square, feet: Int) List#lt;Square#gt;
        +contains(square: Square) Boolean
        +height: Int
        +nearestOpen(from: Square, taken: Set#lt;Square#gt;) Square?
        +width: Int
    }
    class `Light` {
        <<enum>>
        Bright
        Dim
        Dark
    }
    class `LongJump` {
        <<data>>
        +runUp: Int
        +running: Int
        +standing: Int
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
        +positions: Map#lt;ActorId, Square#gt;
        +sides(party: List#lt;ActorId#gt;, enemies: List#lt;ActorId#gt;)$ Placement
    }
    class `Square` {
        <<data>>
        +feetTo(other: Square) Int
        ~step(dx: Int, dy: Int) Square?
        +x: Int
        +y: Int
    }
    class `Terrain` {
        +allBright: Boolean
        +cover(from: Square, to: Square, creatures: Set#lt;Square#gt;) Cover
        +grid: GridSize
        +isDifficult(square: Square) Boolean
        +light(square: Square) Light
        +opening(party: List#lt;Square#gt;, foes: List#lt;Square#gt;) Terrain
        +pushed(from: Square, start: Square, feet: Int, blocked: Set#lt;Square#gt;) Square?
        +reachable(start: Square, feet: Int, blocked: Set#lt;Square#gt;, occupied: Set#lt;Square#gt;, squeeze: Boolean, jump: LongJump?) List#lt;Terrain.Reach#gt;
        +walksFrom(start: Square) Map#lt;Square, Int#gt;
        +walls: Walls
        +withDifficult(more: Set#lt;Square#gt;) Terrain
        +withDifficultOnly(squares: Set#lt;Square#gt;) Terrain
    }
    class `Terrain.Reach` {
        +feet: Int
        +path: List#lt;Square#gt;
        +square: Square
    }
    class `Walls` {
        ~cutsCorner(from: Square, to: Square) Boolean
        +openCorners: Set#lt;Walls.Corner#gt;
        ~squares: Set#lt;Square#gt;
        ~stops(ax: Int, ay: Int, bx: Int, by: Int) Boolean
    }
    class `Walls.Corner` {
        <<data>>
        +x: Int
        +y: Int
    }
    `Area.Shape` <|.. `Area.Shape.Cone`
    `Area.Shape` <|.. `Area.Shape.Cube`
    `Area.Shape` <|.. `Area.Shape.Emanation`
    `Area.Shape` <|.. `Area.Shape.Line`
    `Area.Shape` <|.. `Area.Shape.Ring`
    `Area.Shape` <|.. `Area.Shape.Sphere`
    `Area.Shape` <|.. `Area.Shape.Wall`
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
    `Area` *-- `Area.Shape` : shape
    `Area` --> `Square` : origin
    `Battlemap.Finding.NoStarts` --> `Battlemap.Side` : side
    `Battlemap.Finding.StartNotOpen` --> `Battlemap.Side` : side
    `Battlemap.Finding.StartNotOpen` --> `Square` : square
    `Battlemap.Result.Built` --> `Battlemap` : battlemap
    `Battlemap.Result.Refused` --> `Battlemap.Finding` : findings
    `Battlemap` --> `Picture` : picture
    `Battlemap` --> `Square` : monsterStarts, partyStarts
    `Battlemap` --> `Terrain` : terrain
    `Picture` --> `Square` : corner
    `Placement` --> `GridSize` : grid
    `Placement` --> `Square` : positions
    `Terrain.Reach` --> `Square` : path, square
    `Terrain` --> `GridSize` : grid
    `Terrain` --> `Square` : dark, difficult, dim, half, threeQuarters
    `Terrain` --> `Walls` : walls
    `Walls` *-- `Walls.Corner` : openCorners
    `Walls` --> `Square` : squares
```
