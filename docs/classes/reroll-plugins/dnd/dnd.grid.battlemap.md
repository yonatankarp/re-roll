# `dnd.grid.battlemap`

The classes of `com.yonatankarp.reroll.dnd.grid.battlemap`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Battlemap` {
        +lights: List#lt;LightSource#gt;
        ~monsterStarts: List#lt;Square#gt;
        +objects: List#lt;MapObject#gt;
        +of(columns: Int, rows: Int, marks: Battlemap.Marks, party: List#lt;Square#gt;, monsters: List#lt;Square#gt;, picture: Picture?, objects: List#lt;MapObject#gt;, lights: List#lt;LightSource#gt;)$ Battlemap.Result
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
    class `Battlemap.Finding.LightOffTheMap` {
        <<data>>
        +light: Int
    }
    class `Battlemap.Finding.MonstersOutOfReach` {
        <<data object>>
    }
    class `Battlemap.Finding.NoStarts` {
        <<data>>
        +side: Battlemap.Side
    }
    class `Battlemap.Finding.ObjectIdTwice` {
        <<data>>
        +id: MapObject.Id
    }
    class `Battlemap.Finding.ObjectNotOpen` {
        <<data>>
        +id: MapObject.Id
        +square: Square
    }
    class `Battlemap.Finding.ObjectOnStart` {
        <<data>>
        +id: MapObject.Id
        +square: Square
    }
    class `Battlemap.Finding.ObjectTooBig` {
        <<data>>
        +id: MapObject.Id
    }
    class `Battlemap.Finding.ObjectsOverlap` {
        <<data>>
        +id: MapObject.Id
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
    class `Battlemap.Marks` {
        +dark: Set#lt;Square#gt;
        +deep: Set#lt;Square#gt;
        +difficult: Set#lt;Square#gt;
        +dim: Set#lt;Square#gt;
        +half: Set#lt;Square#gt;
        +shallow: Set#lt;Square#gt;
        +threeQuarters: Set#lt;Square#gt;
        +walls: Set#lt;Square#gt;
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
    class `MapObject` {
        value Id(value: String)
        +ac: Int
        +at: Set#lt;Square#gt;
        +burst: MapObject.Burst?
        +defences: DamageResponse
        +door: MapObject.Door?
        +fills: Boolean
        +forceDc: Dc?
        +id: MapObject.Id
        +immune: Set#lt;DamageType#gt;
        +maxHp: Int
        +name: String?
        +resists: Set#lt;DamageType#gt;
        ~standing(to: MapObject.Door) MapObject
        +threshold: Int?
        +vulnerable: Set#lt;DamageType#gt;
    }
    class `MapObject.Burst` {
        <<data>>
        +damage: DiceExpression
        +dc: Dc
        +half: Boolean
        +radius: Int
        +save: Ability
        +type: DamageType
    }
    class `MapObject.Door` {
        <<enum>>
        Open
        Closed
        Locked
    }
    class `Picture` {
        value Id(name: String)
        +columns: Int
        +corner: Square
        +crop: Picture.Crop
        +id: Picture.Id
        +image: String
        +of(image: String, crop: Picture.Crop, columns: Int, rows: Int)$ Picture
        +rows: Int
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
    `Battlemap.Finding` <|.. `Battlemap.Finding.LightOffTheMap`
    `Battlemap.Finding` <|.. `Battlemap.Finding.MonstersOutOfReach`
    `Battlemap.Finding` <|.. `Battlemap.Finding.NoStarts`
    `Battlemap.Finding` <|.. `Battlemap.Finding.ObjectIdTwice`
    `Battlemap.Finding` <|.. `Battlemap.Finding.ObjectNotOpen`
    `Battlemap.Finding` <|.. `Battlemap.Finding.ObjectOnStart`
    `Battlemap.Finding` <|.. `Battlemap.Finding.ObjectTooBig`
    `Battlemap.Finding` <|.. `Battlemap.Finding.ObjectsOverlap`
    `Battlemap.Finding` <|.. `Battlemap.Finding.RowsOutOfRange`
    `Battlemap.Finding` <|.. `Battlemap.Finding.StartNotOpen`
    `Battlemap.Result` <|.. `Battlemap.Result.Built`
    `Battlemap.Result` <|.. `Battlemap.Result.Refused`
    `Battlemap.Finding.NoStarts` --> `Battlemap.Side` : side
    `Battlemap.Finding.ObjectIdTwice` ..> `MapObject` : id
    `Battlemap.Finding.ObjectNotOpen` ..> `MapObject` : id
    `Battlemap.Finding.ObjectOnStart` ..> `MapObject` : id
    `Battlemap.Finding.ObjectTooBig` ..> `MapObject` : id
    `Battlemap.Finding.ObjectsOverlap` ..> `MapObject` : id
    `Battlemap.Finding.StartNotOpen` --> `Battlemap.Side` : side
    `Battlemap.Result.Built` --> `Battlemap` : battlemap
    `Battlemap.Result.Refused` --> `Battlemap.Finding` : findings
    `Battlemap` --> `MapObject` : objects
    `Battlemap` --> `Picture` : picture
    `MapObject` *-- `MapObject.Burst` : burst
    `MapObject` *-- `MapObject.Door` : door
    `Picture` *-- `Picture.Crop` : crop
```
